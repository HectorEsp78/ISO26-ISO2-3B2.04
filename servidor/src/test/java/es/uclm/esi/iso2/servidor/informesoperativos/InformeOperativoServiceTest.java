package es.uclm.esi.iso2.servidor.informesoperativos;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas del servicio de CU16 con el DAO y el servicio de citas reales sobre H2 (DEC-093). */
class InformeOperativoServiceTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);
    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    private BaseDatosInformesOperativos bd;
    private Clock reloj;
    private InformeOperativoService servicio;
    /** Servicio cuyo DAO no tiene base de datos: si lo consultase, lanzaría ErrorPersistencia. */
    private InformeOperativoService servicioSinDao;

    @BeforeEach
    void setUp() throws SQLException {
        bd = new BaseDatosInformesOperativos();
        reloj = Clock.fixed(HOY.atTime(10, 0).atZone(ZONA).toInstant(), ZONA);
        servicio = new InformeOperativoService(new InformeOperativoDAO(bd.conexiones()), bd.citas(), reloj);
        InformeOperativoDAO sinBaseDatos = new InformeOperativoDAO(() -> {
            throw new SQLException("No se esperaba ninguna consulta");
        });
        servicioSinDao = new InformeOperativoService(sinBaseDatos, bd.citas(), reloj);
    }

    @Test
    @DisplayName("CP-CU16-16: de las 23:59 a las 00:01 del día siguiente hay 1 día de espera")
    void esperaDeUnDiaNatural() throws SQLException {
        // Preparar
        bd.espera(1, 1, "CITADA", "2026-12-10 23:59:00", "ASIGNADA", "2026-12-11 00:01:00");

        // Ejecutar
        List<LineaEsperas> lineas = servicio.esperas(DESDE, HASTA, null);

        // Comprobar
        assertEquals(new DatosEspera(1, 1, 1), lineas.get(0).asignadas());
    }

    @Test
    @DisplayName("CP-CU16-21: recurso inexistente → CAMPO_NO_VALIDO en idRecurso, sin consultar los datos")
    void recursoInexistente() {
        // Ejecutar
        InformeOperativoException e = assertThrows(InformeOperativoException.class,
                () -> servicioSinDao.ocupacion(DESDE, HASTA, 99));

        // Comprobar
        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("idRecurso", e.detalle());
    }

    @Test
    @DisplayName("CP-CU16-22: tipo de prueba inexistente → CAMPO_NO_VALIDO en idTipoPrueba")
    void tipoPruebaInexistente() {
        // Ejecutar
        InformeOperativoException esperas = assertThrows(InformeOperativoException.class,
                () -> servicioSinDao.esperas(DESDE, HASTA, 99));
        InformeOperativoException cancelaciones = assertThrows(InformeOperativoException.class,
                () -> servicioSinDao.cancelaciones(DESDE, HASTA, 99));

        // Comprobar
        assertEquals(CodigoError.CAMPO_NO_VALIDO, esperas.codigo());
        assertEquals("idTipoPrueba", esperas.detalle());
        assertEquals(CodigoError.CAMPO_NO_VALIDO, cancelaciones.codigo());
        assertEquals("idTipoPrueba", cancelaciones.detalle());
    }

    @Test
    @DisplayName("CP-CU16-23: con filtro sale solo ese recurso; sin filtro salen todos")
    void filtroPorRecurso() throws SQLException {
        // Preparar
        bd.agenda(1, 1, "2026-12-14", "ABIERTA");
        bd.franja(1, "08:00:00", "10:00:00", "DISPONIBLE");
        bd.cita(1, 1, "2026-12-14 08:30:00", "PROGRAMADA", null);
        LineaOcupacion tac = new LineaOcupacion(1, "TAC 1", 1, 120, 30, 0);
        LineaOcupacion ecografo = new LineaOcupacion(2, "Ecógrafo 1", 0, 0, 0, 0);

        // Ejecutar
        List<LineaOcupacion> filtrado = servicio.ocupacion(DESDE, HASTA, 1);
        List<LineaOcupacion> todos = servicio.ocupacion(DESDE, HASTA, null);

        // Comprobar
        assertEquals(List.of(tac), filtrado);
        assertEquals(List.of(ecografo, tac), todos, "Ordenados por nombre, también el que no tiene agenda");
    }

    @Test
    @DisplayName("CP-CU16-36: «hasta» anterior a «desde» → CAMPO_NO_VALIDO en hasta, sin consultar los datos")
    void periodoInvertido() {
        // Ejecutar
        InformeOperativoException e = assertThrows(InformeOperativoException.class,
                () -> servicioSinDao.ocupacion(DESDE, DESDE.minusDays(1), null));

        // Comprobar
        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("hasta", e.detalle());
    }

    @Test
    @DisplayName("CP-CU16-37: filtro por tipo de prueba en esperas (hasta el día actual) y cancelaciones")
    void filtroPorTipoPrueba() throws SQLException {
        // Preparar
        bd.espera(1, 1, "PENDIENTE_DE_CITAR", "2026-12-05 09:00:00", "EN_ESPERA", null);
        bd.espera(2, 2, "PENDIENTE_DE_CITAR", "2026-12-05 09:00:00", "EN_ESPERA", null);
        bd.cita(1, 1, "2026-12-14 08:30:00", "PROGRAMADA", null);
        bd.cita(2, 2, "2026-12-14 08:30:00", "PROGRAMADA", null);

        // Ejecutar
        List<LineaEsperas> esperas = servicio.esperas(DESDE, HASTA, 1);
        List<LineaCancelaciones> cancelaciones = servicio.cancelaciones(DESDE, HASTA, 2);

        // Comprobar
        assertEquals(List.of(new LineaEsperas(1, "TAC de abdomen", Prioridad.URGENTE,
                new DatosEspera(0, 0, 0), new DatosEspera(1, 9, 9))), esperas);
        assertEquals(1, cancelaciones.size());
        assertEquals("Ecografía abdominal", cancelaciones.get(0).tipoPrueba());
        assertEquals(1, cancelaciones.get(0).totalCitas());
        assertEquals(0, cancelaciones.get(0).canceladas());
    }
}

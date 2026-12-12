package es.uclm.esi.iso2.servidor.estadisticas;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;

import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas del servicio de CU11 con el DAO y el servicio de citas reales sobre H2 (DEC-093). */
class EstadisticasServiceTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);
    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    private BaseDatosEstadisticas bd;
    private EstadisticasService servicio;
    /** Servicio cuyo DAO no tiene base de datos: si lo consultase, lanzaría ErrorPersistencia. */
    private EstadisticasService servicioSinDao;

    @BeforeEach
    void setUp() throws SQLException {
        bd = new BaseDatosEstadisticas();
        Clock reloj = Clock.fixed(HOY.atTime(10, 0).atZone(ZONA).toInstant(), ZONA);
        servicio = new EstadisticasService(new EstadisticasDAO(bd.conexiones()), bd.citas(), reloj);
        EstadisticasDAO sinBaseDatos = new EstadisticasDAO(() -> {
            throw new SQLException("No se esperaba ninguna consulta");
        });
        servicioSinDao = new EstadisticasService(sinBaseDatos, bd.citas(), reloj);
    }

    @Test
    @DisplayName("CP-CU11-31: tipo de prueba inexistente → CAMPO_NO_VALIDO en idTipoPrueba, sin consultar los datos")
    void tipoInexistente() {
        EstadisticasException e = assertThrows(EstadisticasException.class,
                () -> servicioSinDao.solicitudes("medico1", DESDE, HASTA, 99));

        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals(ProtocoloEstadisticas.CAMPO_TIPO_PRUEBA, e.detalle());
    }

    @Test
    @DisplayName("CP-CU11-32: «hasta» anterior a «desde» → CAMPO_NO_VALIDO en hasta, sin consultar los datos")
    void periodoInvertido() {
        EstadisticasException e = assertThrows(EstadisticasException.class,
                () -> servicioSinDao.esperas("medico1", HASTA, DESDE, null));

        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals(ProtocoloEstadisticas.CAMPO_HASTA, e.detalle());
    }

    @Test
    @DisplayName("CP-CU11-33: médico vacío → CAMPO_OBLIGATORIO en idMedico, sin consultar los datos")
    void medicoVacio() {
        EstadisticasException e = assertThrows(EstadisticasException.class,
                () -> servicioSinDao.recursos("", DESDE, HASTA, null));

        assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
        assertEquals(ProtocoloEstadisticas.CAMPO_MEDICO, e.detalle());
    }

    @Test
    @DisplayName("CP-CU11-34: filtro por tipo de prueba en las tres estadísticas → solo ese tipo")
    void filtroPorTipo() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "CITADA");
        bd.cita(1, 1, 1, 1, "2026-12-05 09:00:00", 30, "PROGRAMADA");
        bd.solicitud(2, "medico1", 2, "ORDINARIO", "2026-12-02 09:00:00", "CITADA");
        bd.cita(2, 2, 2, 2, "2026-12-06 09:00:00", 15, "PROGRAMADA");

        // Ejecutar
        List<LineaSolicitudesMedico> solicitudes = servicio.solicitudes("medico1", DESDE, HASTA, 2);
        List<LineaEsperasMedico> esperas = servicio.esperas("medico1", DESDE, HASTA, 2);
        List<LineaUsoRecurso> recursos = servicio.recursos("medico1", DESDE, HASTA, 2);

        // Comprobar
        assertEquals(List.of(new LineaSolicitudesMedico(2, "Ecografía abdominal", 0, 1, 0, 0)), solicitudes);
        assertEquals(1, esperas.size());
        assertEquals(new DatosEspera(1, 4, 4), esperas.get(0).hastaCita());
        assertEquals(List.of(new LineaUsoRecurso(2, "Ecógrafo 1", 1, 15)), recursos);
    }

    @Test
    @DisplayName("CP-CU11-35: la espera de las solicitudes sin cita llega hasta hoy (reloj del servidor)")
    void esperaHastaHoy() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-04 18:00:00", "PENDIENTE_DE_CITAR");

        // Ejecutar
        List<LineaEsperasMedico> esperas = servicio.esperas(" medico1 ", DESDE, HASTA, null);

        // Comprobar
        assertEquals(new DatosEspera(1, 10, 10), esperas.get(0).sinCitar());
    }

    @Test
    @DisplayName("CP-CU11-36: sin solicitudes en el periodo → las tres listas vacías")
    void sinDatos() {
        assertTrue(servicio.solicitudes("medico1", DESDE, HASTA, null).isEmpty());
        assertTrue(servicio.esperas("medico1", DESDE, HASTA, null).isEmpty());
        assertTrue(servicio.recursos("medico1", DESDE, HASTA, null).isEmpty());
    }
}

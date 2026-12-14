package es.uclm.esi.iso2.servidor.informesoperativos;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas de las consultas de CU16 sobre H2 (DEC-093). El periodo es diciembre de 2026. */
class InformeOperativoDAOTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    private BaseDatosInformesOperativos bd;
    private InformeOperativoDAO dao;

    @BeforeEach
    void setUp() throws SQLException {
        bd = new BaseDatosInformesOperativos();
        dao = new InformeOperativoDAO(bd.conexiones());
    }

    @Test
    @DisplayName("CP-CU16-24: entran las citas desde las 00:00 de «desde» hasta las 23:59 de «hasta»")
    void limitesDelPeriodo() throws SQLException {
        // Preparar
        bd.cita(1, 1, "2026-12-01 00:00:00", "PROGRAMADA", null);
        bd.cita(1, 1, "2026-12-31 23:59:00", "PROGRAMADA", null);
        bd.cita(1, 1, "2027-01-01 00:00:00", "PROGRAMADA", null);

        // Ejecutar
        List<DatoCita> citas = dao.citasNoCanceladas(DESDE, HASTA, null);

        // Comprobar
        assertEquals(2, citas.size());
        assertTrue(citas.contains(new DatoCita(1, LocalDateTime.of(2026, 12, 1, 0, 0),
                LocalDateTime.of(2026, 12, 1, 0, 30))));
        assertTrue(citas.contains(new DatoCita(1, LocalDateTime.of(2026, 12, 31, 23, 59),
                LocalDateTime.of(2027, 1, 1, 0, 29))));
    }

    @Test
    @DisplayName("CP-CU16-25: la ocupación no lee las citas canceladas; las cancelaciones leen todas")
    void unaCitaEnCadaEstado() throws SQLException {
        // Preparar
        bd.cita(1, 1, "2026-12-14 08:00:00", "PROGRAMADA", null);
        bd.cita(1, 1, "2026-12-14 09:00:00", "REALIZADA", null);
        bd.cita(1, 1, "2026-12-14 10:00:00", "CANCELADA", "Avería del equipo");

        // Ejecutar
        List<DatoCita> noCanceladas = dao.citasNoCanceladas(DESDE, HASTA, null);
        List<DatoCancelacion> todas = dao.motivosCitas(DESDE, HASTA, null);

        // Comprobar
        assertEquals(2, noCanceladas.size());
        assertEquals(3, todas.size());
        assertTrue(todas.contains(new DatoCancelacion(1, true, "Avería del equipo")));
    }

    @Test
    @DisplayName("CP-CU16-26: se leen las entradas EN_ESPERA y ASIGNADA, no la RETIRADA")
    void unaEntradaEnCadaEstado() throws SQLException {
        // Preparar
        bd.espera(1, 1, "PENDIENTE_DE_CITAR", "2026-12-05 09:00:00", "EN_ESPERA", null);
        bd.espera(2, 1, "CITADA", "2026-12-06 09:00:00", "ASIGNADA", "2026-12-08 10:00:00");
        bd.espera(3, 1, "PENDIENTE_DE_CITAR", "2026-12-07 09:00:00", "RETIRADA", "2026-12-09 10:00:00");

        // Ejecutar
        List<DatoEspera> entradas = dao.entradasEspera(DESDE, HASTA, null);

        // Comprobar
        assertEquals(2, entradas.size());
        assertTrue(entradas.contains(new DatoEspera(1, Prioridad.URGENTE, LocalDate.of(2026, 12, 5), null)));
        assertTrue(entradas.contains(new DatoEspera(1, Prioridad.URGENTE, LocalDate.of(2026, 12, 6),
                LocalDate.of(2026, 12, 8))));
    }

    @Test
    @DisplayName("CP-CU16-27: no se lee una entrada EN_ESPERA si su solicitud ya está CITADA")
    void enEsperaConSolicitudCitada() throws SQLException {
        // Preparar
        bd.espera(1, 1, "CITADA", "2026-12-05 09:00:00", "EN_ESPERA", null);

        // Ejecutar
        List<DatoEspera> entradas = dao.entradasEspera(DESDE, HASTA, null);

        // Comprobar
        assertTrue(entradas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU16-28: las consultas no cambian el número de filas de ninguna tabla")
    void soloLectura() throws SQLException {
        // Preparar
        bd.agenda(1, 1, "2026-12-14", "ABIERTA");
        bd.franja(1, "08:00:00", "10:00:00", "DISPONIBLE");
        bd.cita(1, 1, "2026-12-14 08:00:00", "PROGRAMADA", null);
        bd.espera(1, 1, "PENDIENTE_DE_CITAR", "2026-12-05 09:00:00", "EN_ESPERA", null);

        // Ejecutar
        dao.franjas(DESDE, HASTA, null);
        dao.citasNoCanceladas(DESDE, HASTA, null);
        dao.entradasEspera(DESDE, HASTA, null);
        dao.motivosCitas(DESDE, HASTA, null);

        // Comprobar
        assertEquals(1, bd.filas("agenda"));
        assertEquals(1, bd.filas("franja_agenda"));
        assertEquals(1, bd.filas("cita"));
        assertEquals(1, bd.filas("lista_espera"));
        assertEquals(1, bd.filas("solicitud"));
    }

    @Test
    @DisplayName("CP-CU16-38: no se lee una entrada ASIGNADA sin fecha de resolución")
    void asignadaSinFechaDeResolucion() throws SQLException {
        // Preparar
        bd.espera(1, 1, "CITADA", "2026-12-05 09:00:00", "ASIGNADA", null);

        // Ejecutar
        List<DatoEspera> entradas = dao.entradasEspera(DESDE, HASTA, null);

        // Comprobar
        assertTrue(entradas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU16-39: se leen las agendas CERRADAS y las que no tienen franjas, solo las del periodo")
    void agendasDelPeriodo() throws SQLException {
        // Preparar
        bd.agenda(1, 1, "2026-12-01", "CERRADA");
        bd.franja(1, "08:00:00", "10:00:00", "DISPONIBLE");
        bd.agenda(2, 2, "2026-12-31", "ABIERTA");
        bd.agenda(3, 1, "2027-01-01", "ABIERTA");
        bd.franja(3, "08:00:00", "10:00:00", "DISPONIBLE");

        // Ejecutar
        List<DatoFranja> franjas = dao.franjas(DESDE, HASTA, null);

        // Comprobar
        assertEquals(2, franjas.size());
        assertTrue(franjas.contains(new DatoFranja(1, 1, LocalDateTime.of(2026, 12, 1, 8, 0),
                LocalDateTime.of(2026, 12, 1, 10, 0), true)));
        assertTrue(franjas.contains(new DatoFranja(2, 2, null, null, false)));
    }

    @Test
    @DisplayName("CP-CU16-40: si falla la base de datos se lanza ErrorPersistencia")
    void falloDeLaBaseDeDatos() {
        // Preparar
        InformeOperativoDAO sinBaseDatos = new InformeOperativoDAO(() -> {
            throw new SQLException("Sin conexión");
        });

        // Ejecutar y comprobar
        assertThrows(ErrorPersistencia.class, () -> sinBaseDatos.franjas(DESDE, HASTA, null));
    }

    @Test
    @DisplayName("CP-CU16-47: cada consulta devuelve solo las filas del recurso o del tipo de prueba del filtro")
    void filtros() throws SQLException {
        // Preparar
        bd.agenda(1, 1, "2026-12-14", "ABIERTA");
        bd.agenda(2, 2, "2026-12-14", "ABIERTA");
        bd.cita(1, 1, "2026-12-14 08:00:00", "PROGRAMADA", null);
        bd.cita(2, 2, "2026-12-14 08:00:00", "PROGRAMADA", null);
        bd.espera(1, 1, "PENDIENTE_DE_CITAR", "2026-12-05 09:00:00", "EN_ESPERA", null);
        bd.espera(2, 2, "PENDIENTE_DE_CITAR", "2026-12-05 09:00:00", "EN_ESPERA", null);

        // Ejecutar
        List<DatoFranja> franjas = dao.franjas(DESDE, HASTA, 2);
        List<DatoCita> citas = dao.citasNoCanceladas(DESDE, HASTA, 2);
        List<DatoEspera> entradas = dao.entradasEspera(DESDE, HASTA, 2);
        List<DatoCancelacion> motivos = dao.motivosCitas(DESDE, HASTA, 2);

        // Comprobar
        assertEquals(List.of(new DatoFranja(2, 2, null, null, false)), franjas);
        assertEquals(1, citas.size());
        assertEquals(2, citas.get(0).idRecurso());
        assertEquals(List.of(new DatoEspera(2, Prioridad.URGENTE, LocalDate.of(2026, 12, 5), null)), entradas);
        assertEquals(List.of(new DatoCancelacion(2, false, null)), motivos);
    }
}

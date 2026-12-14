package es.uclm.esi.iso2.servidor.estadisticas;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU11 (DEC-052 y DEC-096) sobre {@link EstadisticasService} con el DAO y el
 * servicio de citas reales sobre H2 (DEC-093): periodo con días completos (RN-02), cada médico solo
 * ve lo suyo (RN-01), esperas en días naturales (RN-03), uso de recursos (RN-04), tipos inactivos y
 * orden de las validaciones. Complementan a {@code EstadisticasServiceTest} (CP-CU11-31 a 36) y a
 * {@code EstadisticasDAOTest} (CP-CU11-37 a 42).
 *
 * <p>Los datos se preparan con {@link BaseDatosEstadisticas}, sin modificarla. La fecha de «hoy» es
 * el 14/12/2026.</p>
 */
class EstadisticasServicePruebasCU11Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);
    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);
    private static final DatosEspera NINGUNA = new DatosEspera(0, 0, 0);
    private static final String TAC = "TAC de abdomen";
    private static final String ECO = "Ecografía abdominal";

    private BaseDatosEstadisticas bd;
    private EstadisticasService servicio;

    @BeforeEach
    void setUp() throws SQLException {
        bd = new BaseDatosEstadisticas();
        servicio = servicioA(HOY.atTime(10, 0));
    }

    private EstadisticasService servicioA(LocalDateTime ahora) {
        return new EstadisticasService(new EstadisticasDAO(bd.conexiones()), bd.citas(),
                Clock.fixed(ahora.atZone(ZONA).toInstant(), ZONA));
    }

    private void ejecutar(String sql) throws SQLException {
        try (Connection c = bd.conexiones().abrir(); Statement st = c.createStatement()) {
            st.executeUpdate(sql);
        }
    }

    /** Solicitud de TAC urgente de medico1 sin cita, en el estado indicado. */
    private void solicitud(long id, String fecha, String estado) throws SQLException {
        bd.solicitud(id, "medico1", 1, "URGENTE", fecha, estado);
    }

    /** Cita de TAC en el recurso 1 (TAC 1) de la solicitud. */
    private void citaTac(long id, long idSolicitud, String inicio, int minutos, String estado) throws SQLException {
        bd.cita(id, idSolicitud, 1, 1, inicio, minutos, estado);
    }

    @Test
    @DisplayName("CP-CU11-103: límites del periodo con segundos: 30/11 23:59:59 y 01/01 00:00:00 quedan fuera, 01/12 00:00:00 y 31/12 23:59:59 dentro")
    void cp103LimitesDelPeriodoConSegundos() throws SQLException {
        solicitud(1, "2026-11-30 23:59:59", "PENDIENTE_DE_CITAR");
        solicitud(2, "2026-12-01 00:00:00", "PENDIENTE_DE_CITAR");
        solicitud(3, "2026-12-31 23:59:59", "PENDIENTE_DE_CITAR");
        solicitud(4, "2027-01-01 00:00:00", "PENDIENTE_DE_CITAR");

        assertEquals(List.of(new LineaSolicitudesMedico(1, TAC, 2, 0, 0, 0)),
                servicio.solicitudes("medico1", DESDE, HASTA, null));
    }

    @Test
    @DisplayName("CP-CU11-104: «desde» igual a «hasta» → entran las solicitudes de las 00:00 a las 23:59 de ese día y de ningún otro, en las tres estadísticas")
    void cp104UnSoloDiaEnLasTresEstadisticas() throws SQLException {
        solicitud(1, "2026-12-09 00:00:00", "PENDIENTE_DE_CITAR");
        solicitud(2, "2026-12-09 23:59:59", "CITADA");
        citaTac(1, 2, "2026-12-12 10:00:00", 60, "PROGRAMADA");
        solicitud(3, "2026-12-10 00:00:00", "CITADA");
        citaTac(2, 3, "2026-12-12 09:00:00", 30, "PROGRAMADA");
        solicitud(4, "2026-12-10 23:59:59", "PENDIENTE_DE_CITAR");
        solicitud(5, "2026-12-11 00:00:00", "PENDIENTE_DE_CITAR");
        solicitud(6, "2026-12-11 23:59:59", "PENDIENTE_DE_CITAR");
        LocalDate dia = LocalDate.of(2026, 12, 10);

        assertEquals(List.of(new LineaSolicitudesMedico(1, TAC, 1, 1, 0, 0)),
                servicio.solicitudes("medico1", dia, dia, null));
        assertEquals(List.of(new LineaEsperasMedico(1, TAC, Prioridad.URGENTE, new DatosEspera(1, 2, 2), NINGUNA,
                new DatosEspera(1, 4, 4))), servicio.esperas("medico1", dia, dia, null));
        assertEquals(List.of(new LineaUsoRecurso(1, "TAC 1", 1, 30)), servicio.recursos("medico1", dia, dia, null));
    }

    @Test
    @DisplayName("CP-CU11-105: cada médico ve solo sus cuentas en las tres estadísticas (RN-01, CA-06)")
    void cp105CadaMedicoVeSoloLoSuyo() throws SQLException {
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(2, "medico1", 1, "URGENTE", "2026-12-02 10:00:00", "CITADA");
        bd.cita(1, 2, 1, 1, "2026-12-05 09:00:00", 30, "PROGRAMADA");
        bd.solicitud(3, "medico2", 2, "ORDINARIO", "2026-12-03 09:00:00", "CITADA");
        bd.cita(2, 3, 2, 2, "2026-12-06 09:00:00", 15, "PROGRAMADA");
        bd.solicitud(4, "medico2", 2, "ORDINARIO", "2026-12-03 10:00:00", "PENDIENTE_DE_CITAR");

        assertEquals(List.of(new LineaSolicitudesMedico(1, TAC, 1, 1, 0, 0)),
                servicio.solicitudes("medico1", DESDE, HASTA, null));
        assertEquals(List.of(new LineaEsperasMedico(1, TAC, Prioridad.URGENTE, new DatosEspera(1, 3, 3), NINGUNA,
                new DatosEspera(1, 12, 12))), servicio.esperas("medico1", DESDE, HASTA, null));
        assertEquals(List.of(new LineaUsoRecurso(1, "TAC 1", 1, 30)), servicio.recursos("medico1", DESDE, HASTA, null));

        assertEquals(List.of(new LineaSolicitudesMedico(2, ECO, 1, 1, 0, 0)),
                servicio.solicitudes("medico2", DESDE, HASTA, null));
        assertEquals(List.of(new LineaEsperasMedico(2, ECO, Prioridad.ORDINARIO, new DatosEspera(1, 3, 3), NINGUNA,
                new DatosEspera(1, 11, 11))), servicio.esperas("medico2", DESDE, HASTA, null));
        assertEquals(List.of(new LineaUsoRecurso(2, "Ecógrafo 1", 1, 15)),
                servicio.recursos("medico2", DESDE, HASTA, null));
    }

    @Test
    @DisplayName("CP-CU11-106: médico con espacios alrededor → se recorta y devuelve sus datos")
    void cp106MedicoConEspaciosSeRecorta() throws SQLException {
        solicitud(1, "2026-12-02 09:00:00", "PENDIENTE_DE_CITAR");

        List<LineaSolicitudesMedico> esperado = List.of(new LineaSolicitudesMedico(1, TAC, 1, 0, 0, 0));
        assertEquals(esperado, servicio.solicitudes("  medico1  ", DESDE, HASTA, null));
        assertEquals(esperado, servicio.solicitudes("medico1", DESDE, HASTA, null));
    }

    @Test
    @DisplayName("CP-CU11-107: un tipo de prueba inactivo con solicitudes antiguas aparece y se puede usar de filtro (CA-05)")
    void cp107TipoInactivoEntraYSePuedeFiltrar() throws SQLException {
        ejecutar("INSERT INTO tipo_prueba (id, nombre, duracion_minutos, activo) VALUES (3, 'Resonancia antigua', 45, FALSE)");
        bd.solicitud(1, "medico1", 3, "PREFERENTE", "2026-12-02 09:00:00", "CITADA");
        bd.cita(1, 1, 2, 3, "2026-12-04 09:00:00", 45, "PROGRAMADA");
        List<LineaSolicitudesMedico> solicitudes = List.of(new LineaSolicitudesMedico(3, "Resonancia antigua", 0, 1, 0, 0));

        assertEquals(solicitudes, servicio.solicitudes("medico1", DESDE, HASTA, null));
        assertEquals(solicitudes, servicio.solicitudes("medico1", DESDE, HASTA, 3));
        assertEquals(List.of(new LineaEsperasMedico(3, "Resonancia antigua", Prioridad.PREFERENTE,
                new DatosEspera(1, 2, 2), NINGUNA, NINGUNA)), servicio.esperas("medico1", DESDE, HASTA, 3));
        assertEquals(List.of(new LineaUsoRecurso(2, "Ecógrafo 1", 1, 45)), servicio.recursos("medico1", DESDE, HASTA, 3));
    }

    @Test
    @DisplayName("CP-CU11-108: con filtro por tipo, el uso de recursos cuenta solo las citas de las solicitudes de ese tipo (CA-05)")
    void cp108FiltroPorTipoEnElUsoDeRecursos() throws SQLException {
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "CITADA");
        bd.cita(1, 1, 1, 1, "2026-12-05 09:00:00", 30, "PROGRAMADA");
        bd.solicitud(2, "medico1", 2, "URGENTE", "2026-12-02 09:00:00", "CITADA");
        bd.cita(2, 2, 2, 2, "2026-12-06 09:00:00", 15, "PROGRAMADA");

        assertEquals(Set.of(new LineaUsoRecurso(1, "TAC 1", 1, 30), new LineaUsoRecurso(2, "Ecógrafo 1", 1, 15)),
                Set.copyOf(servicio.recursos("medico1", DESDE, HASTA, null)));
        assertEquals(List.of(new LineaUsoRecurso(1, "TAC 1", 1, 30)), servicio.recursos("medico1", DESDE, HASTA, 1));
        assertEquals(List.of(new LineaUsoRecurso(2, "Ecógrafo 1", 1, 15)), servicio.recursos("medico1", DESDE, HASTA, 2));
    }

    @Test
    @DisplayName("CP-CU11-109: una solicitud realizada con cita y prueba cuenta hasta la cita (3 días) y hasta la prueba (5 días), no «sin cita» (DEC-129)")
    void cp109RealizadaCuentaEnLasDosEsperas() throws SQLException {
        solicitud(1, "2026-12-02 09:00:00", "REALIZADA");
        citaTac(1, 1, "2026-12-05 09:00:00", 30, "REALIZADA");
        bd.prueba(1, "medico1", "REALIZADA", "2026-12-07 09:10:00");

        assertEquals(List.of(new LineaEsperasMedico(1, TAC, Prioridad.URGENTE, new DatosEspera(1, 3, 3),
                new DatosEspera(1, 5, 5), NINGUNA)), servicio.esperas("medico1", DESDE, HASTA, null));
    }

    @Test
    @DisplayName("CP-CU11-110: pendiente con la cita cancelada → «sin cita» (13 días), sin espera hasta la cita y sin uso de recursos (DEC-089, RN-04)")
    void cp110PendienteConCitaCanceladaVaASinCita() throws SQLException {
        solicitud(1, "2026-12-01 09:00:00", "PENDIENTE_DE_CITAR");
        citaTac(1, 1, "2026-12-05 09:00:00", 30, "CANCELADA");

        assertEquals(List.of(new LineaEsperasMedico(1, TAC, Prioridad.URGENTE, NINGUNA, NINGUNA,
                new DatosEspera(1, 13, 13))), servicio.esperas("medico1", DESDE, HASTA, null));
        assertTrue(servicio.recursos("medico1", DESDE, HASTA, null).isEmpty());
    }

    @Test
    @DisplayName("CP-CU11-111: las horas no cuentan: 01/12 23:59:59 → cita 02/12 00:01 es 1 día; 03/12 08:00 → cita 03/12 20:00 son 0 días (RN-03)")
    void cp111LasHorasNoCuentan() throws SQLException {
        solicitud(1, "2026-12-01 23:59:59", "CITADA");
        citaTac(1, 1, "2026-12-02 00:01:00", 30, "PROGRAMADA");
        solicitud(2, "2026-12-03 08:00:00", "CITADA");
        citaTac(2, 2, "2026-12-03 20:00:00", 30, "PROGRAMADA");

        LineaEsperasMedico linea = servicio.esperas("medico1", DESDE, HASTA, null).get(0);

        assertEquals(new DatosEspera(2, 1, 1), linea.hastaCita());
    }

    @Test
    @DisplayName("CP-CU11-112: «hoy» es el día del reloj: a las 00:05 y a las 23:55 del 14/12 la espera «sin cita» es la misma (13 días)")
    void cp112HoyNoDependeDeLaHora() throws SQLException {
        solicitud(1, "2026-12-01 09:00:00", "PENDIENTE_DE_CITAR");

        for (LocalDateTime ahora : List.of(HOY.atTime(0, 5), HOY.atTime(23, 55))) {
            List<LineaEsperasMedico> lineas = servicioA(ahora).esperas("medico1", DESDE, HASTA, null);

            assertEquals(new DatosEspera(1, 13, 13), lineas.get(0).sinCitar(), "ahora = " + ahora);
        }
    }

    @Test
    @DisplayName("CP-CU11-113: un recurso con una cita cancelada (60 min) y otra programada (30 min) cuenta 1 cita y 30 minutos (RN-04)")
    void cp113CitaCanceladaNoCuentaEnElRecurso() throws SQLException {
        solicitud(1, "2026-12-02 09:00:00", "CITADA");
        citaTac(1, 1, "2026-12-05 09:00:00", 30, "PROGRAMADA");
        solicitud(2, "2026-12-02 10:00:00", "PENDIENTE_DE_CITAR");
        citaTac(2, 2, "2026-12-06 09:00:00", 60, "CANCELADA");

        assertEquals(List.of(new LineaUsoRecurso(1, "TAC 1", 1, 30)), servicio.recursos("medico1", DESDE, HASTA, null));
    }

    @Test
    @DisplayName("CP-CU11-114: «hasta» en el futuro (31/12/2027) → se acepta y entran las solicitudes del periodo")
    void cp114HastaFuturaSeAcepta() throws SQLException {
        solicitud(1, "2026-12-02 09:00:00", "PENDIENTE_DE_CITAR");

        assertEquals(List.of(new LineaSolicitudesMedico(1, TAC, 1, 0, 0, 0)),
                servicio.solicitudes("medico1", DESDE, LocalDate.of(2027, 12, 31), null));
    }

    @Test
    @DisplayName("CP-CU11-115: con varios errores a la vez, el servicio informa del primero (médico, desde, hasta, tipo) y no lee los datos")
    void cp115PrimerCampoQueFalla() {
        EstadisticasService sinBaseDatos = new EstadisticasService(new EstadisticasDAO(() -> {
            throw new SQLException("No se esperaba ninguna consulta");
        }), bd.citas(), Clock.fixed(HOY.atTime(10, 0).atZone(ZONA).toInstant(), ZONA));

        EstadisticasException medico = assertThrows(EstadisticasException.class,
                () -> sinBaseDatos.solicitudes("", DESDE, HASTA, 99));
        EstadisticasException hasta = assertThrows(EstadisticasException.class,
                () -> sinBaseDatos.esperas("medico1", HASTA, DESDE, 99));
        EstadisticasException desde = assertThrows(EstadisticasException.class,
                () -> sinBaseDatos.recursos("medico1", null, HASTA, 99));

        assertEquals(CodigoError.CAMPO_OBLIGATORIO, medico.codigo());
        assertEquals(ProtocoloEstadisticas.CAMPO_MEDICO, medico.detalle());
        assertEquals(CodigoError.CAMPO_NO_VALIDO, hasta.codigo());
        assertEquals(ProtocoloEstadisticas.CAMPO_HASTA, hasta.detalle());
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, desde.codigo());
        assertEquals(ProtocoloEstadisticas.CAMPO_DESDE, desde.detalle());
    }
}

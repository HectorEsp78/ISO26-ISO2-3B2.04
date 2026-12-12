package es.uclm.esi.iso2.servidor.estadisticas;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas de la consulta de CU11 sobre H2 (DEC-093). El periodo es diciembre de 2026. */
class EstadisticasDAOTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    private BaseDatosEstadisticas bd;
    private EstadisticasDAO dao;

    @BeforeEach
    void setUp() throws SQLException {
        bd = new BaseDatosEstadisticas();
        dao = new EstadisticasDAO(bd.conexiones());
    }

    @Test
    @DisplayName("CP-CU11-37: entran las solicitudes desde las 00:00 de «desde» hasta las 23:59 de «hasta»")
    void limitesDelPeriodo() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-11-30 23:59:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(2, "medico1", 1, "URGENTE", "2026-12-01 00:00:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(3, "medico1", 1, "URGENTE", "2026-12-31 23:59:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(4, "medico1", 1, "URGENTE", "2027-01-01 00:00:00", "PENDIENTE_DE_CITAR");

        // Ejecutar
        List<DatoSolicitudMedico> filas = dao.solicitudes("medico1", DESDE, HASTA, null);

        // Comprobar
        assertEquals(List.of(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)),
                filas.stream().map(DatoSolicitudMedico::fechaSolicitud).sorted().toList());
    }

    @Test
    @DisplayName("CP-CU11-38: solo se leen las solicitudes del médico que consulta (RN-01)")
    void soloLasDelMedico() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(2, "medico2", 1, "URGENTE", "2026-12-02 09:00:00", "PENDIENTE_DE_CITAR");

        // Ejecutar y comprobar
        assertEquals(1, dao.solicitudes("medico1", DESDE, HASTA, null).size());
        assertEquals(1, dao.solicitudes("medico2", DESDE, HASTA, null).size());
        assertTrue(dao.solicitudes("medico3", DESDE, HASTA, null).isEmpty());
    }

    @Test
    @DisplayName("CP-CU11-39: lee la cita no cancelada y la prueba realizada; ignora la cita cancelada y la prueba cancelada")
    void citaYPrueba() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "REALIZADA");
        bd.cita(1, 1, 1, 1, "2026-12-05 09:00:00", 30, "REALIZADA");
        bd.prueba(1, "medico1", "REALIZADA", "2026-12-05 09:10:00");
        bd.solicitud(2, "medico1", 1, "ORDINARIO", "2026-12-02 09:00:00", "CANCELADA");
        bd.cita(2, 2, 1, 1, "2026-12-06 09:00:00", 30, "CANCELADA");
        bd.prueba(2, "medico1", "CANCELADA", null);

        // Ejecutar
        List<DatoSolicitudMedico> filas = dao.solicitudes("medico1", DESDE, HASTA, null);

        // Comprobar
        assertEquals(2, filas.size());
        assertTrue(filas.contains(new DatoSolicitudMedico(1, Prioridad.URGENTE, EstadoSolicitud.REALIZADA,
                LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 5), 1, 30, LocalDate.of(2026, 12, 5))));
        assertTrue(filas.contains(new DatoSolicitudMedico(1, Prioridad.ORDINARIO, EstadoSolicitud.CANCELADA,
                LocalDate.of(2026, 12, 2), null, null, 0, null)));
    }

    @Test
    @DisplayName("CP-CU11-40: con filtro solo se leen las solicitudes de ese tipo de prueba")
    void filtroPorTipo() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(2, "medico1", 2, "URGENTE", "2026-12-02 09:00:00", "PENDIENTE_DE_CITAR");

        // Ejecutar
        List<DatoSolicitudMedico> filas = dao.solicitudes("medico1", DESDE, HASTA, 2);

        // Comprobar
        assertEquals(1, filas.size());
        assertEquals(2, filas.get(0).idTipoPrueba());
    }

    @Test
    @DisplayName("CP-CU11-41: la consulta no cambia ninguna tabla (solo SELECT, RN-06)")
    void soloLectura() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "REALIZADA");
        bd.cita(1, 1, 1, 1, "2026-12-05 09:00:00", 30, "REALIZADA");
        bd.prueba(1, "medico1", "REALIZADA", "2026-12-05 09:10:00");
        int[] antes = {bd.filas("solicitud"), bd.filas("cita"), bd.filas("prueba")};

        // Ejecutar
        dao.solicitudes("medico1", DESDE, HASTA, null);
        dao.solicitudes("medico1", DESDE, HASTA, 1);

        // Comprobar
        assertArrayEquals(antes, new int[] {bd.filas("solicitud"), bd.filas("cita"), bd.filas("prueba")});
    }

    @Test
    @DisplayName("CP-CU11-42: si falla la base de datos se lanza ErrorPersistencia")
    void falloDeLaBaseDeDatos() {
        // Preparar
        EstadisticasDAO sinBaseDatos = new EstadisticasDAO(() -> {
            throw new SQLException("Sin conexión");
        });

        // Ejecutar y comprobar
        assertThrows(ErrorPersistencia.class, () -> sinBaseDatos.solicitudes("medico1", DESDE, HASTA, null));
    }
}

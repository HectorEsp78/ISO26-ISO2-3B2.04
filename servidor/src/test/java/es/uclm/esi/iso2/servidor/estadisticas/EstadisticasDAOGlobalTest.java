package es.uclm.esi.iso2.servidor.estadisticas;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.*;

/**
 * Pruebas de la consulta de CU11 usada sin médico por CU21 (DEC-134), sobre H2 (DEC-093). El periodo es
 * diciembre de 2026.
 */
class EstadisticasDAOGlobalTest {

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
    @DisplayName("CP-CU21-21: con idMedico nulo se leen las solicitudes de todos los médicos")
    void todosLosMedicos() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(2, "medico2", 2, "URGENTE", "2026-12-03 09:00:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(3, "medico3", 1, "URGENTE", "2026-12-04 09:00:00", "PENDIENTE_DE_CITAR");

        // Ejecutar y comprobar
        assertEquals(3, dao.solicitudes(null, DESDE, HASTA, null).size());
        assertEquals(2, dao.solicitudes(null, DESDE, HASTA, 1).size());
    }

    @Test
    @DisplayName("CP-CU21-22: con un médico se sigue leyendo solo el suyo (CU11 no cambia)")
    void unMedico() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(2, "medico2", 1, "URGENTE", "2026-12-02 09:00:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(3, "medico1", 2, "URGENTE", "2026-12-02 09:00:00", "PENDIENTE_DE_CITAR");

        // Ejecutar y comprobar
        assertEquals(2, dao.solicitudes("medico1", DESDE, HASTA, null).size());
        assertEquals(1, dao.solicitudes("medico1", DESDE, HASTA, 2).size());
        assertTrue(dao.solicitudes("medico3", DESDE, HASTA, null).isEmpty());
    }

    @Test
    @DisplayName("CP-CU21-23: entran las solicitudes desde las 00:00 de «desde» hasta las 23:59 de «hasta»")
    void limitesDelPeriodo() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-11-30 23:59:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(2, "medico2", 1, "URGENTE", "2026-12-01 00:00:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(3, "medico3", 1, "URGENTE", "2026-12-31 23:59:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(4, "medico4", 1, "URGENTE", "2027-01-01 00:00:00", "PENDIENTE_DE_CITAR");

        // Ejecutar
        List<DatoSolicitudMedico> filas = dao.solicitudes(null, DESDE, HASTA, null);

        // Comprobar
        assertEquals(List.of(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)),
                filas.stream().map(DatoSolicitudMedico::fechaSolicitud).sorted().toList());
    }
}

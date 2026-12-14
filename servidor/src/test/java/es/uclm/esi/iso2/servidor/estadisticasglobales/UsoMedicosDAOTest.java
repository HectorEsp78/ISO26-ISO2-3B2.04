package es.uclm.esi.iso2.servidor.estadisticasglobales;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;
import es.uclm.esi.iso2.servidor.estadisticas.BaseDatosEstadisticas;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas de la consulta del uso por médico de CU21 sobre H2 (DEC-093). El periodo es diciembre de 2026. */
class UsoMedicosDAOTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    private BaseDatosEstadisticas bd;
    private UsoMedicosDAO dao;

    @BeforeEach
    void setUp() throws SQLException {
        bd = new BaseDatosEstadisticas();
        dao = new UsoMedicosDAO(bd.conexiones());
    }

    @Test
    @DisplayName("CP-CU21-24: cuenta por médico y por estado, ordenado por médico")
    void cuentaPorMedicoYEstado() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico2", 1, "URGENTE", "2026-12-02 09:00:00", "REALIZADA");
        bd.solicitud(2, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(3, "medico1", 2, "URGENTE", "2026-12-03 09:00:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(4, "medico1", 1, "URGENTE", "2026-12-03 09:00:00", "CITADA");
        bd.solicitud(5, "medico1", 1, "URGENTE", "2026-12-03 09:00:00", "CANCELADA");
        bd.solicitud(6, "medico2", 2, "URGENTE", "2026-12-04 09:00:00", "REALIZADA");

        // Ejecutar
        List<LineaUsoMedico> lineas = dao.usoMedicos(DESDE, HASTA, null);

        // Comprobar
        assertEquals(List.of(new LineaUsoMedico("medico1", 2, 1, 0, 1), new LineaUsoMedico("medico2", 0, 0, 2, 0)),
                lineas);
    }

    @Test
    @DisplayName("CP-CU21-25: con filtro solo cuenta las solicitudes de ese tipo de prueba")
    void filtroPorTipo() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(2, "medico1", 2, "URGENTE", "2026-12-02 09:00:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(3, "medico2", 1, "URGENTE", "2026-12-02 09:00:00", "REALIZADA");

        // Ejecutar y comprobar
        assertEquals(List.of(new LineaUsoMedico("medico1", 1, 0, 0, 0)), dao.usoMedicos(DESDE, HASTA, 2));
        assertEquals(List.of(new LineaUsoMedico("medico1", 1, 0, 0, 0), new LineaUsoMedico("medico2", 0, 0, 1, 0)),
                dao.usoMedicos(DESDE, HASTA, 1));
    }

    @Test
    @DisplayName("CP-CU21-26: el periodo incluye el día completo de «desde» y de «hasta»")
    void limitesDelPeriodo() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-11-30 23:59:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(2, "medico1", 1, "URGENTE", "2026-12-01 00:00:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(3, "medico1", 1, "URGENTE", "2026-12-31 23:59:00", "PENDIENTE_DE_CITAR");
        bd.solicitud(4, "medico1", 1, "URGENTE", "2027-01-01 00:00:00", "PENDIENTE_DE_CITAR");

        // Ejecutar y comprobar
        assertEquals(List.of(new LineaUsoMedico("medico1", 2, 0, 0, 0)), dao.usoMedicos(DESDE, HASTA, null));
    }

    @Test
    @DisplayName("CP-CU21-27: la consulta no cambia ninguna tabla (solo SELECT)")
    void soloLectura() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "REALIZADA");
        bd.cita(1, 1, 1, 1, "2026-12-05 09:00:00", 30, "REALIZADA");
        bd.prueba(1, "medico1", "REALIZADA", "2026-12-05 09:10:00");
        int[] antes = {bd.filas("solicitud"), bd.filas("cita"), bd.filas("prueba")};

        // Ejecutar
        dao.usoMedicos(DESDE, HASTA, null);
        dao.usoMedicos(DESDE, HASTA, 1);

        // Comprobar
        assertArrayEquals(antes, new int[] {bd.filas("solicitud"), bd.filas("cita"), bd.filas("prueba")});
    }

    @Test
    @DisplayName("CP-CU21-28: si falla la base de datos se lanza ErrorPersistencia")
    void falloDeLaBaseDeDatos() {
        // Preparar
        UsoMedicosDAO sinBaseDatos = new UsoMedicosDAO(() -> {
            throw new SQLException("Sin conexión");
        });

        // Ejecutar y comprobar
        assertThrows(ErrorPersistencia.class, () -> sinBaseDatos.usoMedicos(DESDE, HASTA, null));
    }

    @Test
    @DisplayName("CP-CU21-29: sin solicitudes en el periodo → lista vacía")
    void sinSolicitudes() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-11-15 09:00:00", "PENDIENTE_DE_CITAR");

        // Ejecutar y comprobar
        assertTrue(dao.usoMedicos(DESDE, HASTA, null).isEmpty());
    }
}

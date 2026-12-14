package es.uclm.esi.iso2.servidor.seguimientos;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.RevisionSeguimiento;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Pruebas cruzadas del CU05 en el acceso a datos ({@link ConsultaSeguimientosDAO}) contra una base de
 * datos H2 en memoria en modo MySQL creada con el script real del esquema.
 *
 * <p>Casos {@code CP-CU05-131} a {@code CP-CU05-136}: última realización (RN-08, DEC-145) y lista de
 * revisiones de un seguimiento.</p>
 */
class ConsultaSeguimientosDAOPruebasCU05Test {

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    private FabricaConexiones conexiones;
    private ConsultaSeguimientosDAO dao;

    @BeforeEach
    void setUp() throws SQLException {
        String url = "jdbc:h2:mem:cu05cruzadas" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        conexiones = FabricaConexiones.jdbc(url, "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ejecutar("INSERT INTO tipo_prueba (id, nombre, duracion_minutos) VALUES (1, 'Ecografía abdominal', 20)",
                "INSERT INTO recurso (id, nombre) VALUES (2, 'Ecógrafo 1')",
                "INSERT INTO prescripcion_seguimiento (id, dni_paciente, id_medico, id_tipo_prueba, "
                        + "indicacion_clinica, justificacion, prioridad, intervalo_periodicidad, unidad_periodicidad, "
                        + "fecha_primera_revision, fecha_proxima_revision, revisiones_generadas, fecha_prescripcion, "
                        + "estado) VALUES "
                        + "(1, '12345678Z', 'medico1', 1, 'Control', 'Lesión', 'PREFERENTE', 6, 'MESES', "
                        + "'2026-01-01', '2027-01-01', 2, '2026-01-01 10:00:00', 'ACTIVO'), "
                        + "(2, '12345678Z', 'medico1', 1, 'Control', 'Lesión', 'PREFERENTE', 6, 'MESES', "
                        + "'2026-01-01', '2027-01-01', 1, '2026-01-01 10:00:00', 'ACTIVO')");
        dao = new ConsultaSeguimientosDAO(conexiones);
    }

    @AfterEach
    void tearDown() {
        dao = null;
        conexiones = null;
    }

    // ------------------------------------------------------------------ datos de prueba

    private void ejecutar(String... sentencias) throws SQLException {
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement()) {
            for (String sql : sentencias) {
                st.executeUpdate(sql);
            }
        }
    }

    /** Crea la solicitud {@code idSolicitud} (con o sin cita) y el ciclo del seguimiento que la usa. */
    private void ciclo(long idSeguimiento, int numero, String fechaPrevista, long idSolicitud, String estado,
            Long idCita) throws SQLException {
        ejecutar("INSERT INTO solicitud (id, dni_paciente, id_medico, id_tipo_prueba, indicacion_clinica, "
                + "justificacion, prioridad, fecha_solicitud, estado, id_cita) VALUES (" + idSolicitud
                + ", '12345678Z', 'medico1', 1, 'Control', 'Lesión', 'PREFERENTE', '2026-01-01 10:00:00', '"
                + estado + "', " + idCita + ")",
                "INSERT INTO ciclo_seguimiento (id_seguimiento, numero_ciclo, fecha_prevista, id_solicitud, "
                        + "fecha_generacion) VALUES (" + idSeguimiento + ", " + numero + ", '" + fechaPrevista + "', "
                        + idSolicitud + ", '2026-01-01 10:00:00')");
    }

    private void cita(long id, String inicio, String fin) throws SQLException {
        ejecutar("INSERT INTO cita (id, dni_paciente, id_tipo_prueba, id_recurso, inicio, fin, duracion_minutos, "
                + "estado) VALUES (" + id + ", '12345678Z', 1, 2, '" + inicio + "', '" + fin + "', 30, 'PROGRAMADA')");
    }

    /** Registra la prueba de una solicitud en el estado indicado con la fecha de realización dada. */
    private void prueba(long id, long idSolicitud, String estado, String realizacion) throws SQLException {
        ejecutar("INSERT INTO prueba (id, id_solicitud, dni_paciente, id_medico, estado, fecha_hora_realizacion, "
                + "fecha_registro) VALUES (" + id + ", " + idSolicitud + ", '12345678Z', 'medico1', '" + estado
                + "', '" + realizacion + "', '" + realizacion + "')");
    }

    // ============================================================ última realización

    @Test
    @DisplayName("CP-CU05-131: Varias pruebas REALIZADA: la última realización es la fecha mayor (RN-08)")
    void cp131UltimaRealizacionMaxima() throws SQLException {
        ciclo(1, 1, "2026-06-01", 10, "REALIZADA", null);
        ciclo(1, 2, "2026-11-01", 11, "REALIZADA", null);
        prueba(30, 10, "REALIZADA", "2026-06-15 10:00:00");
        prueba(31, 11, "REALIZADA", "2026-11-10 12:00:00");

        assertEquals(Optional.of(LocalDate.of(2026, 11, 10)), dao.ultimaRealizacion(1));
    }

    @Test
    @DisplayName("CP-CU05-132: Una prueba CANCELADA más reciente no cuenta como realización")
    void cp132CanceladaNoCuenta() throws SQLException {
        ciclo(1, 1, "2026-06-01", 10, "REALIZADA", null);
        ciclo(1, 2, "2026-11-01", 11, "REALIZADA", null);
        ciclo(1, 3, "2026-12-01", 12, "CANCELADA", null);
        prueba(30, 10, "REALIZADA", "2026-06-15 10:00:00");
        prueba(31, 11, "REALIZADA", "2026-11-10 12:00:00");
        prueba(32, 12, "CANCELADA", "2026-12-01 09:00:00");

        assertEquals(Optional.of(LocalDate.of(2026, 11, 10)), dao.ultimaRealizacion(1));
    }

    @Test
    @DisplayName("CP-CU05-133: Seguimiento sin pruebas: la última realización está vacía")
    void cp133SinPruebas() throws SQLException {
        ciclo(1, 1, "2026-12-20", 10, "PENDIENTE_DE_CITAR", null);

        assertTrue(dao.ultimaRealizacion(1).isEmpty());
    }

    @Test
    @DisplayName("CP-CU05-134: Una prueba más reciente de otro seguimiento no cuenta")
    void cp134OtroSeguimiento() throws SQLException {
        ciclo(1, 1, "2026-06-01", 10, "REALIZADA", null);
        ciclo(2, 1, "2026-12-01", 20, "REALIZADA", null);
        prueba(30, 10, "REALIZADA", "2026-06-15 10:00:00");
        prueba(31, 20, "REALIZADA", "2026-12-05 10:00:00");

        assertEquals(Optional.of(LocalDate.of(2026, 6, 15)), dao.ultimaRealizacion(1));
    }

    // ============================================================ revisiones

    @Test
    @DisplayName("CP-CU05-135: Las revisiones salen ordenadas por ciclo, con su cita si la tienen y sin ella si no")
    void cp135RevisionesOrdenadas() throws SQLException {
        cita(40, "2026-06-01 09:00:00", "2026-06-01 09:30:00");
        // Se inserta primero el ciclo 2 para comprobar que el orden lo da el número de ciclo.
        ciclo(1, 2, "2026-12-20", 11, "PENDIENTE_DE_CITAR", null);
        ciclo(1, 1, "2026-06-01", 10, "CITADA", 40L);

        List<RevisionSeguimiento> revisiones = dao.listarRevisiones(1);

        assertEquals(2, revisiones.size());
        RevisionSeguimiento primera = revisiones.get(0);
        assertEquals(1, primera.ciclo().numeroCiclo());
        assertEquals(LocalDate.of(2026, 6, 1), primera.ciclo().fechaPrevista());
        assertEquals(EstadoSolicitud.CITADA, primera.estadoSolicitud());
        assertEquals(40, primera.cita().id());
        assertEquals(LocalDateTime.of(2026, 6, 1, 9, 0), primera.cita().inicio());
        assertEquals(2, primera.cita().idRecurso());
        assertEquals(EstadoCita.PROGRAMADA, primera.cita().estado());
        assertTrue(primera.tieneCitaProgramada());

        RevisionSeguimiento segunda = revisiones.get(1);
        assertEquals(2, segunda.ciclo().numeroCiclo());
        assertEquals(EstadoSolicitud.PENDIENTE_DE_CITAR, segunda.estadoSolicitud());
        assertNull(segunda.cita());
        assertFalse(segunda.tieneCitaProgramada());
    }

    @Test
    @DisplayName("CP-CU05-136: Seguimiento que no existe: tipo vacío, sin revisiones y sin última realización")
    void cp136SeguimientoInexistente() {
        DatosConsultaSeguimiento datos = dao.datosSeguimiento(99);

        assertEquals("", datos.tipoPrueba());
        assertTrue(datos.revisiones().isEmpty());
        assertNull(datos.ultimaRealizacion());
    }
}

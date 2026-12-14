package es.uclm.esi.iso2.servidor.seguimientos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.RevisionSeguimiento;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConsultaSeguimientosDAOTest {

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    private FabricaConexiones conexiones;

    @BeforeEach
    void preparar() throws SQLException {
        String url = "jdbc:h2:mem:cu05dao" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        conexiones = FabricaConexiones.jdbc(url, "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO tipo_prueba (id, nombre, duracion_minutos) VALUES (1, 'TAC craneal', 15)");
            st.executeUpdate("INSERT INTO recurso (id, nombre) VALUES (2, 'Sala 1')");
            st.executeUpdate("INSERT INTO prescripcion_seguimiento (id, dni_paciente, id_medico, id_tipo_prueba, "
                    + "indicacion_clinica, justificacion, prioridad, intervalo_periodicidad, unidad_periodicidad, "
                    + "fecha_primera_revision, fecha_proxima_revision, revisiones_generadas, fecha_prescripcion, estado) "
                    + "VALUES (1, '12345678Z', 'medico1', 1, 'Control', 'Lesión', 'PREFERENTE', 6, 'MESES', "
                    + "'2026-01-01', '2026-07-01', 1, '2026-01-01 10:00:00', 'ACTIVO'), "
                    + "(2, '12345678Z', 'medico1', 1, 'Control', 'Lesión', 'PREFERENTE', 6, 'MESES', "
                    + "'2026-01-01', '2026-07-01', 0, '2026-01-01 10:00:00', 'ACTIVO')");
            st.executeUpdate("INSERT INTO solicitud (id, dni_paciente, id_medico, id_tipo_prueba, indicacion_clinica, "
                    + "justificacion, prioridad, fecha_solicitud, estado, id_cita) VALUES "
                    + "(10, '12345678Z', 'medico1', 1, 'Control', 'Lesión', 'PREFERENTE', '2026-01-01 10:00:00', 'CITADA', 20)");
            st.executeUpdate("INSERT INTO cita (id, dni_paciente, id_tipo_prueba, id_recurso, inicio, fin, "
                    + "duracion_minutos, estado) VALUES (20, '12345678Z', 1, 2, '2026-07-01 09:00:00', "
                    + "'2026-07-01 09:30:00', 30, 'PROGRAMADA')");
            st.executeUpdate("INSERT INTO prueba (id, id_solicitud, dni_paciente, id_medico, estado, "
                    + "fecha_hora_realizacion, fecha_registro) VALUES (30, 10, '12345678Z', 'medico1', 'REALIZADA', "
                    + "'2026-06-15 10:00:00', '2026-06-15 10:30:00')");
            st.executeUpdate("INSERT INTO ciclo_seguimiento (id_seguimiento, numero_ciclo, fecha_prevista, "
                    + "id_solicitud, fecha_generacion) VALUES (1, 1, '2026-07-01', 10, '2026-01-01 10:00:00')");
        }
    }

    @Test
    @DisplayName("CP-CU05-25/27: un ciclo con solicitud, cita y prueba -> fila completa y tipo de prueba")
    void datosDeUnSeguimiento() {
        DatosConsultaSeguimiento datos = new ConsultaSeguimientosDAO(conexiones).datosSeguimiento(1);
        assertEquals("TAC craneal", datos.tipoPrueba());
        assertEquals(LocalDate.of(2026, 6, 15), datos.ultimaRealizacion());
        assertEquals(1, datos.revisiones().size());
        RevisionSeguimiento r = datos.revisiones().get(0);
        assertEquals(1, r.ciclo().numeroCiclo());
        assertEquals(LocalDate.of(2026, 7, 1), r.ciclo().fechaPrevista());
        assertEquals(EstadoSolicitud.CITADA, r.estadoSolicitud());
        assertEquals(20L, r.cita().id());
        assertEquals(2, r.cita().idRecurso());
        assertEquals(EstadoCita.PROGRAMADA, r.cita().estado());
    }

    @Test
    @DisplayName("CP-CU05-26: varias pruebas REALIZADA -> MAX de la fecha de realización")
    void maximoDeRealizacion() throws SQLException {
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO solicitud (id, dni_paciente, id_medico, id_tipo_prueba, indicacion_clinica, "
                    + "justificacion, prioridad, fecha_solicitud, estado) VALUES (11, '12345678Z', 'medico1', 1, "
                    + "'Control', 'Lesión', 'PREFERENTE', '2026-01-01 10:00:00', 'REALIZADA')");
            st.executeUpdate("INSERT INTO prueba (id, id_solicitud, dni_paciente, id_medico, estado, "
                    + "fecha_hora_realizacion, fecha_registro) VALUES (31, 11, '12345678Z', 'medico1', 'REALIZADA', "
                    + "'2026-06-20 12:00:00', '2026-06-20 12:30:00')");
            st.executeUpdate("INSERT INTO ciclo_seguimiento (id_seguimiento, numero_ciclo, fecha_prevista, "
                    + "id_solicitud, fecha_generacion) VALUES (1, 2, '2027-01-01', 11, '2026-06-20 12:00:00')");
        }
        ConsultaSeguimientosDAO dao = new ConsultaSeguimientosDAO(conexiones);
        assertEquals(LocalDate.of(2026, 6, 20), dao.ultimaRealizacion(1).orElseThrow());
        assertEquals(2, dao.listarRevisiones(1).size());
    }

    @Test
    @DisplayName("CP-CU05-28: seguimiento sin ciclos -> lista vacía y última realización vacía")
    void seguimientoSinCiclos() {
        DatosConsultaSeguimiento datos = new ConsultaSeguimientosDAO(conexiones).datosSeguimiento(2);
        assertEquals("TAC craneal", datos.tipoPrueba());
        assertNull(datos.ultimaRealizacion());
        assertTrue(datos.revisiones().isEmpty());
    }

    @Test
    @DisplayName("CP-CU05-30: fallo de la base de datos -> ErrorPersistencia")
    void falloDeBaseDeDatos() {
        ConsultaSeguimientosDAO dao = new ConsultaSeguimientosDAO(() -> {
            throw new SQLException("BD caída");
        });
        assertThrows(ErrorPersistencia.class, () -> dao.listarRevisiones(1));
        assertThrows(ErrorPersistencia.class, () -> dao.ultimaRealizacion(1));
        assertThrows(ErrorPersistencia.class, () -> dao.nombreTipoPrueba(1));
        assertThrows(ErrorPersistencia.class, () -> dao.datosSeguimiento(1));
    }
}

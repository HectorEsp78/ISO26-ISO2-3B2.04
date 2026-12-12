package es.uclm.esi.iso2.servidor.estadisticas;

import es.uclm.esi.iso2.servidor.agendas.IAgendaService;
import es.uclm.esi.iso2.servidor.citas.CitaDAO;
import es.uclm.esi.iso2.servidor.citas.CitaService;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Base de datos H2 en memoria para las pruebas de CU11, con el mismo esquema que MySQL (DEC-093).
 * Cada objeto crea una base de datos nueva con dos recursos (1 «TAC 1» y 2 «Ecógrafo 1») y dos tipos
 * de prueba (1 «TAC de abdomen» y 2 «Ecografía abdominal»). Cada prueba añade lo que necesita.
 */
public final class BaseDatosEstadisticas {

    public static final String DNI = "12345678Z";

    private static int contador;

    private final FabricaConexiones conexiones;

    public BaseDatosEstadisticas() throws SQLException {
        contador++;
        conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:estadisticas" + contador + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ejecutar("INSERT INTO recurso (id, nombre) VALUES (1, 'TAC 1'), (2, 'Ecógrafo 1')");
        ejecutar("INSERT INTO tipo_prueba (id, nombre, duracion_minutos) VALUES "
                + "(1, 'TAC de abdomen', 30), (2, 'Ecografía abdominal', 15)");
    }

    public FabricaConexiones conexiones() {
        return conexiones;
    }

    /** Servicio real de CU13. CU11 solo usa sus listas, que no necesitan pacientes, solicitudes ni agendas. */
    public ICitaService citas() {
        return new CitaService(new CitaDAO(conexiones), null, null, (IAgendaService) null);
    }

    /** Solicitud sin cita. */
    public void solicitud(long id, String medico, int idTipoPrueba, String prioridad, String fecha, String estado)
            throws SQLException {
        ejecutar("INSERT INTO solicitud (id, dni_paciente, id_medico, id_tipo_prueba, indicacion_clinica, "
                + "justificacion, prioridad, fecha_solicitud, estado) VALUES (" + id + ", '" + DNI + "', '"
                + medico + "', " + idTipoPrueba + ", 'Dolor', 'Revisión', '" + prioridad + "', '" + fecha + "', '"
                + estado + "')");
    }

    /** Cita de la solicitud, con la duración indicada, y enlace desde la solicitud. */
    public void cita(long id, long idSolicitud, int idRecurso, int idTipoPrueba, String inicio, int minutos,
                     String estado) throws SQLException {
        ejecutar("INSERT INTO cita (id, dni_paciente, id_tipo_prueba, id_recurso, inicio, fin, duracion_minutos, "
                + "estado) VALUES (" + id + ", '" + DNI + "', " + idTipoPrueba + ", " + idRecurso + ", '" + inicio
                + "', DATEADD('MINUTE', " + minutos + ", TIMESTAMP '" + inicio + "'), " + minutos + ", '" + estado
                + "')");
        ejecutar("UPDATE solicitud SET id_cita = " + id + " WHERE id = " + idSolicitud);
    }

    /** Prueba de la solicitud (CU10). */
    public void prueba(long idSolicitud, String medico, String estado, String realizacion) throws SQLException {
        ejecutar("INSERT INTO prueba (id_solicitud, dni_paciente, id_medico, estado, fecha_hora_realizacion, "
                + "fecha_registro) VALUES (" + idSolicitud + ", '" + DNI + "', '" + medico + "', '" + estado + "', "
                + (realizacion == null ? "NULL" : "'" + realizacion + "'") + ", '2026-12-01 00:00:00')");
    }

    public int filas(String tabla) throws SQLException {
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tabla)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private void ejecutar(String sql) throws SQLException {
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement()) {
            st.executeUpdate(sql);
        }
    }
}

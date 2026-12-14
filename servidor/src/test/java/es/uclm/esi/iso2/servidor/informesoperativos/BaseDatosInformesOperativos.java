package es.uclm.esi.iso2.servidor.informesoperativos;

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
 * Base de datos H2 en memoria para las pruebas de CU16, con el mismo esquema que MySQL (DEC-093).
 * Cada objeto crea una base de datos nueva con dos recursos (1 «TAC 1» y 2 «Ecógrafo 1») y dos tipos
 * de prueba (1 «TAC de abdomen» y 2 «Ecografía abdominal»). Cada prueba añade lo que necesita.
 */
public final class BaseDatosInformesOperativos {

    private static final String DNI = "12345678Z";

    private static int contador;

    private final FabricaConexiones conexiones;

    public BaseDatosInformesOperativos() throws SQLException {
        contador++;
        conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:informesoperativos" + contador + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ejecutar("INSERT INTO recurso (id, nombre) VALUES (1, 'TAC 1'), (2, 'Ecógrafo 1')");
        ejecutar("INSERT INTO tipo_prueba (id, nombre, duracion_minutos) VALUES "
                + "(1, 'TAC de abdomen', 30), (2, 'Ecografía abdominal', 15)");
    }

    public FabricaConexiones conexiones() {
        return conexiones;
    }

    /** Servicio real de CU13. CU16 solo usa sus listas, que no necesitan pacientes, solicitudes ni agendas. */
    public ICitaService citas() {
        return new CitaService(new CitaDAO(conexiones), null, null, (IAgendaService) null);
    }

    /** Agenda de 08:00 a 20:00, sin franjas. */
    public void agenda(long id, int idRecurso, String fecha, String estado) throws SQLException {
        ejecutar("INSERT INTO agenda (id, id_recurso, fecha, apertura, cierre, estado) VALUES ("
                + id + ", " + idRecurso + ", '" + fecha + "', '08:00:00', '20:00:00', '" + estado + "')");
    }

    public void franja(long idAgenda, String inicio, String fin, String estado) throws SQLException {
        ejecutar("INSERT INTO franja_agenda (id_agenda, inicio, fin, estado) VALUES ("
                + idAgenda + ", '" + inicio + "', '" + fin + "', '" + estado + "')");
    }

    /**
     * Cita de 30 minutos.
     *
     * @param motivo motivo de cancelación, o {@code null} si no tiene
     */
    public void cita(int idRecurso, int idTipoPrueba, String inicio, String estado, String motivo)
            throws SQLException {
        ejecutar("INSERT INTO cita (dni_paciente, id_tipo_prueba, id_recurso, inicio, fin, duracion_minutos, estado, "
                + "motivo_cancelacion) VALUES ('" + DNI + "', " + idTipoPrueba + ", " + idRecurso + ", '" + inicio
                + "', DATEADD('MINUTE', 30, TIMESTAMP '" + inicio + "'), 30, '" + estado + "', " + texto(motivo) + ")");
    }

    /**
     * Entrada de la lista de espera con prioridad URGENTE, junto con su solicitud.
     *
     * @param resolucion fecha de resolución, o {@code null} si no tiene
     */
    public void espera(long idSolicitud, int idTipoPrueba, String estadoSolicitud, String entrada, String estado,
                       String resolucion) throws SQLException {
        ejecutar("INSERT INTO solicitud (id, dni_paciente, id_medico, id_tipo_prueba, indicacion_clinica, "
                + "justificacion, prioridad, fecha_solicitud, estado) VALUES (" + idSolicitud + ", '" + DNI
                + "', 'medico1', " + idTipoPrueba + ", 'Dolor', 'Revisión', 'URGENTE', '" + entrada + "', '"
                + estadoSolicitud + "')");
        ejecutar("INSERT INTO lista_espera (id_solicitud, dni_paciente, id_tipo_prueba, prioridad, fecha_entrada, "
                + "estado, fecha_resolucion) VALUES (" + idSolicitud + ", '" + DNI + "', " + idTipoPrueba
                + ", 'URGENTE', '" + entrada + "', '" + estado + "', " + texto(resolucion) + ")");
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

    private static String texto(String valor) {
        return valor == null ? "NULL" : "'" + valor + "'";
    }
}

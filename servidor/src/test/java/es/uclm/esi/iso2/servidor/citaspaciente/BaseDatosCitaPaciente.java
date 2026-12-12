package es.uclm.esi.iso2.servidor.citaspaciente;

import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Base de datos H2 en memoria para las pruebas cruzadas de CU01, creada con los mismos scripts que
 * MySQL (esquema y datos de ejemplo: pacientes, tipos de prueba y recursos). Cada llamada crea una
 * base de datos nueva y sin citas, con métodos para insertar citas y filas auxiliares a mano.
 */
final class BaseDatosCitaPaciente {

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    private BaseDatosCitaPaciente() {
    }

    static FabricaConexiones nueva() {
        String url = "jdbc:h2:mem:citaspaciente" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        FabricaConexiones conexiones = FabricaConexiones.jdbc(url, "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        return conexiones;
    }

    /**
     * Inserta una cita y devuelve su id. El tipo 1 es «Radiografía de tórax» (15 min) y el recurso 1
     * «Sala de rayos X 1»; el tipo 2 es «Ecografía abdominal» (30 min) y el recurso 2 «Ecógrafo 1».
     */
    static long insertarCita(FabricaConexiones conexiones, String dni, int idTipo, int idRecurso,
            LocalDateTime inicio, int duracionMinutos, String estado) throws SQLException {
        String sql = "INSERT INTO cita (dni_paciente, id_tipo_prueba, id_recurso, inicio, fin, duracion_minutos, estado) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, dni);
            ps.setInt(2, idTipo);
            ps.setInt(3, idRecurso);
            ps.setTimestamp(4, Timestamp.valueOf(inicio));
            ps.setTimestamp(5, Timestamp.valueOf(inicio.plusMinutes(duracionMinutos)));
            ps.setInt(6, duracionMinutos);
            ps.setString(7, estado);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return claves.getLong(1);
            }
        }
    }

    /** Inserta la fila auxiliar {@code cita_estado_paciente} de una cita. */
    static void insertarEstadoPaciente(FabricaConexiones conexiones, long idCita, String estadoPaciente)
            throws SQLException {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement("INSERT INTO cita_estado_paciente "
                     + "(id_cita, estado_paciente, fecha_actualizacion) VALUES (?, ?, ?)")) {
            ps.setLong(1, idCita);
            ps.setString(2, estadoPaciente);
            ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.of(2026, 12, 14, 9, 0)));
            ps.executeUpdate();
        }
    }

    /** Cuenta las filas de una tabla que cumplen la condición (por ejemplo {@code "id_cita = 3"}). */
    static int contar(FabricaConexiones conexiones, String tabla, String condicion) throws SQLException {
        try (Connection c = conexiones.abrir();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tabla + " WHERE " + condicion)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** Lee una columna de texto de la única fila que cumple la condición; {@code null} si es NULL. */
    static String texto(FabricaConexiones conexiones, String tabla, String columna, String condicion)
            throws SQLException {
        try (Connection c = conexiones.abrir();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT " + columna + " FROM " + tabla + " WHERE " + condicion)) {
            rs.next();
            return rs.getString(1);
        }
    }
}

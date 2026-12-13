package es.uclm.esi.iso2.servidor.opiniones;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a las tablas {@code incidencia_paciente} y {@code encuesta_satisfaccion} de CU04
 * (DEC-141). Para saber qué pruebas son del paciente solo lee las tablas de CU10 ({@code prueba}),
 * CU06 ({@code solicitud} y {@code tipo_prueba}), como CU03 (DEC-100), sin cambiarlas.
 */
public class OpinionDAO {

    private final FabricaConexiones conexiones;

    public OpinionDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    /**
     * Pruebas realizadas del paciente, de la más reciente a la más antigua, con si tienen ya una
     * encuesta suya.
     */
    public List<PruebaValorable> pruebasDelPaciente(String dni) {
        String sql = "SELECT p.id, COALESCE(t.nombre, ''), p.fecha_hora_realizacion, e.id "
                + "FROM prueba p "
                + "LEFT JOIN solicitud s ON s.id = p.id_solicitud "
                + "LEFT JOIN tipo_prueba t ON t.id = s.id_tipo_prueba "
                + "LEFT JOIN encuesta_satisfaccion e ON e.id_prueba = p.id "
                + "WHERE p.dni_paciente = ? AND p.estado = 'REALIZADA' "
                + "ORDER BY p.fecha_hora_realizacion DESC, p.id DESC";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, dni);
            List<PruebaValorable> pruebas = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long id = rs.getLong(1);
                    String tipo = rs.getString(2);
                    Timestamp fecha = rs.getTimestamp(3);
                    rs.getLong(4);
                    boolean valorada = !rs.wasNull();
                    pruebas.add(new PruebaValorable(id, tipo, fecha == null ? null : fecha.toLocalDateTime(),
                            valorada));
                }
            }
            return pruebas;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar las pruebas del paciente", e);
        }
    }

    /** {@code true} si la prueba existe, está realizada y es del paciente. */
    public boolean esPruebaRealizadaDe(String dni, long idPrueba) {
        String sql = "SELECT COUNT(*) FROM prueba WHERE id = ? AND dni_paciente = ? AND estado = 'REALIZADA'";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idPrueba);
            ps.setString(2, dni);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al comprobar la prueba del paciente", e);
        }
    }

    /** {@code true} si ya hay una encuesta de esa prueba. */
    public boolean existeEncuesta(long idPrueba) {
        String sql = "SELECT COUNT(*) FROM encuesta_satisfaccion WHERE id_prueba = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idPrueba);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al comprobar la encuesta de la prueba", e);
        }
    }

    /** Guarda una incidencia y devuelve la guardada, con su identificador. */
    public IncidenciaPaciente guardarIncidencia(String dni, CategoriaIncidencia categoria, Long idPrueba,
            String descripcion, LocalDateTime fechaHora) {
        String sql = "INSERT INTO incidencia_paciente (dni_paciente, categoria, id_prueba, descripcion, fecha_hora) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, dni);
            ps.setString(2, categoria.name());
            ps.setObject(3, idPrueba);
            ps.setString(4, descripcion);
            ps.setTimestamp(5, Timestamp.valueOf(fechaHora));
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return new IncidenciaPaciente(claves.getLong(1), categoria, idPrueba, descripcion, fechaHora);
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al guardar la incidencia", e);
        }
    }

    /**
     * Guarda una encuesta y devuelve la guardada, con su identificador.
     *
     * @throws OpinionException {@code ENCUESTA_YA_EXISTE} si otra petición guardó antes la de esa
     *                          prueba (el {@code UNIQUE} de {@code id_prueba}, RN-06)
     */
    public EncuestaSatisfaccion guardarEncuesta(String dni, long idPrueba, int trato, int espera, int instalaciones,
            String comentario, LocalDateTime fechaHora) {
        String sql = "INSERT INTO encuesta_satisfaccion (dni_paciente, id_prueba, trato, espera, instalaciones, "
                + "comentario, fecha_hora) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, dni);
            ps.setLong(2, idPrueba);
            ps.setInt(3, trato);
            ps.setInt(4, espera);
            ps.setInt(5, instalaciones);
            ps.setString(6, comentario.isEmpty() ? null : comentario);
            ps.setTimestamp(7, Timestamp.valueOf(fechaHora));
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return new EncuestaSatisfaccion(claves.getLong(1), idPrueba, trato, espera, instalaciones, comentario,
                        fechaHora);
            }
        } catch (SQLException e) {
            // Dos envíos a la vez: la otra petición guardó antes (solo si de verdad hay ya una encuesta).
            if (esViolacionDeIntegridad(e) && existeEncuesta(idPrueba)) {
                throw new OpinionException(CodigoError.ENCUESTA_YA_EXISTE);
            }
            throw new ErrorPersistencia("Error al guardar la encuesta", e);
        }
    }

    /** SQLState 23xxx: violación de una restricción de integridad (aquí, el UNIQUE de la prueba). */
    private static boolean esViolacionDeIntegridad(SQLException e) {
        String estado = e.getSQLState();
        return estado != null && estado.startsWith("23");
    }
}

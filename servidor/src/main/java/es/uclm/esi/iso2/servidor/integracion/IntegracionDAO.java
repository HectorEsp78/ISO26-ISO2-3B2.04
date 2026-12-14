package es.uclm.esi.iso2.servidor.integracion;

import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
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
import java.util.Optional;

/** Acceso a MySQL de CU20: la tabla {@code sistema_externo} (DEC-157). */
public class IntegracionDAO {

    private static final String COLUMNAS = "id, nombre, tipo, direccion, activo, estado_conexion, ultima_prueba";

    private final FabricaConexiones conexiones;

    public IntegracionDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    public List<SistemaExterno> listar() {
        String sql = "SELECT " + COLUMNAS + " FROM sistema_externo ORDER BY nombre, id";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<SistemaExterno> sistemas = new ArrayList<>();
            while (rs.next()) {
                sistemas.add(leer(rs));
            }
            return sistemas;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al leer los sistemas externos", e);
        }
    }

    public Optional<SistemaExterno> buscar(int id) {
        String sql = "SELECT " + COLUMNAS + " FROM sistema_externo WHERE id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leer(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar el sistema externo", e);
        }
    }

    /** ¿Hay otro sistema (distinto de {@code exceptoId}) con ese nombre, sin distinguir mayúsculas? */
    public boolean existeNombre(String nombre, int exceptoId) {
        String sql = "SELECT COUNT(*) FROM sistema_externo WHERE LOWER(nombre) = LOWER(?) AND id <> ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nombre);
            ps.setInt(2, exceptoId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al comprobar el nombre del sistema externo", e);
        }
    }

    /** Inserta el sistema, activo y sin probar. Si dos altas coinciden, la restricción UNIQUE da {@code SISTEMA_EXTERNO_DUPLICADO}. */
    public SistemaExterno insertar(String nombre, TipoSistemaExterno tipo, String direccion) {
        String sql = "INSERT INTO sistema_externo (nombre, tipo, direccion, activo, estado_conexion, ultima_prueba) "
                + "VALUES (?, ?, ?, TRUE, 'SIN_PROBAR', NULL)";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nombre);
            ps.setString(2, tipo.name());
            ps.setString(3, direccion);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return new SistemaExterno(claves.getInt(1), nombre, tipo, direccion, true, EstadoConexion.SIN_PROBAR,
                        null);
            }
        } catch (SQLException e) {
            throw traducir(e, "Error al guardar el sistema externo");
        }
    }

    /**
     * Cambia los datos del sistema.
     *
     * @param reiniciarPrueba {@code true} para dejarlo otra vez sin probar (cambió el tipo o la dirección)
     * @return {@code true} si existe
     */
    public boolean actualizar(int id, String nombre, TipoSistemaExterno tipo, String direccion,
            boolean reiniciarPrueba) {
        String sql = "UPDATE sistema_externo SET nombre = ?, tipo = ?, direccion = ?"
                + (reiniciarPrueba ? ", estado_conexion = 'SIN_PROBAR', ultima_prueba = NULL" : "") + " WHERE id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nombre);
            ps.setString(2, tipo.name());
            ps.setString(3, direccion);
            ps.setInt(4, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw traducir(e, "Error al modificar el sistema externo");
        }
    }

    /** Activa o desactiva el sistema. @return {@code true} si existe */
    public boolean actualizarActivo(int id, boolean activo) {
        String sql = "UPDATE sistema_externo SET activo = ? WHERE id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al cambiar el estado del sistema externo", e);
        }
    }

    /** Guarda el resultado y la fecha de la última prueba de conexión. @return {@code true} si existe */
    public boolean guardarPrueba(int id, EstadoConexion estado, LocalDateTime cuando) {
        String sql = "UPDATE sistema_externo SET estado_conexion = ?, ultima_prueba = ? WHERE id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, estado.name());
            ps.setTimestamp(2, Timestamp.valueOf(cuando));
            ps.setInt(3, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al guardar la prueba de conexión", e);
        }
    }

    // ---- Auxiliares ----

    private static SistemaExterno leer(ResultSet rs) throws SQLException {
        Timestamp ultima = rs.getTimestamp("ultima_prueba");
        return new SistemaExterno(rs.getInt("id"), rs.getString("nombre"),
                TipoSistemaExterno.valueOf(rs.getString("tipo")), rs.getString("direccion"), rs.getBoolean("activo"),
                EstadoConexion.valueOf(rs.getString("estado_conexion")),
                ultima == null ? null : ultima.toLocalDateTime());
    }

    /** Un error de integridad (SQLState 23…) al guardar solo puede ser el nombre repetido. */
    private static RuntimeException traducir(SQLException e, String mensaje) {
        String estado = e.getSQLState();
        if (estado != null && estado.startsWith("23")) {
            return new IntegracionException(CodigoError.SISTEMA_EXTERNO_DUPLICADO);
        }
        return new ErrorPersistencia(mensaje, e);
    }
}

package es.uclm.esi.iso2.servidor.autenticacion;

import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.Optional;

/**
 * Acceso con JDBC a las tablas {@code usuario} y {@code credencial} (DEC-161 y DEC-092). Solo lee
 * {@code usuario}; la escribe CU18.
 */
public class CredencialDAO implements ICredencialDAO {

    private final FabricaConexiones conexiones;

    public CredencialDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    @Override
    public Optional<CuentaAcceso> buscar(String identificador) {
        String sql = "SELECT u.id, u.rol, u.activo, c.hash, c.sal, c.intentos_fallidos, c.bloqueado_hasta "
                + "FROM usuario u JOIN credencial c ON c.id_usuario = u.id WHERE u.id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, identificador);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Timestamp bloqueo = rs.getTimestamp("bloqueado_hasta");
                return Optional.of(new CuentaAcceso(rs.getString("id"), Rol.valueOf(rs.getString("rol")),
                        rs.getBoolean("activo"), rs.getString("hash"), rs.getString("sal"),
                        rs.getInt("intentos_fallidos"), bloqueo == null ? null : bloqueo.toInstant()));
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar el usuario", e);
        }
    }

    @Override
    public void registrarFallo(String idUsuario, int intentosFallidos, Instant bloqueadoHasta) {
        String sql = "UPDATE credencial SET intentos_fallidos = ?, bloqueado_hasta = ? WHERE id_usuario = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, intentosFallidos);
            if (bloqueadoHasta == null) {
                ps.setNull(2, Types.TIMESTAMP);
            } else {
                ps.setTimestamp(2, Timestamp.from(bloqueadoHasta));
            }
            ps.setString(3, idUsuario);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al registrar el intento fallido", e);
        }
    }

    @Override
    public void reiniciarIntentos(String idUsuario) {
        String sql = "UPDATE credencial SET intentos_fallidos = 0, bloqueado_hasta = NULL WHERE id_usuario = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, idUsuario);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al reiniciar los intentos fallidos", e);
        }
    }
}

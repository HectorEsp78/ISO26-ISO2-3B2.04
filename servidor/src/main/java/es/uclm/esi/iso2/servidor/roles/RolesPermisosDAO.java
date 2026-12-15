package es.uclm.esi.iso2.servidor.roles;

import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.PermisoSistema;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Implementación JDBC de {@link IRolesPermisosDAO} compatible con MySQL y H2 (DEC-092 y DEC-093).
 * Opera directamente sobre la tabla {@code usuario} creada por CU23 y sobre las tablas
 * {@code permiso} y {@code rol_permiso} de CU18.
 */
public class RolesPermisosDAO implements IRolesPermisosDAO {

    private static final String BUSCAR_POR_ID = "SELECT id, nombre_completo, rol, activo, fecha_alta FROM usuario "
            + "WHERE LOWER(id) = LOWER(?)";

    private static final String CONTAR_ADMINS_ACTIVOS = "SELECT COUNT(*) FROM usuario "
            + "WHERE rol = 'ADMINISTRADOR' AND activo = TRUE";

    private static final String INSERTAR_USUARIO = "INSERT INTO usuario (id, nombre_completo, rol, activo, fecha_alta) "
            + "VALUES (?, ?, ?, ?, ?)";

    private static final String ACTUALIZAR_USUARIO = "UPDATE usuario SET nombre_completo = ?, rol = ? WHERE LOWER(id) = LOWER(?)";

    private static final String ACTUALIZAR_ESTADO = "UPDATE usuario SET activo = ? WHERE LOWER(id) = LOWER(?)";

    private static final String LISTAR_CATALOGO = "SELECT codigo, descripcion, modulo_cu FROM permiso "
            + "ORDER BY modulo_cu ASC, codigo ASC";

    private static final String LISTAR_PERMISOS_ROL = "SELECT codigo_permiso FROM rol_permiso "
            + "WHERE rol = ? ORDER BY codigo_permiso ASC";

    private static final String BORRAR_PERMISOS_ROL = "DELETE FROM rol_permiso WHERE rol = ?";

    private static final String INSERTAR_PERMISO_ROL = "INSERT INTO rol_permiso (rol, codigo_permiso) VALUES (?, ?)";

    private static final String TIENE_PERMISO = "SELECT COUNT(*) FROM rol_permiso "
            + "WHERE rol = ? AND codigo_permiso = ?";

    private final FabricaConexiones conexiones;

    public RolesPermisosDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    @Override
    public List<UsuarioSistema> buscarUsuarios(FiltroUsuariosDTO filtro) {
        FiltroUsuariosDTO f = filtro == null ? FiltroUsuariosDTO.SIN_FILTROS : filtro;
        StringBuilder sql = new StringBuilder(
                "SELECT id, nombre_completo, rol, activo, fecha_alta FROM usuario WHERE 1 = 1");
        List<Object> params = new ArrayList<>();

        if (f.texto() != null && !f.texto().isBlank()) {
            sql.append(" AND (LOWER(id) LIKE ? OR LOWER(nombre_completo) LIKE ?)");
            String patron = "%" + f.texto().strip().toLowerCase(Locale.ROOT) + "%";
            params.add(patron);
            params.add(patron);
        }
        if (f.rol() != null) {
            sql.append(" AND rol = ?");
            params.add(f.rol().name());
        }
        if (f.activo() != null) {
            sql.append(" AND activo = ?");
            params.add(f.activo());
        }
        sql.append(" ORDER BY id ASC");

        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            List<UsuarioSistema> lista = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(leerUsuario(rs));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar los usuarios del sistema", e);
        }
    }

    @Override
    public Optional<UsuarioSistema> buscarUsuarioPorId(String idUsuario) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(BUSCAR_POR_ID)) {
            ps.setString(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leerUsuario(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar el usuario", e);
        }
    }

    @Override
    public int contarAdministradoresActivos() {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(CONTAR_ADMINS_ACTIVOS);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al contar los administradores activos", e);
        }
    }

    @Override
    public UsuarioSistema crearUsuario(UsuarioSistema usuario) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(INSERTAR_USUARIO)) {
            ps.setString(1, usuario.idUsuario());
            ps.setString(2, usuario.nombreCompleto());
            ps.setString(3, usuario.rol().name());
            ps.setBoolean(4, usuario.activo());
            ps.setTimestamp(5, Timestamp.valueOf(usuario.fechaAlta()));
            ps.executeUpdate();
            return usuario;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al registrar el usuario", e);
        }
    }

    @Override
    public boolean actualizarUsuario(String idUsuario, String nombreCompleto, Rol nuevoRol) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(ACTUALIZAR_USUARIO)) {
            ps.setString(1, nombreCompleto);
            ps.setString(2, nuevoRol.name());
            ps.setString(3, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al actualizar el usuario", e);
        }
    }

    @Override
    public boolean actualizarEstadoUsuario(String idUsuario, boolean activo) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(ACTUALIZAR_ESTADO)) {
            ps.setBoolean(1, activo);
            ps.setString(2, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al actualizar el estado del usuario", e);
        }
    }

    @Override
    public List<PermisoSistema> listarCatalogoPermisos() {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(LISTAR_CATALOGO);
             ResultSet rs = ps.executeQuery()) {
            List<PermisoSistema> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(new PermisoSistema(rs.getString(1), rs.getString(2), rs.getString(3)));
            }
            return lista;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar el catálogo de permisos", e);
        }
    }

    @Override
    public List<String> listarCodigosPermisosRol(Rol rol) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(LISTAR_PERMISOS_ROL)) {
            ps.setString(1, rol.name());
            List<String> lista = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(rs.getString(1));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar los permisos del rol", e);
        }
    }

    @Override
    public void reemplazarPermisosRol(Rol rol, List<String> codigosPermiso) {
        try (Connection c = conexiones.abrir()) {
            boolean autoAnterior = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                try (PreparedStatement borrar = c.prepareStatement(BORRAR_PERMISOS_ROL)) {
                    borrar.setString(1, rol.name());
                    borrar.executeUpdate();
                }
                if (!codigosPermiso.isEmpty()) {
                    try (PreparedStatement insertar = c.prepareStatement(INSERTAR_PERMISO_ROL)) {
                        for (String codigo : codigosPermiso) {
                            insertar.setString(1, rol.name());
                            insertar.setString(2, codigo);
                            insertar.addBatch();
                        }
                        insertar.executeBatch();
                    }
                }
                c.commit();
            } catch (SQLException e) {
                try {
                    c.rollback();
                } catch (SQLException ignored) {
                    // se propaga el error original
                }
                throw e;
            } finally {
                c.setAutoCommit(autoAnterior);
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al actualizar los permisos del rol", e);
        }
    }

    @Override
    public boolean rolTienePermiso(Rol rol, String codigoPermiso) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(TIENE_PERMISO)) {
            ps.setString(1, rol.name());
            ps.setString(2, codigoPermiso);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al comprobar el permiso del rol", e);
        }
    }

    private static UsuarioSistema leerUsuario(ResultSet rs) throws SQLException {
        Timestamp alta = rs.getTimestamp(5);
        return new UsuarioSistema(rs.getString(1), rs.getString(2), Rol.valueOf(rs.getString(3)), rs.getBoolean(4),
                alta == null ? null : alta.toLocalDateTime());
    }
}

package es.uclm.esi.iso2.servidor.roles;

import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.PermisoSistema;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a datos de usuarios (tabla {@code usuario} de CU23) y permisos/roles (CU18).
 */
public interface IRolesPermisosDAO {

    List<UsuarioSistema> buscarUsuarios(FiltroUsuariosDTO filtro);

    Optional<UsuarioSistema> buscarUsuarioPorId(String idUsuario);

    int contarAdministradoresActivos();

    UsuarioSistema crearUsuario(UsuarioSistema usuario);

    boolean actualizarUsuario(String idUsuario, String nombreCompleto, Rol nuevoRol);

    boolean actualizarEstadoUsuario(String idUsuario, boolean activo);

    List<PermisoSistema> listarCatalogoPermisos();

    List<String> listarCodigosPermisosRol(Rol rol);

    void reemplazarPermisosRol(Rol rol, List<String> codigosPermiso);

    boolean rolTienePermiso(Rol rol, String codigoPermiso);
}

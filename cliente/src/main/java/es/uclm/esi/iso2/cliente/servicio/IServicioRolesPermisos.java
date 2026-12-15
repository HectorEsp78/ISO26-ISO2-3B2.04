package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.ActualizarPermisosRolRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AltaUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.ModificarUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PermisoSistema;
import es.uclm.esi.iso2.comun.dominio.PermisosRolDTO;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;

import java.util.List;

/**
 * Contrato del cliente para las operaciones de gestión de roles y permisos (CU18).
 */
public interface IServicioRolesPermisos {

    List<UsuarioSistema> buscarUsuarios(FiltroUsuariosDTO filtro);

    UsuarioSistema registrarUsuario(AltaUsuarioRequestDTO req);

    UsuarioSistema modificarUsuario(ModificarUsuarioRequestDTO req);

    UsuarioSistema cambiarEstadoUsuario(String idUsuario, boolean activo);

    List<PermisoSistema> listarCatalogoPermisos();

    PermisosRolDTO obtenerPermisosRol(Rol rol);

    PermisosRolDTO actualizarPermisosRol(ActualizarPermisosRolRequestDTO req);

    boolean comprobarPermiso(String idUsuario, String codigoPermiso);
}

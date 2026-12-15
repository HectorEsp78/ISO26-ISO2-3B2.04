package es.uclm.esi.iso2.servidor.roles;

import es.uclm.esi.iso2.comun.dominio.ActualizarPermisosRolRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AltaUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.ModificarUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PermisoSistema;
import es.uclm.esi.iso2.comun.dominio.PermisosRolDTO;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;

import java.util.List;

/**
 * Contrato de servicio en el servidor para CU18 «Gestionar roles y permisos».
 */
public interface IRolesPermisosService {

    List<UsuarioSistema> buscarUsuarios(FiltroUsuariosDTO filtro);

    UsuarioSistema registrarUsuario(AltaUsuarioRequestDTO req);

    UsuarioSistema modificarUsuario(ModificarUsuarioRequestDTO req);

    UsuarioSistema cambiarEstadoUsuario(String idUsuario, boolean activo);

    List<PermisoSistema> listarCatalogoPermisos();

    PermisosRolDTO obtenerPermisosRol(Rol rol);

    PermisosRolDTO actualizarPermisosRol(ActualizarPermisosRolRequestDTO req);

    void comprobarPermiso(String idUsuario, String codigoPermiso);

    boolean tienePermiso(String idUsuario, String codigoPermiso);

    /** Comprobación transversal invocada por {@code ManejadorPeticiones} tras verificar sesión (CU23). */
    void comprobarOperacion(Sesion sesion, String operacion);
}

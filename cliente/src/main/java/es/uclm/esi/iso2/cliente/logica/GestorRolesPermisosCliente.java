package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioRolesPermisos;
import es.uclm.esi.iso2.cliente.servicio.IServicioRolesPermisos;
import es.uclm.esi.iso2.comun.dominio.ActualizarPermisosRolRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AltaUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.ModificarUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PermisoSistema;
import es.uclm.esi.iso2.comun.dominio.PermisosRolDTO;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;
import es.uclm.esi.iso2.comun.dominio.ValidadorRolesPermisos;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloRolesPermisos;

import java.util.List;
import java.util.Optional;

/**
 * Controlador de lógica del cliente para CU18 «Gestionar roles y permisos» (DEC-059).
 */
public class GestorRolesPermisosCliente {

    private final IServicioRolesPermisos servicio;
    private final ValidadorRolesPermisos validador;

    public GestorRolesPermisosCliente(IServicioRolesPermisos servicio) {
        this(servicio, new ValidadorRolesPermisos());
    }

    public GestorRolesPermisosCliente(IServicioRolesPermisos servicio, ValidadorRolesPermisos validador) {
        this.servicio = servicio;
        this.validador = validador;
    }

    public ResultadoRolesPermisos<List<UsuarioSistema>> buscarUsuarios(FiltroUsuariosDTO filtro) {
        try {
            List<UsuarioSistema> usuarios = servicio.buscarUsuarios(filtro);
            return ResultadoRolesPermisos.ok(usuarios, MensajesRolesPermisos.recuentoUsuarios(usuarios.size()));
        } catch (ExcepcionServicioRolesPermisos e) {
            return fallo(e);
        }
    }

    public ResultadoRolesPermisos<UsuarioSistema> registrarUsuario(String idUsuario, String nombreCompleto, Rol rol) {
        AltaUsuarioRequestDTO req = new AltaUsuarioRequestDTO(idUsuario, nombreCompleto, rol);
        Optional<ErrorCampo> err = validador.validarAlta(req);
        if (err.isPresent()) {
            return ResultadoRolesPermisos.error(
                    MensajesRolesPermisos.mensaje(err.get().codigo(), err.get().campo()), err.get().campo());
        }
        try {
            UsuarioSistema creado = servicio.registrarUsuario(
                    new AltaUsuarioRequestDTO(idUsuario.strip(), nombreCompleto.strip(), rol));
            return ResultadoRolesPermisos.ok(creado, MensajesRolesPermisos.usuarioRegistrado(creado));
        } catch (ExcepcionServicioRolesPermisos e) {
            return fallo(e);
        }
    }

    public ResultadoRolesPermisos<UsuarioSistema> modificarUsuario(String idUsuario, String nombreCompleto, Rol rol) {
        ModificarUsuarioRequestDTO req = new ModificarUsuarioRequestDTO(idUsuario, nombreCompleto, rol);
        Optional<ErrorCampo> err = validador.validarModificacion(req);
        if (err.isPresent()) {
            return ResultadoRolesPermisos.error(
                    MensajesRolesPermisos.mensaje(err.get().codigo(), err.get().campo()), err.get().campo());
        }
        try {
            UsuarioSistema modificado = servicio.modificarUsuario(
                    new ModificarUsuarioRequestDTO(idUsuario.strip(), nombreCompleto.strip(), rol));
            return ResultadoRolesPermisos.ok(modificado, MensajesRolesPermisos.usuarioModificado(modificado));
        } catch (ExcepcionServicioRolesPermisos e) {
            return fallo(e);
        }
    }

    public ResultadoRolesPermisos<UsuarioSistema> cambiarEstado(String idUsuario, boolean activo) {
        Optional<ErrorCampo> err = validador.validarIdUsuario(idUsuario);
        if (err.isPresent()) {
            return ResultadoRolesPermisos.error(
                    MensajesRolesPermisos.mensaje(err.get().codigo(), err.get().campo()), err.get().campo());
        }
        try {
            UsuarioSistema actualizado = servicio.cambiarEstadoUsuario(idUsuario.strip(), activo);
            return ResultadoRolesPermisos.ok(actualizado, MensajesRolesPermisos.estadoCambiado(actualizado));
        } catch (ExcepcionServicioRolesPermisos e) {
            return fallo(e);
        }
    }

    public ResultadoRolesPermisos<List<PermisoSistema>> cargarCatalogoPermisos() {
        try {
            List<PermisoSistema> catalogo = servicio.listarCatalogoPermisos();
            return ResultadoRolesPermisos.ok(catalogo, catalogo.size() + " permisos en el catálogo.");
        } catch (ExcepcionServicioRolesPermisos e) {
            return fallo(e);
        }
    }

    public ResultadoRolesPermisos<PermisosRolDTO> obtenerPermisosRol(Rol rol) {
        if (rol == null) {
            return ResultadoRolesPermisos.error(
                    MensajesRolesPermisos.mensaje(CodigoError.CAMPO_OBLIGATORIO, ProtocoloRolesPermisos.CAMPO_ROL),
                    ProtocoloRolesPermisos.CAMPO_ROL);
        }
        try {
            PermisosRolDTO dto = servicio.obtenerPermisosRol(rol);
            return ResultadoRolesPermisos.ok(dto, "Permisos cargados para " + MensajesRolesPermisos.rol(rol) + ".");
        } catch (ExcepcionServicioRolesPermisos e) {
            return fallo(e);
        }
    }

    public ResultadoRolesPermisos<PermisosRolDTO> guardarPermisosRol(Rol rol, List<String> codigosPermiso) {
        if (rol == null) {
            return ResultadoRolesPermisos.error(
                    MensajesRolesPermisos.mensaje(CodigoError.CAMPO_OBLIGATORIO, ProtocoloRolesPermisos.CAMPO_ROL),
                    ProtocoloRolesPermisos.CAMPO_ROL);
        }
        List<String> lista = codigosPermiso == null ? List.of() : List.copyOf(codigosPermiso);
        if (rol == Rol.ADMINISTRADOR && !lista.contains(ValidadorRolesPermisos.PERMISO_PROTEGIDO_ADMIN)) {
            return ResultadoRolesPermisos.error(
                    MensajesRolesPermisos.mensaje(CodigoError.PERMISO_PROTEGIDO,
                            ValidadorRolesPermisos.PERMISO_PROTEGIDO_ADMIN));
        }
        try {
            PermisosRolDTO guardado = servicio.actualizarPermisosRol(new ActualizarPermisosRolRequestDTO(rol, lista));
            return ResultadoRolesPermisos.ok(guardado,
                    MensajesRolesPermisos.permisosGuardados(guardado.rol(), guardado.permisosConcedidos().size()));
        } catch (ExcepcionServicioRolesPermisos e) {
            return fallo(e);
        }
    }

    private static <T> ResultadoRolesPermisos<T> fallo(ExcepcionServicioRolesPermisos e) {
        String campo = e.codigo() == CodigoError.USUARIO_DUPLICADO
                || e.codigo() == CodigoError.USUARIO_NO_ENCONTRADO
                ? ProtocoloRolesPermisos.CAMPO_ID_USUARIO
                : null;
        return ResultadoRolesPermisos.error(MensajesRolesPermisos.mensaje(e.codigo(), e.detalle()), campo);
    }
}

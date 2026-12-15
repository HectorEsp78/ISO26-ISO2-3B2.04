package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;
import es.uclm.esi.iso2.comun.dominio.ValidadorRolesPermisos;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloRolesPermisos;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Mensajes de usuario para CU18 «Gestionar roles y permisos».
 */
public final class MensajesRolesPermisos {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static final String SIN_USUARIOS = "No se han encontrado usuarios con los criterios indicados.";

    private MensajesRolesPermisos() {
    }

    public static String recuentoUsuarios(int total) {
        if (total == 0) {
            return SIN_USUARIOS;
        }
        return total == 1 ? "1 usuario encontrado." : total + " usuarios encontrados.";
    }

    public static String usuarioRegistrado(UsuarioSistema u) {
        return "Usuario '" + u.idUsuario() + "' registrado con el rol " + rol(u.rol()) + ".";
    }

    public static String usuarioModificado(UsuarioSistema u) {
        return "Usuario '" + u.idUsuario() + "' actualizado: " + u.nombreCompleto() + ", " + rol(u.rol()) + ".";
    }

    public static String estadoCambiado(UsuarioSistema u) {
        return "Usuario '" + u.idUsuario() + "' " + (u.activo() ? "activado." : "desactivado.");
    }

    public static String permisosGuardados(Rol rol, int cantidad) {
        return "Permisos de " + rol(rol) + " actualizados (" + cantidad + " concedidos).";
    }

    public static String rol(Rol rol) {
        return rol == null ? "Todos" : MensajesAcceso.rol(rol);
    }

    /** Fecha y hora de alta para la tabla de usuarios; vacía si no se conoce. */
    public static String fechaAlta(LocalDateTime fecha) {
        return fecha == null ? "" : FORMATO_FECHA.format(fecha);
    }

    public static String estado(boolean activo) {
        return activo ? "ACTIVO" : "INACTIVO";
    }

    public static String mensaje(CodigoError codigo, String detalle) {
        return switch (codigo) {
            case CAMPO_OBLIGATORIO -> campoObligatorio(detalle);
            case CAMPO_NO_VALIDO -> campoNoValido(detalle);
            case USUARIO_DUPLICADO -> "Ya existe un usuario con el identificador '" + detalle + "'.";
            case USUARIO_NO_ENCONTRADO -> "No se ha encontrado el usuario '" + detalle + "'.";
            case ROL_NO_ENCONTRADO -> "El rol seleccionado no es válido.";
            case PERMISO_NO_ENCONTRADO -> "El permiso '" + detalle + "' no existe en el catálogo.";
            case ULTIMO_ADMINISTRADOR -> "No se puede desactivar ni cambiar de rol al último administrador activo.";
            case PERMISO_PROTEGIDO -> "No se puede revocar el permiso "
                    + ValidadorRolesPermisos.PERMISO_PROTEGIDO_ADMIN + " del rol Administrador.";
            case ACCESO_DENEGADO -> "Acceso denegado: no tiene permiso para realizar esta operación.";
            default -> MensajesAcceso.mensaje(codigo, detalle);
        };
    }

    private static String campoObligatorio(String campo) {
        if (ProtocoloRolesPermisos.CAMPO_ID_USUARIO.equals(campo)) {
            return "El identificador de usuario es obligatorio.";
        }
        if (ProtocoloRolesPermisos.CAMPO_NOMBRE.equals(campo)) {
            return "El nombre completo es obligatorio.";
        }
        if (ProtocoloRolesPermisos.CAMPO_ROL.equals(campo)) {
            return "Debe seleccionar un rol.";
        }
        return "Complete todos los campos obligatorios.";
    }

    private static String campoNoValido(String campo) {
        if (ProtocoloRolesPermisos.CAMPO_ID_USUARIO.equals(campo)) {
            return "El identificador debe tener entre " + ValidadorRolesPermisos.MIN_ID_USUARIO + " y "
                    + ValidadorRolesPermisos.MAX_ID_USUARIO + " caracteres (letras, dígitos, ., _ o -).";
        }
        if (ProtocoloRolesPermisos.CAMPO_NOMBRE.equals(campo)) {
            return "El nombre completo debe tener entre " + ValidadorRolesPermisos.MIN_NOMBRE + " y "
                    + ValidadorRolesPermisos.MAX_NOMBRE + " caracteres.";
        }
        return "Alguno de los datos introducidos no es válido.";
    }
}

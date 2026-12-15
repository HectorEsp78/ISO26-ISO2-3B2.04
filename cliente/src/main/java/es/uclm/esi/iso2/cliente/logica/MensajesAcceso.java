package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;

/**
 * Mensajes de CU23 para quien entra en el sistema. No dicen si falla el usuario o la contraseña (RN-02).
 */
public final class MensajesAcceso {

    public static final String SESION_CERRADA = "Has cerrado la sesión.";

    private MensajesAcceso() {
    }

    /** Nombre del campo tal y como aparece en la pantalla. */
    public static String etiqueta(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloAcceso.CAMPO_IDENTIFICADOR -> "Identificador";
            case ProtocoloAcceso.CAMPO_CONTRASENA -> "Contraseña";
            default -> "";
        };
    }

    /** Qué se espera en cada campo. */
    public static String formatoEsperado(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloAcceso.CAMPO_IDENTIFICADOR -> "un identificador de 1 a 20 caracteres";
            case ProtocoloAcceso.CAMPO_CONTRASENA -> "una contraseña de 1 a 128 caracteres";
            default -> "un valor válido";
        };
    }

    /** Nombre del rol para la barra de la ventana. */
    public static String rol(Rol rol) {
        return switch (rol) {
            case PACIENTE -> "Paciente";
            case MEDICO -> "Médico";
            case ADMINISTRATIVO -> "Personal administrativo";
            case ADMINISTRADOR -> "Administrador del sistema";
            case DESCONOCIDO -> "Desconocido";
        };
    }

    /**
     * Mensaje de un código de error.
     *
     * @param detalle campo que falla o minutos que faltan para el desbloqueo; puede ser {@code null}
     */
    public static String mensaje(CodigoError codigo, String detalle) {
        String etiqueta = etiqueta(detalle);
        return switch (codigo) {
            case CAMPO_OBLIGATORIO -> etiqueta.isEmpty()
                    ? "Falta un campo obligatorio."
                    : "Falta el campo obligatorio «" + etiqueta + "».";
            case CAMPO_NO_VALIDO -> etiqueta.isEmpty()
                    ? "Hay un campo con un formato no válido."
                    : "El campo «" + etiqueta + "» no es válido: debe ser " + formatoEsperado(detalle) + ".";
            case CREDENCIALES_INCORRECTAS -> "Identificador o contraseña incorrectos.";
            case CUENTA_BLOQUEADA -> "La cuenta está bloqueada por demasiados intentos fallidos. "
                    + "Inténtalo de nuevo " + espera(detalle) + ".";
            case CUENTA_DESACTIVADA -> "Tu cuenta está desactivada. Contacta con el administrador del sistema.";
            case SESION_NO_VALIDA -> "La sesión no es válida o ha terminado. Vuelve a iniciar sesión.";
            default -> MensajesError.mensaje(codigo, null);
        };
    }

    private static String espera(String minutos) {
        if ("1".equals(minutos)) {
            return "en 1 minuto";
        }
        return minutos == null || minutos.isBlank() ? "más tarde" : "en " + minutos + " minutos";
    }
}

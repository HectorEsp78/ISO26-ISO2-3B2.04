package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloNotificaciones;

/**
 * Mensajes de CU02 para el paciente. Se le habla de tú y no se le dan detalles internos: una
 * notificación de otro paciente se trata igual que una que no existe (RN-07 y FA-08).
 */
public final class MensajesNotificaciones {

    public static final String SIN_NOTIFICACIONES = "No tienes notificaciones.";

    private MensajesNotificaciones() {
    }

    /** Nombre del campo tal y como aparece en la pantalla. */
    public static String etiqueta(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloNotificaciones.CAMPO_DNI -> "DNI/NIE";
            case ProtocoloNotificaciones.CAMPO_ID -> "Notificación";
            default -> "";
        };
    }

    /** Qué se espera en cada campo. */
    public static String formatoEsperado(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloNotificaciones.CAMPO_DNI -> "un DNI (8 números y letra) o NIE (X, Y o Z, 7 números y letra)";
            case ProtocoloNotificaciones.CAMPO_ID -> "un número";
            default -> "un valor válido";
        };
    }

    /** Mensaje de un código de error, con el campo si es un error de campo. */
    public static String mensaje(CodigoError codigo, String campo) {
        String etiqueta = etiqueta(campo);
        return switch (codigo) {
            case CAMPO_OBLIGATORIO -> etiqueta.isEmpty()
                    ? "Falta un campo obligatorio."
                    : "Falta el campo obligatorio «" + etiqueta + "».";
            case CAMPO_NO_VALIDO -> etiqueta.isEmpty()
                    ? "Hay un campo con un formato no válido."
                    : "El campo «" + etiqueta + "» no es válido: debe ser " + formatoEsperado(campo) + ".";
            case NOTIFICACION_NO_ENCONTRADA -> "Esa notificación no está entre las tuyas.";
            default -> MensajesError.mensaje(codigo, null);
        };
    }
}

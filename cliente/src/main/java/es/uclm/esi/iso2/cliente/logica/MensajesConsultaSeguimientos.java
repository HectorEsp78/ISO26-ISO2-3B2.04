package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConsultaSeguimientos;

/**
 * Mensajes de CU05 para el paciente. Se le habla de tú y no se le dan detalles internos: por
 * ejemplo, un seguimiento de otro paciente se trata igual que uno que no existe.
 */
public final class MensajesConsultaSeguimientos {

    public static final String SIN_SEGUIMIENTOS = "No tienes seguimientos de pruebas.";
    public static final String SIN_REVISIONES = "Este seguimiento todavía no tiene revisiones generadas.";

    private MensajesConsultaSeguimientos() {
    }

    /** Nombre del campo tal y como aparece en la pantalla. */
    public static String etiqueta(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloConsultaSeguimientos.CAMPO_DNI -> "DNI/NIE";
            case ProtocoloConsultaSeguimientos.CAMPO_ID_SEGUIMIENTO -> "Seguimiento";
            default -> "";
        };
    }

    /** Qué se espera en cada campo. */
    public static String formatoEsperado(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloConsultaSeguimientos.CAMPO_DNI ->
                    "un DNI (8 números y letra) o NIE (X, Y o Z, 7 números y letra)";
            case ProtocoloConsultaSeguimientos.CAMPO_ID_SEGUIMIENTO -> "un número positivo";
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
            case PACIENTE_NO_ENCONTRADO -> "No hay ningún paciente registrado con ese DNI/NIE.";
            case PACIENTE_DE_BAJA -> "Ese paciente está dado de baja y no puede consultar sus seguimientos.";
            case SEGUIMIENTO_NO_ENCONTRADO -> "Ese seguimiento no está entre los tuyos.";
            default -> MensajesError.mensaje(codigo, null);
        };
    }
}

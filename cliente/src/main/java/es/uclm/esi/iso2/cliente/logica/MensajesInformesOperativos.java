package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformesOperativos;

/**
 * Mensajes de CU16 para el personal administrativo.
 */
public final class MensajesInformesOperativos {

    public static final String SIN_DATOS = "No hay datos en el periodo.";
    public static final String FUERA_DE_AGENDA =
            "Las citas fuera de agenda no se incluyen en el porcentaje de ocupación.";

    private MensajesInformesOperativos() {
    }

    /** Nombre del campo tal y como aparece en la pantalla. */
    public static String etiqueta(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloInformesOperativos.CAMPO_DESDE -> "Desde";
            case ProtocoloInformesOperativos.CAMPO_HASTA -> "Hasta";
            case ProtocoloInformesOperativos.CAMPO_RECURSO -> "Recurso";
            case ProtocoloInformesOperativos.CAMPO_TIPO_PRUEBA -> "Tipo de prueba";
            default -> "";
        };
    }

    /** Qué se espera en cada campo. */
    public static String formatoEsperado(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloInformesOperativos.CAMPO_DESDE -> "una fecha dd/mm/aaaa";
            case ProtocoloInformesOperativos.CAMPO_HASTA ->
                    "una fecha dd/mm/aaaa que no sea anterior a «Desde»";
            case ProtocoloInformesOperativos.CAMPO_RECURSO -> "un recurso que exista";
            case ProtocoloInformesOperativos.CAMPO_TIPO_PRUEBA -> "un tipo de prueba que exista";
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
            default -> MensajesError.mensaje(codigo, null);
        };
    }
}

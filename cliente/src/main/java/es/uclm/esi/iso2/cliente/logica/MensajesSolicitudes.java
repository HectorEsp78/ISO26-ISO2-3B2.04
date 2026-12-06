package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;

/**
 * Mensajes de los errores de campo de CU06: dicen cuál es el campo y qué se espera de él.
 */
public final class MensajesSolicitudes {

    private MensajesSolicitudes() {
    }

    /** Nombre del campo tal y como aparece en las pantallas. */
    public static String etiqueta(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloSolicitudes.CAMPO_DNI -> "DNI/NIE";
            case ProtocoloSolicitudes.CAMPO_MEDICO -> "Médico";
            case ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA -> "Tipo de prueba";
            case ProtocoloSolicitudes.CAMPO_INDICACION -> "Indicación clínica";
            case ProtocoloSolicitudes.CAMPO_JUSTIFICACION -> "Justificación";
            case ProtocoloSolicitudes.CAMPO_PRIORIDAD -> "Prioridad";
            case ProtocoloSolicitudes.CAMPO_DESDE -> "Desde";
            case ProtocoloSolicitudes.CAMPO_HASTA -> "Hasta";
            case ProtocoloSolicitudes.CAMPO_ID -> "Solicitud";
            default -> "";
        };
    }

    /** Qué se espera en cada campo. */
    public static String formatoEsperado(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloSolicitudes.CAMPO_DNI -> "un DNI/NIE válido";
            case ProtocoloSolicitudes.CAMPO_MEDICO -> "de 1 a 20 caracteres";
            case ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA -> "un tipo de prueba del catálogo";
            case ProtocoloSolicitudes.CAMPO_INDICACION, ProtocoloSolicitudes.CAMPO_JUSTIFICACION ->
                    "de 1 a 500 caracteres";
            case ProtocoloSolicitudes.CAMPO_PRIORIDAD -> "URGENTE, PREFERENTE u ORDINARIO";
            case ProtocoloSolicitudes.CAMPO_DESDE, ProtocoloSolicitudes.CAMPO_HASTA ->
                    "una fecha dd/mm/aaaa, y «Hasta» no puede ser anterior a «Desde»";
            case ProtocoloSolicitudes.CAMPO_ID -> "un número";
            default -> "un valor válido";
        };
    }

    /** Mensaje de un error de validación de un campo. */
    public static String mensajeDeCampo(CodigoError codigo, String campo) {
        String etiqueta = etiqueta(campo);
        return switch (codigo) {
            case CAMPO_OBLIGATORIO -> etiqueta.isEmpty()
                    ? "Falta un campo obligatorio."
                    : "Falta el campo obligatorio «" + etiqueta + "».";
            case CAMPO_NO_VALIDO -> etiqueta.isEmpty()
                    ? "Hay un campo con un formato no válido."
                    : "El campo «" + etiqueta + "» no es válido: debe ser " + formatoEsperado(campo) + ".";
            default -> mensaje(codigo);
        };
    }

    /** Mensaje de un código de error en la pantalla de solicitudes. */
    public static String mensaje(CodigoError codigo) {
        return MensajesError.mensaje(codigo, null);
    }
}

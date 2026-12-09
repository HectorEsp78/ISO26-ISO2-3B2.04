package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloListasEspera;

/**
 * Traduce los errores del protocolo de listas de espera (CU15) a mensajes para el personal administrativo.
 */
public final class MensajesListasEspera {

    private MensajesListasEspera() {
    }

    /** Nombre del campo tal y como aparece en pantalla. */
    public static String etiqueta(String campo) {
        return switch (campo) {
            case ProtocoloListasEspera.CAMPO_ID -> "Entrada";
            case ProtocoloListasEspera.CAMPO_SOLICITUD -> "ID de solicitud";
            case ProtocoloListasEspera.CAMPO_DNI -> "DNI/NIE del paciente";
            case ProtocoloListasEspera.CAMPO_TIPO_PRUEBA -> "Tipo de prueba";
            case ProtocoloListasEspera.CAMPO_PRIORIDAD -> "Prioridad";
            case ProtocoloListasEspera.CAMPO_ESTADO -> "Estado";
            case ProtocoloListasEspera.CAMPO_MOTIVO -> "Motivo";
            case ProtocoloListasEspera.CAMPO_OBSERVACIONES -> "Observaciones";
            case ProtocoloListasEspera.CAMPO_RECURSO -> "Recurso";
            case ProtocoloListasEspera.CAMPO_DESDE -> "Desde";
            case ProtocoloListasEspera.CAMPO_HASTA -> "Hasta";
            case ProtocoloListasEspera.CAMPO_INICIO -> "Hueco";
            case ProtocoloListasEspera.CAMPO_DURACION -> "Duración (min)";
            default -> campo;
        };
    }

    /** Explicación del formato esperado para cada campo. */
    public static String formatoEsperado(String campo) {
        return switch (campo) {
            case ProtocoloListasEspera.CAMPO_ID, ProtocoloListasEspera.CAMPO_SOLICITUD ->
                    "un número entero positivo";
            case ProtocoloListasEspera.CAMPO_DNI ->
                    "8 dígitos y letra (DNI) o X/Y/Z, 7 dígitos y letra (NIE)";
            case ProtocoloListasEspera.CAMPO_PRIORIDAD -> "Urgente, Preferente u Ordinario";
            case ProtocoloListasEspera.CAMPO_MOTIVO -> "un texto de entre 1 y 255 caracteres";
            case ProtocoloListasEspera.CAMPO_OBSERVACIONES -> "un texto de hasta 500 caracteres";
            case ProtocoloListasEspera.CAMPO_RECURSO -> "uno de los de la lista";
            case ProtocoloListasEspera.CAMPO_DESDE -> "una fecha dd/mm/aaaa";
            case ProtocoloListasEspera.CAMPO_HASTA -> "una fecha dd/mm/aaaa no anterior a «Desde»";
            case ProtocoloListasEspera.CAMPO_DURACION -> "un número entero positivo de minutos";
            default -> "un valor válido";
        };
    }

    /** Mensaje legible para un código de error y su detalle opcional. */
    public static String mensaje(CodigoError codigo, String detalle) {
        return switch (codigo) {
            case CAMPO_OBLIGATORIO -> detalle == null
                    ? "Falta un campo obligatorio."
                    : "Falta el campo obligatorio «" + etiqueta(detalle) + "».";
            case CAMPO_NO_VALIDO -> detalle == null
                    ? "Hay un campo con un formato no válido."
                    : "El campo «" + etiqueta(detalle) + "» no es válido: debe ser " + formatoEsperado(detalle) + ".";
            case ENTRADA_ESPERA_NO_ENCONTRADA -> "No existe esa entrada en la lista de espera.";
            case ENTRADA_ESPERA_DUPLICADA -> "La solicitud ya tiene una entrada activa (EN_ESPERA) en la lista.";
            case ENTRADA_ESPERA_NO_MODIFICABLE ->
                    "La entrada ya está asignada o retirada y es de solo lectura.";
            case PRIORIDAD_SIN_CAMBIO -> "La nueva prioridad debe ser distinta a la actual.";
            case SIN_HUECOS_DISPONIBLES ->
                    "No hay huecos disponibles para el recurso y rango de fechas indicados.";
            case FUERA_DE_AGENDA ->
                    "El hueco seleccionado queda fuera de una franja disponible de la agenda.";
            case SOLAPE_RECURSO ->
                    "El recurso ya tiene otra cita programada en ese horario. Se actualizarán los huecos.";
            case SOLAPE_PACIENTE ->
                    "El paciente ya tiene otra cita programada en ese horario. Se actualizarán los huecos.";
            case PACIENTE_DE_BAJA ->
                    "El paciente está dado de baja: no puede permanecer ni ser citado desde la lista de espera.";
            case SOLICITUD_NO_ENCONTRADA -> "No existe ninguna solicitud con ese identificador.";
            case SOLICITUD_NO_MODIFICABLE ->
                    "La solicitud no está en estado PENDIENTE_DE_CITAR.";
            default -> MensajesError.mensaje(codigo, null);
        };
    }
}

package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;

/**
 * Traduce los errores de agendas (DEC-119 y DEC-120) a mensajes para el personal administrativo.
 *
 * <p>Los errores propios de las agendas se resuelven aquí. El resto (sin conexión, error interno...)
 * se delegan en {@link MensajesError}, para no repetirlos ni tocar ese archivo.</p>
 */
public final class MensajesAgendas {

    private MensajesAgendas() {
    }

    /** Nombre del campo tal y como aparece en pantalla. */
    public static String etiqueta(String campo) {
        return switch (campo) {
            case ProtocoloAgendas.CAMPO_ID, ProtocoloAgendas.CAMPO_ID_AGENDA -> "Agenda";
            case ProtocoloAgendas.CAMPO_RECURSO -> "Recurso";
            case ProtocoloAgendas.CAMPO_FECHA -> "Fecha";
            case ProtocoloAgendas.CAMPO_APERTURA -> "Apertura";
            case ProtocoloAgendas.CAMPO_CIERRE -> "Cierre";
            case ProtocoloAgendas.CAMPO_OBSERVACIONES -> "Observaciones";
            case ProtocoloAgendas.CAMPO_ID_FRANJA -> "Franja";
            case ProtocoloAgendas.CAMPO_INICIO -> "Inicio";
            case ProtocoloAgendas.CAMPO_FIN -> "Fin";
            case ProtocoloAgendas.CAMPO_ESTADO -> "Estado";
            case ProtocoloAgendas.CAMPO_MOTIVO -> "Motivo de bloqueo";
            case ProtocoloAgendas.CAMPO_DESDE -> "Desde";
            case ProtocoloAgendas.CAMPO_HASTA -> "Hasta";
            default -> campo;
        };
    }

    /** Explicación de lo que se espera en cada campo. */
    public static String formatoEsperado(String campo) {
        return switch (campo) {
            case ProtocoloAgendas.CAMPO_RECURSO -> "uno de los de la lista";
            case ProtocoloAgendas.CAMPO_FECHA, ProtocoloAgendas.CAMPO_DESDE ->
                    "una fecha dd/mm/aaaa no anterior a hoy";
            case ProtocoloAgendas.CAMPO_HASTA -> "una fecha dd/mm/aaaa que no sea anterior a «Desde»";
            case ProtocoloAgendas.CAMPO_APERTURA, ProtocoloAgendas.CAMPO_CIERRE,
                    ProtocoloAgendas.CAMPO_INICIO, ProtocoloAgendas.CAMPO_FIN ->
                    "una hora hh:mm, por ejemplo 09:30";
            case ProtocoloAgendas.CAMPO_OBSERVACIONES -> "un texto de hasta 500 caracteres";
            case ProtocoloAgendas.CAMPO_MOTIVO -> "un texto de hasta 255 caracteres";
            case ProtocoloAgendas.CAMPO_ESTADO -> "Disponible o Bloqueada";
            default -> "un valor válido";
        };
    }

    /** Mensaje para un error; {@code detalle} es el campo que falla, o {@code null}. */
    public static String mensaje(CodigoError codigo, String detalle) {
        return switch (codigo) {
            case CAMPO_OBLIGATORIO -> detalle == null
                    ? "Falta un campo obligatorio."
                    : "Falta el campo obligatorio «" + etiqueta(detalle) + "».";
            case CAMPO_NO_VALIDO -> detalle == null
                    ? "Hay un campo con un formato no válido."
                    : "El campo «" + etiqueta(detalle) + "» no es válido: debe ser " + formatoEsperado(detalle) + ".";
            case AGENDA_YA_EXISTE -> "Ya existe una agenda para ese recurso y ese día.";
            case AGENDA_NO_ENCONTRADA -> "No existe ninguna agenda para ese recurso y ese día.";
            case AGENDA_CERRADA -> "La agenda está cerrada: no admite cambios ni citas.";
            case FRANJA_SOLAPADA -> "La franja se solapa con otra de la misma agenda.";
            case FRANJA_NO_ENCONTRADA -> "No existe esa franja en la agenda.";
            case FUERA_DE_AGENDA -> "La cita no cabe entera en una franja disponible de la agenda.";
            default -> MensajesError.mensaje(codigo, null);
        };
    }
}

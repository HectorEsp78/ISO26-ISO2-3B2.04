package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;

/**
 * Mensajes de CU11 para el médico.
 */
public final class MensajesEstadisticas {

    public static final String SIN_DATOS = "No tienes solicitudes en el periodo.";
    public static final String SIN_CITAS = "Ninguna de tus solicitudes del periodo tiene cita.";
    public static final String ADHERENCIA =
            "Adherencia: solicitudes realizadas entre las ya terminadas (realizadas y canceladas).";
    public static final String ESPERAS =
            "Días naturales desde la solicitud. «Sin cita» cuenta hasta hoy las que siguen pendientes de citar.";
    public static final String USO = "Citas no canceladas de tus solicitudes en cada recurso.";

    // CU21: estadísticas globales del administrador (DEC-136).
    public static final String SIN_DATOS_GLOBAL = "No hay solicitudes en el periodo.";
    public static final String SIN_CITAS_GLOBAL = "Ninguna solicitud del periodo tiene cita.";
    public static final String ESPERAS_GLOBAL =
            "Días naturales desde la solicitud, de todos los médicos. «Sin cita» cuenta hasta hoy las que siguen "
                    + "pendientes de citar.";
    public static final String USO_GLOBAL = "Citas no canceladas de todas las solicitudes en cada recurso.";
    public static final String USO_MEDICOS =
            "Solicitudes de cada médico por estado. Adherencia: realizadas entre las ya terminadas (realizadas y "
                    + "canceladas).";

    private MensajesEstadisticas() {
    }

    /** Nombre del campo tal y como aparece en la pantalla. */
    public static String etiqueta(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloEstadisticas.CAMPO_MEDICO -> "Médico";
            case ProtocoloEstadisticas.CAMPO_DESDE -> "Desde";
            case ProtocoloEstadisticas.CAMPO_HASTA -> "Hasta";
            case ProtocoloEstadisticas.CAMPO_TIPO_PRUEBA -> "Tipo de prueba";
            default -> "";
        };
    }

    /** Qué se espera en cada campo. */
    public static String formatoEsperado(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloEstadisticas.CAMPO_MEDICO -> "un identificador de 1 a 20 caracteres";
            case ProtocoloEstadisticas.CAMPO_DESDE -> "una fecha dd/mm/aaaa";
            case ProtocoloEstadisticas.CAMPO_HASTA -> "una fecha dd/mm/aaaa que no sea anterior a «Desde»";
            case ProtocoloEstadisticas.CAMPO_TIPO_PRUEBA -> "un tipo de prueba que exista";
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

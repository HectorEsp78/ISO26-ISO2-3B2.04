package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Mensajes de los errores de CU08 (apartado 7 de la especificación). Los códigos que no son propios
 * de la consulta y cancelación de solicitudes se delegan en {@link MensajesSolicitudes} de CU06.
 */
public final class MensajesGestionSolicitudes {

    private MensajesGestionSolicitudes() {
    }

    /** Mensaje de un código de error en la pantalla «Mis solicitudes». */
    public static String mensaje(CodigoError codigo) {
        return switch (codigo) {
            case SOLICITUD_NO_ENCONTRADA -> "La solicitud no existe."; // FA-04
            case SOLICITUD_NO_MODIFICABLE ->
                    "La solicitud no se puede cancelar: ya está realizada o cancelada."; // FA-06
            case CITA_NO_MODIFICABLE -> "No se ha podido cancelar la cita de la solicitud (ya ha empezado o no "
                    + "está programada), así que la solicitud no se ha cancelado."; // FA-07
            default -> MensajesSolicitudes.mensaje(codigo);
        };
    }
}

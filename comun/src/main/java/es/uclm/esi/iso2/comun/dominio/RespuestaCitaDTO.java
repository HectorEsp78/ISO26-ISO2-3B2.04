package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Respuesta a una operación de gestión de citas del paciente (CU01).
 *
 * @param cita        cita actualizada si la operación tuvo éxito ({@code null} si falló)
 * @param mensaje     mensaje descriptivo para el usuario
 * @param codigoError código de error ({@code null} si tuvo éxito)
 */
public record RespuestaCitaDTO(CitaPacienteDTO cita, String mensaje, CodigoError codigoError) {

    public RespuestaCitaDTO {
        mensaje = mensaje == null ? "" : mensaje;
    }

    public static RespuestaCitaDTO ok(CitaPacienteDTO cita, String mensaje) {
        return new RespuestaCitaDTO(cita, mensaje, null);
    }

    public static RespuestaCitaDTO error(CodigoError codigoError, String mensaje) {
        return new RespuestaCitaDTO(null, mensaje, codigoError);
    }

    public boolean esExito() {
        return codigoError == null && cita != null;
    }
}

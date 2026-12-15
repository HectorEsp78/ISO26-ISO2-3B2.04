package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Evento del registro de auditoría (CU19). No contiene datos clínicos ni texto libre del paciente:
 * solo identificadores y códigos (RN-06).
 *
 * @param id                   identificador del evento
 * @param fechaHora            instante en que se atendió la operación
 * @param idUsuario            usuario de la sesión CU23
 * @param rol                  rol de la sesión CU23
 * @param operacion            nombre de la operación del protocolo
 * @param descripcionOperacion descripción legible de la operación
 * @param modulo               módulo o caso de uso
 * @param entidad              tipo de entidad afectada
 * @param idEntidad            identificador de la entidad, si se conoce
 * @param paciente             DNI del paciente, si se conoce
 * @param resultado            EXITO, FALLO o DENEGADO
 * @param motivo               código de error o motivo del fallo
 * @param detalle              campo o dato de apoyo del error
 * @param accesoClinico        si la operación muestra datos clínicos del paciente
 */
public record EventoAuditoria(
        long id,
        LocalDateTime fechaHora,
        String idUsuario,
        Rol rol,
        String operacion,
        String descripcionOperacion,
        String modulo,
        String entidad,
        String idEntidad,
        String paciente,
        ResultadoEvento resultado,
        String motivo,
        String detalle,
        boolean accesoClinico) {
}

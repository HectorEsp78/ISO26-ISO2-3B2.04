package es.uclm.esi.iso2.comun.dominio;

/**
 * Datos de un evento que produce la capa de red. El servicio de auditoría añade la fecha y hora.
 */
public record DatosEventoAuditoria(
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

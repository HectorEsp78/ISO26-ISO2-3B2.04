package es.uclm.esi.iso2.comun.dominio;

/**
 * Respuesta tras asignar atómicamente un hueco disponible a una entrada en lista de espera (CU15, RN-07).
 *
 * @param entrada entrada actualizada en estado {@link EstadoListaEspera#ASIGNADA}
 * @param cita    cita creada en estado {@link EstadoCita#PROGRAMADA}
 */
public record AsignacionHuecoResponseDTO(EntradaListaEspera entrada, Cita cita) {
}

package es.uclm.esi.iso2.comun.dominio;

/**
 * Datos para registrar una solicitud pendiente en la lista de espera (CU15, flujo 6.2).
 *
 * @param idSolicitud   identificador de la solicitud en estado {@code PENDIENTE_DE_CITAR}
 * @param prioridad     prioridad inicial (si es {@code null}, el servidor hereda la de la solicitud)
 * @param observaciones observaciones opcionales (hasta 500 caracteres)
 */
public record AltaListaEsperaRequestDTO(Long idSolicitud, Prioridad prioridad, String observaciones) {

    public AltaListaEsperaRequestDTO {
        observaciones = observaciones == null ? "" : observaciones;
    }
}

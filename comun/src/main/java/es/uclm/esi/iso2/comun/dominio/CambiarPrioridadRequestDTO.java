package es.uclm.esi.iso2.comun.dominio;

/**
 * Datos para modificar la prioridad de una entrada en espera (CU15, flujo 6.3).
 *
 * @param idEntrada      identificador de la entrada en estado {@code EN_ESPERA}
 * @param nuevaPrioridad nueva prioridad clínica, distinta de la actual
 * @param motivo         motivo obligatorio del cambio (1 a 255 caracteres)
 */
public record CambiarPrioridadRequestDTO(long idEntrada, Prioridad nuevaPrioridad, String motivo) {

    public CambiarPrioridadRequestDTO {
        motivo = motivo == null ? "" : motivo;
    }
}

package es.uclm.esi.iso2.comun.dominio;

/**
 * Datos para retirar de forma lógica una entrada de la lista de espera (CU15, flujo 6.5).
 *
 * @param idEntrada identificador de la entrada en estado {@code EN_ESPERA}
 * @param motivo    motivo obligatorio de la retirada (1 a 255 caracteres)
 */
public record RetirarEntradaRequestDTO(long idEntrada, String motivo) {

    public RetirarEntradaRequestDTO {
        motivo = motivo == null ? "" : motivo;
    }
}

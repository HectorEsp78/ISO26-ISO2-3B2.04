package es.uclm.esi.iso2.comun.dominio;

/**
 * Estado de un informe (DEC-068). Se crea {@code BORRADOR} y, al finalizarlo, pasa a
 * {@code FINALIZADO}, que ya no se puede modificar (RN-05).
 */
public enum EstadoInforme {
    BORRADOR,
    FINALIZADO
}

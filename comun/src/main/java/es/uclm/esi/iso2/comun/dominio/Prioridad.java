package es.uclm.esi.iso2.comun.dominio;

/**
 * Prioridad de una solicitud de prueba diagnóstica (CU06, apartado 8, y DEC-081).
 *
 * <p>Es obligatoria y no tiene valor por defecto (RN-05, CA-05).</p>
 */
public enum Prioridad {
    URGENTE,
    PREFERENTE,
    ORDINARIO
}

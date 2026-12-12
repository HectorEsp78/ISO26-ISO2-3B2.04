package es.uclm.esi.iso2.comun.dominio;

/**
 * Línea del informe de tiempos de espera de CU16: los totales de un tipo de prueba y una prioridad
 * (DEC-125). Las entradas ya asignadas y las que siguen en espera no se mezclan (RN-08).
 *
 * @param idTipoPrueba identificador del tipo de prueba
 * @param tipoPrueba   nombre del tipo de prueba
 * @param prioridad    prioridad de las entradas
 * @param asignadas    espera de las entradas {@code ASIGNADA}, hasta que se les asignó un hueco
 * @param enEspera     espera de las entradas {@code EN_ESPERA}, hasta el día actual
 */
public record LineaEsperas(int idTipoPrueba, String tipoPrueba, Prioridad prioridad,
                           DatosEspera asignadas, DatosEspera enEspera) {
}

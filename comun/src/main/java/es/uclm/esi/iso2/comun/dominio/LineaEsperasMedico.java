package es.uclm.esi.iso2.comun.dominio;

/**
 * Línea de los tiempos de espera de CU11: las solicitudes de un médico de un tipo de prueba y una
 * prioridad (DEC-129). Los tres grupos no se mezclan (RN-03).
 *
 * @param idTipoPrueba     identificador del tipo de prueba
 * @param tipoPrueba       nombre del tipo de prueba
 * @param prioridad        prioridad de las solicitudes
 * @param hastaCita        días desde la solicitud hasta el día de la cita, de las que tienen una
 *                         cita no cancelada
 * @param hastaRealizacion días desde la solicitud hasta que se hizo la prueba, de las realizadas
 * @param sinCitar         días que llevan esperando hasta hoy las que siguen sin cita
 */
public record LineaEsperasMedico(int idTipoPrueba, String tipoPrueba, Prioridad prioridad, DatosEspera hastaCita,
                                 DatosEspera hastaRealizacion, DatosEspera sinCitar) {
}

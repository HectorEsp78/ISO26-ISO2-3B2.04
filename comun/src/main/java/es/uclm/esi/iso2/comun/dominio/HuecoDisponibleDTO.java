package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Hueco libre calculado para asignar una cita desde la lista de espera (CU15, RN-06).
 *
 * @param idRecurso       identificador del recurso (sala o equipo)
 * @param inicio          fecha y hora de inicio del hueco
 * @param fin             fecha y hora de fin del hueco
 * @param duracionMinutos duración en minutos del hueco
 */
public record HuecoDisponibleDTO(int idRecurso, LocalDateTime inicio, LocalDateTime fin, int duracionMinutos) {
}

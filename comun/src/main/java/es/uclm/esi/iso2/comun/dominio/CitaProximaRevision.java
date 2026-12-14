package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Próxima cita de una revisión de seguimiento (CU05, DEC-143 a DEC-146).
 *
 * @param idCita    identificador de la cita
 * @param inicio    fecha y hora de la cita
 * @param idRecurso recurso asignado
 * @param recurso   nombre del recurso
 */
public record CitaProximaRevision(long idCita, LocalDateTime inicio, int idRecurso, String recurso) {

    public CitaProximaRevision {
        recurso = recurso == null ? "" : recurso;
    }
}

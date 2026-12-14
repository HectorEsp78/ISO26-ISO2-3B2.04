package es.uclm.esi.iso2.comun.dominio;

/**
 * Revisión (ciclo) generada por un seguimiento, con la solicitud y la cita asociadas
 * (CU05, DEC-143 a DEC-146).
 *
 * @param ciclo          ciclo de seguimiento de CU07
 * @param estadoSolicitud estado de la solicitud del ciclo
 * @param cita            cita del ciclo, o {@code null} si no tiene
 * @param recurso         nombre del recurso de la cita, o cadena vacía
 */
public record RevisionSeguimiento(
        CicloSeguimiento ciclo,
        EstadoSolicitud estadoSolicitud,
        Cita cita,
        String recurso) {

    public RevisionSeguimiento {
        recurso = recurso == null ? "" : recurso;
    }

    /** Indica si la revisión tiene una cita en estado {@code PROGRAMADA}. */
    public boolean tieneCitaProgramada() {
        return cita != null && cita.estado() == EstadoCita.PROGRAMADA;
    }
}

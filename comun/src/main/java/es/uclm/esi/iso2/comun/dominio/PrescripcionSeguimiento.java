package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Prescripción de prueba de seguimiento periódico (CU07, especialización de CU06).
 */
public record PrescripcionSeguimiento(
        long id,
        String dniPaciente,
        String idMedico,
        int idTipoPrueba,
        String indicacionClinica,
        String justificacion,
        Prioridad prioridad,
        int intervaloPeriodicidad,
        UnidadPeriodicidad unidadPeriodicidad,
        LocalDate fechaPrimeraRevision,
        LocalDate fechaProximaRevision,
        LocalDate fechaFin,
        Integer maxRevisiones,
        int revisionesGeneradas,
        LocalDateTime fechaPrescripcion,
        EstadoSeguimiento estado,
        String motivoFinalizacion,
        LocalDateTime fechaFinalizacion) {

    public boolean estaActivo() {
        return estado == EstadoSeguimiento.ACTIVO;
    }
}

package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDate;

/**
 * Datos de entrada para prescribir una prueba de seguimiento (CU07, flujo 6.1).
 */
public record PrescribirSeguimientoRequestDTO(
        String idMedico,
        String dniPaciente,
        int idTipoPrueba,
        String indicacionClinica,
        String justificacion,
        Prioridad prioridad,
        int intervaloPeriodicidad,
        UnidadPeriodicidad unidadPeriodicidad,
        LocalDate fechaPrimeraRevision,
        LocalDate fechaFin,
        Integer maxRevisiones) {
}

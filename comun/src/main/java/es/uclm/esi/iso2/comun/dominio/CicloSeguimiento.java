package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Registro de cada ciclo generado automáticamente por un seguimiento (CU07, RN-08).
 */
public record CicloSeguimiento(
        long idSeguimiento,
        int numeroCiclo,
        LocalDate fechaPrevista,
        long idSolicitud,
        LocalDateTime fechaGeneracion) {
}

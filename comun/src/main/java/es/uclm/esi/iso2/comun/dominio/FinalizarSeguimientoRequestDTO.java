package es.uclm.esi.iso2.comun.dominio;

/**
 * Petición para finalizar anticipadamente un seguimiento activo (CU07, flujo 6.4).
 */
public record FinalizarSeguimientoRequestDTO(
        String idMedico,
        long idSeguimiento,
        String motivo) {
}

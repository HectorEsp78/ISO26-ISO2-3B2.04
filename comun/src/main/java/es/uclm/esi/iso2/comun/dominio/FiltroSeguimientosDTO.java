package es.uclm.esi.iso2.comun.dominio;

/**
 * Criterios opcionales para filtrar prescripciones de seguimiento (CU07, flujo 6.2).
 */
public record FiltroSeguimientosDTO(
        String dniPaciente,
        Integer idTipoPrueba,
        EstadoSeguimiento estado) {

    public static final FiltroSeguimientosDTO SIN_FILTROS = new FiltroSeguimientosDTO(null, null, null);
}

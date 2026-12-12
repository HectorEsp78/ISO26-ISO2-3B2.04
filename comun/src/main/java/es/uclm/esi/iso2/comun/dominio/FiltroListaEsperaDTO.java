package es.uclm.esi.iso2.comun.dominio;

/**
 * Criterios opcionales de filtrado para consultar la lista de espera (CU15, flujo 6.1).
 *
 * @param idTipoPrueba tipo de prueba, o {@code null} para todos
 * @param prioridad    prioridad clínica, o {@code null} para todas
 * @param estado       estado de la entrada, o {@code null} para todos
 * @param dniPaciente  DNI/NIE del paciente, o {@code null}/vacío para todos
 */
public record FiltroListaEsperaDTO(Integer idTipoPrueba, Prioridad prioridad, EstadoListaEspera estado,
        String dniPaciente) {

    /** Filtro vacío que devuelve todas las entradas. */
    public static final FiltroListaEsperaDTO SIN_FILTROS = new FiltroListaEsperaDTO(null, null, null, null);
}

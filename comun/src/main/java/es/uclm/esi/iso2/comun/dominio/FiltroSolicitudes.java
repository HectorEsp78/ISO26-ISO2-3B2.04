package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDate;

/**
 * Filtros de la búsqueda de solicitudes (CU06, DEC-081). Un campo {@code null} significa «sin
 * filtrar por él». Las fechas se comparan con la fecha de solicitud e incluyen el día completo.
 *
 * <p>Lo usarán CU08 y CU10.</p>
 */
public record FiltroSolicitudes(String dniPaciente, EstadoSolicitud estado, LocalDate desde,
        LocalDate hasta) {

    /** Filtro que no excluye ninguna solicitud. */
    public static final FiltroSolicitudes SIN_FILTROS = new FiltroSolicitudes(null, null, null, null);
}

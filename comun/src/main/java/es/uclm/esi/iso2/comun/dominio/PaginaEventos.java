package es.uclm.esi.iso2.comun.dominio;

import java.util.List;

/**
 * Página de eventos de auditoría (CU19, apartado 4.3). La página es 1-based.
 *
 * @param eventos eventos de la página, de la fecha más reciente a la más antigua
 * @param total   número total de eventos que cumplen los filtros
 * @param pagina  número de página, empezando en 1
 * @param tamano  tamaño de página
 */
public record PaginaEventos(List<EventoAuditoria> eventos, long total, int pagina, int tamano) {

    public PaginaEventos {
        eventos = List.copyOf(eventos);
    }

    public static PaginaEventos vacia(int pagina, int tamano) {
        return new PaginaEventos(List.of(), 0, pagina, tamano);
    }

    public int totalPaginas() {
        if (total == 0 || tamano <= 0) {
            return 0;
        }
        return (int) ((total + tamano - 1) / tamano);
    }
}

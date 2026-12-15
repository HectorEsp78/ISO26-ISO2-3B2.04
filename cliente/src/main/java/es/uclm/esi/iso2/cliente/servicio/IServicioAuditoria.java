package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;

public interface IServicioAuditoria {

    PaginaEventos consultar(FiltroAuditoria filtros, int pagina, int tamano);

    EventoAuditoria obtener(long idEvento);
}

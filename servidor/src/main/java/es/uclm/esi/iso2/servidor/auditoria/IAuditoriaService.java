package es.uclm.esi.iso2.servidor.auditoria;

import es.uclm.esi.iso2.comun.dominio.DatosEventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.Sesion;

/** Operaciones de CU19 que usan la red y otros servicios. */
public interface IAuditoriaService {

    /** Registra un evento y devuelve su identificador. */
    long registrar(DatosEventoAuditoria datos);

    /** Consulta paginada; exige rol administrador. */
    PaginaEventos consultar(Sesion sesion, FiltroAuditoria filtro, int pagina, int tamano);

    /** Detalle de un evento; exige rol administrador. */
    EventoAuditoria obtener(Sesion sesion, long idEvento);
}

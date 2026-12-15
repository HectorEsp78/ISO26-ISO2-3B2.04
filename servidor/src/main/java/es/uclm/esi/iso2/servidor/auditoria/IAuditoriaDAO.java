package es.uclm.esi.iso2.servidor.auditoria;

import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;

import java.util.List;
import java.util.Optional;

/**
 * Acceso al registro de auditoría (CU19). Es append-only: solo ofrece inserción y consulta.
 */
public interface IAuditoriaDAO {

    /** Inserta el evento y devuelve el identificador generado. */
    long insertar(EventoAuditoria evento);

    /** Eventos que cumplen los filtros, de la fecha más reciente a la más antigua. */
    List<EventoAuditoria> buscar(FiltroAuditoria filtro, int limite, int desplazamiento);

    /** Número de eventos que cumplen los filtros. */
    long contar(FiltroAuditoria filtro);

    /** Evento con ese identificador, si existe. */
    Optional<EventoAuditoria> buscarPorId(long id);

    /**
     * Indica si se puede filtrar por ese usuario (FA-03): está dado de alta o tiene eventos, porque un inicio
     * de sesión fallido guarda el identificador escrito aunque no sea de nadie.
     */
    boolean existeUsuario(String idUsuario);
}

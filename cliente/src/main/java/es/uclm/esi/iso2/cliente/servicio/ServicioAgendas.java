package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.Recurso;

import java.time.LocalDate;
import java.util.List;

/**
 * Operaciones de CU14 que el cliente pide al servidor (DEC-120). Es el equivalente en el cliente de
 * {@code IAgendaService}, con las operaciones que tienen mensaje en el protocolo.
 *
 * <p>Todas lanzan {@link ExcepcionServicioAgendas} si el servidor rechaza la operación o no se
 * puede contactar con él.</p>
 */
public interface ServicioAgendas {

    /** Salas y equipos del catálogo de CU13 (DEC-047), para elegir el recurso de la agenda. */
    List<Recurso> listarRecursos();

    /** La agenda de ese recurso y día. */
    Agenda buscar(Integer idRecurso, LocalDate fecha);

    /** Agendas que cumplen los filtros, ordenadas por fecha. Cualquier filtro puede ser {@code null}. */
    List<Agenda> buscarRango(Integer idRecurso, LocalDate desde, LocalDate hasta);

    /** Crea una agenda {@code ABIERTA}. */
    Agenda crear(DatosAgenda datos);

    /** Pasa la agenda a {@code CERRADA}. */
    Agenda cerrar(long id);

    /** Borra la agenda y sus franjas. */
    void eliminar(long id);

    /** Añade una franja a una agenda {@code ABIERTA}. */
    Agenda anadirFranja(long idAgenda, DatosFranja datos);

    /** Modifica una franja; un campo {@code null} deja el valor que tenía. */
    Agenda modificarFranja(long idAgenda, long idFranja, DatosFranja datos);

    /** Bloquea una franja con su motivo. */
    Agenda bloquearFranja(long idAgenda, long idFranja, String motivo);

    /** Desbloquea una franja y vacía su motivo. */
    Agenda desbloquearFranja(long idAgenda, long idFranja);

    /**
     * Agendas del rango con solo sus franjas {@code DISPONIBLE}, sin las {@code CERRADA}. Si no hay
     * ninguna, devuelve una lista vacía.
     */
    List<Agenda> consultarDisponibilidad(Integer idRecurso, LocalDate desde, LocalDate hasta);
}

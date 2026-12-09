package es.uclm.esi.iso2.servidor.agendas;

import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.ResultadoAgenda;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Operaciones sobre las agendas de CU14 (DEC-119). El resto del servidor (en particular
 * {@code CitaService}) solo depende de esta interfaz.
 *
 * <p>Si una operación se rechaza, lanza {@link AgendaException} y no cambia nada.</p>
 */
public interface IAgendaService {

    /** Crea una agenda {@code ABIERTA} para un recurso y un día (DEC-119). */
    Agenda crearAgenda(DatosAgenda datos);

    /** La agenda de ese recurso y día, o {@code AGENDA_NO_ENCONTRADA}. */
    Agenda buscarAgenda(Integer idRecurso, LocalDate fecha);

    /** Agendas que cumplen los filtros, ordenadas por fecha. Cualquier filtro puede ser {@code null}. */
    List<Agenda> buscarAgendas(Integer idRecurso, LocalDate desde, LocalDate hasta);

    /** Pasa la agenda a {@code CERRADA}. */
    Agenda cerrarAgenda(long id);

    /** Borra la agenda y sus franjas en cascada. */
    void eliminarAgenda(long id);

    /** Añade una franja a una agenda {@code ABIERTA}. */
    Agenda anadirFranja(long idAgenda, DatosFranja datos);

    /** Modifica una franja; un campo {@code null} deja el valor que tenía. */
    Agenda modificarFranja(long idAgenda, long idFranja, DatosFranja datos);

    /** Bloquea una franja con su motivo. */
    Agenda bloquearFranja(long idAgenda, long idFranja, String motivo);

    /** Desbloquea una franja y vacía su motivo. */
    Agenda desbloquearFranja(long idAgenda, long idFranja);

    /**
     * Agendas del rango con solo sus franjas {@code DISPONIBLE}, sin las {@code CERRADA}. Si no
     * hay ninguna, devuelve una lista vacía.
     */
    List<Agenda> consultarDisponibilidad(Integer idRecurso, LocalDate desde, LocalDate hasta);

    /**
     * Indica si una cita cabe en la agenda del recurso y el día de {@code inicio} (DEC-122): sin
     * agenda, {@code SIN_AGENDA}; agenda cerrada o cita que no cabe entera en una única franja
     * {@code DISPONIBLE}, {@code NO_DISPONIBLE}; si cabe, {@code DISPONIBLE}.
     */
    ResultadoAgenda comprobar(int idRecurso, LocalDateTime inicio, LocalDateTime fin);
}

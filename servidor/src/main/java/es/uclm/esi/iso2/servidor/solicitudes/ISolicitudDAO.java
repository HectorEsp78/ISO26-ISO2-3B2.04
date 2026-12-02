package es.uclm.esi.iso2.servidor.solicitudes;

import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Solicitud;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a la tabla {@code solicitud} (DEC-085). Las actualizaciones de estado son condicionadas
 * al estado actual para que dos peticiones a la vez no dejen datos incoherentes.
 */
public interface ISolicitudDAO {

    /** Inserta la solicitud y devuelve una copia con el identificador asignado. */
    Solicitud insertar(Solicitud solicitud);

    Optional<Solicitud> buscarPorId(long id);

    Optional<Solicitud> buscarPorCita(long idCita);

    /**
     * Solicitudes del médico que cumplen los filtros, ordenadas por fecha de solicitud y
     * identificador. Un filtro {@code null} no se aplica.
     */
    List<Solicitud> buscar(String idMedico, FiltroSolicitudes filtro);

    /** Solicitudes {@code CITADA} del médico con cita asignada; {@code dni null} significa «todas». */
    List<Solicitud> conCita(String idMedico, String dni);

    /** @return {@code true} si la solicitud estaba {@code PENDIENTE_DE_CITAR} y se ha citado */
    boolean asignarCita(long idSolicitud, long idCita);

    /** @return {@code true} si la solicitud estaba {@code CITADA} */
    boolean marcarRealizada(long idSolicitud);

    /** @return {@code true} si la solicitud estaba {@code PENDIENTE_DE_CITAR} o {@code CITADA} */
    boolean marcarCancelada(long idSolicitud);

    /** @return {@code true} si la solicitud estaba {@code CITADA} con esa cita */
    boolean desasignarCita(long idCita);
}

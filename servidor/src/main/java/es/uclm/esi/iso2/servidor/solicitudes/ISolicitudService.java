package es.uclm.esi.iso2.servidor.solicitudes;

import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Solicitud;

import java.util.List;

/**
 * Operaciones sobre solicitudes (DEC-083). El resto del servidor (CU08, CU10, CU13 y CU15) solo
 * depende de esta interfaz.
 *
 * <p>Si una operación se rechaza, lanza {@link SolicitudException} con el código de la DEC-084 y
 * no cambia nada.</p>
 */
public interface ISolicitudService {

    /** CU06: crea una solicitud {@code PENDIENTE_DE_CITAR}. Comprueba RN-01 a RN-06. */
    Solicitud crearSolicitud(String idMedico, DatosSolicitud datos);

    /** CU08, CU10, CU13 y CU15: la solicitud con ese identificador. */
    Solicitud obtenerSolicitud(long id);

    /**
     * CU08 y CU10: solicitudes del médico que cumplen los filtros, ordenadas por fecha de
     * solicitud de más antigua a más reciente.
     */
    List<Solicitud> buscarSolicitudes(String idMedico, FiltroSolicitudes filtro);

    /** CU10: solicitudes del médico con cita asignada; {@code dni} vacío significa «todas». */
    List<Solicitud> solicitudesConCita(String idMedico, String dni);

    /** CU13 y CU15: pasa una solicitud pendiente a {@code CITADA} y guarda su cita. */
    Solicitud asignarCita(long idSolicitud, long idCita);

    /** CU10: pasa una solicitud {@code CITADA} a {@code REALIZADA}. */
    Solicitud marcarRealizada(long idSolicitud);

    /** CU10 y CU08: pasa una solicitud pendiente o citada a {@code CANCELADA}. */
    Solicitud marcarCancelada(long idSolicitud);

    /**
     * CU13 y CU15 (DEC-089): si existe una solicitud {@code CITADA} con esa cita, la devuelve a
     * {@code PENDIENTE_DE_CITAR} y deja su cita vacía. Si no existe, no hace nada.
     */
    void desasignarCita(long idCita);
}

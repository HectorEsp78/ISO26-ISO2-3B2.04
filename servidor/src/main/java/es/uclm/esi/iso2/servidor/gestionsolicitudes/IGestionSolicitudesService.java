package es.uclm.esi.iso2.servidor.gestionsolicitudes;

import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;

/**
 * Operaciones del médico sobre sus solicitudes en CU08 (DEC-109 y DEC-124). La búsqueda de
 * solicitudes la ofrece {@code ISolicitudService} de CU06 (DEC-083).
 *
 * <p>Si una operación se rechaza, lanza {@link SolicitudException} y no cambia nada. Una solicitud
 * que no existe o que es de otro médico se rechaza igual, con {@code SOLICITUD_NO_ENCONTRADA}
 * (RN-01).</p>
 */
public interface IGestionSolicitudesService {

    /**
     * Flujo 6.2: la solicitud del médico con el nombre de su tipo de prueba y, si tiene cita, la
     * cita y el nombre de su recurso.
     */
    DetalleSolicitud obtenerDetalle(String idMedico, long idSolicitud);

    /**
     * Flujo 6.3: cancela una solicitud {@code PENDIENTE_DE_CITAR} o {@code CITADA} del médico. Si
     * está {@code CITADA}, antes cancela su cita con el motivo «Solicitud cancelada por el médico»
     * (RN-03 y RN-04). Si la cita no se puede cancelar, la solicitud no cambia (FA-07).
     *
     * @return la solicitud ya {@code CANCELADA}
     */
    Solicitud cancelarSolicitud(String idMedico, long idSolicitud);
}

package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.util.List;

/**
 * Operaciones de CU08 que el cliente pide al servidor (DEC-109 y DEC-124). Todas lanzan
 * {@link ExcepcionServicioSolicitudes} si el servidor las rechaza o no se puede contactar con él.
 */
public interface ServicioGestionSolicitudes {

    /** Tipos de prueba activos, para mostrar su nombre en la lista (DEC-047). */
    List<TipoPrueba> listarTiposPrueba();

    /** Flujo 6.1: solicitudes del médico que cumplen los filtros, de la más antigua a la más reciente. */
    List<Solicitud> buscar(String idMedico, FiltroSolicitudes filtro);

    /** Flujo 6.2: detalle de una solicitud del médico, con su cita si la tiene. */
    DetalleSolicitud obtenerDetalle(String idMedico, long idSolicitud);

    /** Flujo 6.3: cancela una solicitud del médico y, si está citada, su cita. Devuelve la solicitud cancelada. */
    Solicitud cancelar(String idMedico, long idSolicitud);
}

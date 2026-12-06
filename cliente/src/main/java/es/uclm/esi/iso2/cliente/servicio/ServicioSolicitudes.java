package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.util.List;

/**
 * Operaciones de CU06 que el cliente pide al servidor (DEC-081 y DEC-084). Todas lanzan
 * {@link ExcepcionServicioSolicitudes} si el servidor las rechaza o no se puede contactar con él.
 */
public interface ServicioSolicitudes {

    /** Tipos de prueba activos del catálogo (RN-03, CA-07). */
    List<TipoPrueba> listarTiposPruebaActivos();

    /** Crea una solicitud {@code PENDIENTE_DE_CITAR} para el médico indicado (flujo 6.1). */
    Solicitud crear(String idMedico, DatosSolicitud datos);

    /** Solicitud con ese identificador. */
    Solicitud obtener(String idMedico, long idSolicitud);

    /** Solicitudes del médico que cumplen los filtros; un filtro {@code null} significa «sin filtrar». */
    List<Solicitud> buscar(String idMedico, FiltroSolicitudes filtro);
}

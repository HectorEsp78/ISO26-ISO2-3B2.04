package es.uclm.esi.iso2.servidor.pruebas;

import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.solicitudes.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.ISolicitudService;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Adaptador que conecta CU10 con el servicio real de solicitudes de CU06 (DEC-090).
 */
public class SolicitudesDePruebaAdapter implements SolicitudesDePrueba {

    private final ISolicitudService solicitudes;
    private final ICatalogoPruebas catalogo;

    public SolicitudesDePruebaAdapter(ISolicitudService solicitudes, ICatalogoPruebas catalogo) {
        this.solicitudes = Objects.requireNonNull(solicitudes, "solicitudes");
        this.catalogo = Objects.requireNonNull(catalogo, "catalogo");
    }

    @Override
    public Optional<SolicitudDePrueba> buscar(long idSolicitud) {
        try {
            return Optional.of(traducir(solicitudes.obtenerSolicitud(idSolicitud)));
        } catch (SolicitudException e) {
            if (e.codigo() == CodigoError.SOLICITUD_NO_ENCONTRADA) {
                return Optional.empty();
            }
            throw e;
        }
    }

    @Override
    public List<SolicitudDePrueba> conCitaDelMedico(String idMedico, String dni) {
        String filtroDni = dni == null ? "" : dni;
        return solicitudes.solicitudesConCita(idMedico, filtroDni).stream()
                .map(this::traducir)
                .toList();
    }

    @Override
    public void marcarRealizada(long idSolicitud) {
        solicitudes.marcarRealizada(idSolicitud);
    }

    @Override
    public void marcarCancelada(long idSolicitud) {
        solicitudes.marcarCancelada(idSolicitud);
    }

    private SolicitudDePrueba traducir(Solicitud solicitud) {
        String nombreTipo = catalogo.obtenerTipoPrueba(solicitud.idTipoPrueba()).nombre();
        return new SolicitudDePrueba(
                solicitud.id(),
                solicitud.dniPaciente(),
                solicitud.idMedico(),
                nombreTipo,
                solicitud.prioridad().name(),
                solicitud.idCita());
    }
}

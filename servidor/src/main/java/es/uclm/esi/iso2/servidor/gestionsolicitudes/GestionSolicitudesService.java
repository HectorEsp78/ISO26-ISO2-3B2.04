package es.uclm.esi.iso2.servidor.gestionsolicitudes;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.ValidadorSolicitud;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloGestionSolicitudes;
import es.uclm.esi.iso2.servidor.citas.CitaException;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.solicitudes.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.ISolicitudService;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;

import java.util.Objects;
import java.util.Optional;

/**
 * Implementación de {@link IGestionSolicitudesService} (CU08, DEC-109 y DEC-124).
 *
 * <p>Reutiliza las interfaces de CU06 y CU13 sin modificarlas (DEC-083): recibe en el constructor
 * el servicio de solicitudes, el de citas y el catálogo de tipos de prueba, y {@code Servidor.crear}
 * elige las implementaciones.</p>
 */
public class GestionSolicitudesService implements IGestionSolicitudesService {

    private final ISolicitudService solicitudes;
    private final ICitaService citas;
    private final ICatalogoPruebas catalogo;
    private final ValidadorSolicitud validador = new ValidadorSolicitud();

    public GestionSolicitudesService(ISolicitudService solicitudes, ICitaService citas, ICatalogoPruebas catalogo) {
        this.solicitudes = Objects.requireNonNull(solicitudes);
        this.citas = Objects.requireNonNull(citas);
        this.catalogo = Objects.requireNonNull(catalogo);
    }

    @Override
    public DetalleSolicitud obtenerDetalle(String idMedico, long idSolicitud) {
        Solicitud solicitud = solicitudPropia(idMedico, idSolicitud);
        String nombreTipo = catalogo.obtenerTipoPrueba(solicitud.idTipoPrueba()).nombre();
        if (solicitud.idCita() == null) {
            return DetalleSolicitud.sinCita(solicitud, nombreTipo);
        }
        Cita cita;
        try {
            cita = citas.obtenerCita(solicitud.idCita());
        } catch (CitaException e) {
            throw new SolicitudException(e.codigo(), e.detalle());
        }
        return new DetalleSolicitud(solicitud, nombreTipo, cita, nombreRecurso(cita.idRecurso()));
    }

    @Override
    public Solicitud cancelarSolicitud(String idMedico, long idSolicitud) {
        Solicitud solicitud = solicitudPropia(idMedico, idSolicitud);
        EstadoSolicitud estado = solicitud.estado();
        if (estado != EstadoSolicitud.PENDIENTE_DE_CITAR && estado != EstadoSolicitud.CITADA) {
            throw new SolicitudException(CodigoError.SOLICITUD_NO_MODIFICABLE); // RN-03, FA-06
        }
        if (estado == EstadoSolicitud.CITADA && solicitud.idCita() != null) {
            try {
                // RN-04: CU13 cancela la cita y devuelve la solicitud a PENDIENTE_DE_CITAR (DEC-089).
                citas.cancelarCita(solicitud.idCita(), ProtocoloGestionSolicitudes.MOTIVO_CANCELACION);
            } catch (CitaException e) {
                throw new SolicitudException(e.codigo(), e.detalle()); // FA-07: la solicitud no cambia
            }
        }
        return solicitudes.marcarCancelada(idSolicitud);
    }

    /**
     * La solicitud, si existe y es del médico. Si es de otro médico se trata como inexistente
     * (RN-01, DEC-109).
     */
    private Solicitud solicitudPropia(String idMedico, long idSolicitud) {
        Optional<ErrorCampo> error = validador.validarMedico(idMedico);
        if (error.isPresent()) {
            throw new SolicitudException(error.get().codigo(), error.get().campo());
        }
        Solicitud solicitud = solicitudes.obtenerSolicitud(idSolicitud);
        if (!solicitud.idMedico().equals(validador.normalizar(idMedico))) {
            throw new SolicitudException(CodigoError.SOLICITUD_NO_ENCONTRADA);
        }
        return solicitud;
    }

    /** Nombre del recurso de la cita, o cadena vacía si ya no está en el catálogo. */
    private String nombreRecurso(int idRecurso) {
        return citas.listarRecursos().stream()
                .filter(r -> r.id() == idRecurso)
                .map(Recurso::nombre)
                .findFirst()
                .orElse("");
    }
}

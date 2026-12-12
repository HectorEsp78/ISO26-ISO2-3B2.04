package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioSolicitudes;
import es.uclm.esi.iso2.cliente.servicio.ServicioGestionSolicitudes;
import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloGestionSolicitudes;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU08 (DEC-109 y DEC-124).
 *
 * <p>Valida los filtros antes de enviarlos, llama al {@link ServicioGestionSolicitudes} y traduce el
 * resultado a mensajes. La pantalla solo muestra lo que devuelve esta clase; las reglas de negocio
 * las vuelve a comprobar el servidor.</p>
 */
public class GestorGestionSolicitudesCliente {

    private final ServicioGestionSolicitudes servicio;
    private final String idMedico;
    private final ValidadorPaciente validadorPaciente = new ValidadorPaciente();

    public GestorGestionSolicitudesCliente(ServicioGestionSolicitudes servicio, String idMedico) {
        this.servicio = servicio;
        this.idMedico = idMedico;
    }

    public String idMedico() {
        return idMedico;
    }

    /** Tipos de prueba del catálogo, para mostrar su nombre en la lista. */
    public ResultadoSolicitudes<List<TipoPrueba>> cargarTiposPrueba() {
        return llamar(servicio::listarTiposPrueba, tipos -> "");
    }

    /**
     * Flujo 6.1: busca las solicitudes del médico. Todos los filtros son opcionales y vacíos
     * significan «sin filtrar» (CA-02); las fechas se escriben {@code dd/mm/aaaa}. Si «Hasta» es
     * anterior a «Desde», no se busca (FA-03, CA-03).
     */
    public ResultadoSolicitudes<List<Solicitud>> buscar(String dni, EstadoSolicitud estado, String desdeTexto,
            String hastaTexto) {
        String dniLimpio = dni == null ? "" : dni.strip();
        if (!dniLimpio.isEmpty() && validadorPaciente.validarDni(dniLimpio).isPresent()) {
            return errorDeCampo(new ErrorCampo(ProtocoloSolicitudes.CAMPO_DNI, CodigoError.CAMPO_NO_VALIDO));
        }
        Optional<LocalDate> desde = FormatosSolicitudes.fecha(desdeTexto);
        if (desde.isEmpty() && desdeTexto != null && !desdeTexto.isBlank()) {
            return errorDeCampo(new ErrorCampo(ProtocoloSolicitudes.CAMPO_DESDE, CodigoError.CAMPO_NO_VALIDO));
        }
        Optional<LocalDate> hasta = FormatosSolicitudes.fecha(hastaTexto);
        if (hasta.isEmpty() && hastaTexto != null && !hastaTexto.isBlank()) {
            return errorDeCampo(new ErrorCampo(ProtocoloSolicitudes.CAMPO_HASTA, CodigoError.CAMPO_NO_VALIDO));
        }
        if (desde.isPresent() && hasta.isPresent() && hasta.get().isBefore(desde.get())) {
            return errorDeCampo(new ErrorCampo(ProtocoloSolicitudes.CAMPO_HASTA, CodigoError.CAMPO_NO_VALIDO));
        }
        FiltroSolicitudes filtro = new FiltroSolicitudes(Paciente.normalizarDni(dniLimpio), estado,
                desde.orElse(null), hasta.orElse(null));
        return llamar(() -> servicio.buscar(idMedico, filtro),
                lista -> lista.isEmpty() ? "No hay solicitudes que mostrar." : ""); // FA-01 y FA-02
    }

    /** Flujo 6.2: detalle de la solicitud con su cita, si la tiene (CA-04). */
    public ResultadoSolicitudes<DetalleSolicitud> obtenerDetalle(long idSolicitud) {
        return llamar(() -> servicio.obtenerDetalle(idMedico, idSolicitud), d -> "");
    }

    /** Flujo 6.3, pasos 5 a 7: cancela la solicitud y, si está citada, su cita (CA-05 y CA-06). */
    public ResultadoSolicitudes<Solicitud> cancelar(long idSolicitud) {
        return llamar(() -> servicio.cancelar(idMedico, idSolicitud),
                s -> "Solicitud " + s.id() + " cancelada.");
    }

    /** Solo se ofrece cancelar una solicitud {@code PENDIENTE_DE_CITAR} o {@code CITADA} (RN-03). */
    public boolean esCancelable(Solicitud solicitud) {
        return solicitud != null && (solicitud.estado() == EstadoSolicitud.PENDIENTE_DE_CITAR
                || solicitud.estado() == EstadoSolicitud.CITADA);
    }

    /**
     * Flujo 6.3, paso 3: texto del diálogo de confirmación. Si la solicitud tiene cita, avisa de que
     * también se cancelará y con qué motivo.
     */
    public String confirmacionCancelar(DetalleSolicitud detalle) {
        String texto = "¿Seguro que quieres cancelar la solicitud " + detalle.solicitud().id() + "?";
        if (detalle.tieneCita()) {
            texto += "\nTambién se cancelará su cita del " + FormatosSolicitudes.aPantalla(detalle.cita().inicio())
                    + "\ncon el motivo «" + ProtocoloGestionSolicitudes.MOTIVO_CANCELACION + "».";
        }
        return texto;
    }

    /** Texto de la cita para el detalle: fecha, hora y recurso, o «—» si no tiene. */
    public String textoCita(DetalleSolicitud detalle) {
        if (!detalle.tieneCita()) {
            return "—";
        }
        String recurso = detalle.nombreRecurso().isBlank()
                ? "recurso " + detalle.cita().idRecurso()
                : detalle.nombreRecurso();
        return FormatosSolicitudes.aPantalla(detalle.cita().inicio()) + " · " + recurso;
    }

    // ---- Auxiliares ----

    private <T> ResultadoSolicitudes<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T resultado = operacion.get();
            return ResultadoSolicitudes.correcto(resultado, mensajeExito.apply(resultado));
        } catch (ExcepcionServicioSolicitudes e) {
            if (e.codigo() == CodigoError.SIN_CONEXION) {
                return ResultadoSolicitudes.sinConexion(MensajesGestionSolicitudes.mensaje(e.codigo()));
            }
            boolean deCampo = e.detalle() != null
                    && (e.codigo() == CodigoError.CAMPO_OBLIGATORIO || e.codigo() == CodigoError.CAMPO_NO_VALIDO);
            return deCampo
                    ? errorDeCampo(new ErrorCampo(e.detalle(), e.codigo()))
                    : ResultadoSolicitudes.error(MensajesGestionSolicitudes.mensaje(e.codigo()), null);
        }
    }

    private static <T> ResultadoSolicitudes<T> errorDeCampo(ErrorCampo error) {
        return ResultadoSolicitudes.error(MensajesSolicitudes.mensajeDeCampo(error.codigo(), error.campo()),
                error.campo());
    }
}

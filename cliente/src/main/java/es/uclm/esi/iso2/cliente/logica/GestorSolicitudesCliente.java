package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioSolicitudes;
import es.uclm.esi.iso2.cliente.servicio.ServicioSolicitudes;
import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorPaciente;
import es.uclm.esi.iso2.comun.dominio.ValidadorSolicitud;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU06 (DEC-081).
 *
 * <p>Convierte lo que escribe el médico en valores, los valida antes de enviarlos (con las mismas
 * reglas que el servidor), llama al {@link ServicioSolicitudes} y traduce el resultado a mensajes.
 * Las pantallas JavaFX solo muestran lo que devuelve esta clase.</p>
 */
public class GestorSolicitudesCliente {

    private final ServicioSolicitudes servicio;
    private final String idMedico;
    private final ValidadorSolicitud validador = new ValidadorSolicitud();
    private final ValidadorPaciente validadorPaciente = new ValidadorPaciente();

    public GestorSolicitudesCliente(ServicioSolicitudes servicio, String idMedico) {
        this.servicio = servicio;
        this.idMedico = idMedico;
    }

    public String idMedico() {
        return idMedico;
    }

    /** Carga los tipos de prueba activos que el médico puede elegir (RN-03, CA-07). */
    public ResultadoSolicitudes<List<TipoPrueba>> cargarTiposPrueba() {
        return llamar(servicio::listarTiposPruebaActivos,
                tipos -> tipos.isEmpty() ? "No hay tipos de prueba activos en el catálogo." : "");
    }

    /**
     * Flujo 6.1: registra una solicitud de prueba diagnóstica.
     *
     * @param tipo el tipo elegido, o {@code null} si no se ha elegido ninguno
     */
    public ResultadoSolicitudes<Solicitud> crear(String dni, TipoPrueba tipo, String indicacion,
            String justificacion, Prioridad prioridad) {
        DatosSolicitud datos = new DatosSolicitud(dni, tipo == null ? 0 : tipo.id(), indicacion, justificacion,
                prioridad);
        Optional<ErrorCampo> error = validador.validar(idMedico, datos);
        if (error.isPresent()) {
            return errorDeValidacion(error.get());
        }
        DatosSolicitud normalizados = validador.normalizar(datos);
        return llamar(() -> servicio.crear(idMedico, normalizados),
                solicitud -> "Solicitud registrada con el identificador " + solicitud.id() + ".");
    }

    /** Solicitud completa con ese identificador. */
    public ResultadoSolicitudes<Solicitud> obtener(long idSolicitud) {
        return llamar(() -> servicio.obtener(idMedico, idSolicitud), s -> "");
    }

    /**
     * Busca solicitudes del médico. Todos los filtros son opcionales y vacíos significan «sin
     * filtrar»; las fechas se escriben {@code dd/mm/aaaa}.
     */
    public ResultadoSolicitudes<List<Solicitud>> buscar(String dni, EstadoSolicitud estado, String desdeTexto,
            String hastaTexto) {
        String dniLimpio = dni == null ? "" : dni.strip();
        if (!dniLimpio.isEmpty() && validadorPaciente.validarDni(dniLimpio).isPresent()) {
            return ResultadoSolicitudes.error("El DNI/NIE no es válido.", ProtocoloSolicitudes.CAMPO_DNI);
        }
        Optional<LocalDate> desde = FormatosSolicitudes.fecha(desdeTexto);
        if (desde.isEmpty() && desdeTexto != null && !desdeTexto.isBlank()) {
            return errorDeValidacion(new ErrorCampo(ProtocoloSolicitudes.CAMPO_DESDE, CodigoError.CAMPO_NO_VALIDO));
        }
        Optional<LocalDate> hasta = FormatosSolicitudes.fecha(hastaTexto);
        if (hasta.isEmpty() && hastaTexto != null && !hastaTexto.isBlank()) {
            return errorDeValidacion(new ErrorCampo(ProtocoloSolicitudes.CAMPO_HASTA, CodigoError.CAMPO_NO_VALIDO));
        }
        if (desde.isPresent() && hasta.isPresent() && hasta.get().isBefore(desde.get())) {
            return errorDeValidacion(new ErrorCampo(ProtocoloSolicitudes.CAMPO_HASTA, CodigoError.CAMPO_NO_VALIDO));
        }
        FiltroSolicitudes filtro = new FiltroSolicitudes(Paciente.normalizarDni(dniLimpio), estado,
                desde.orElse(null), hasta.orElse(null));
        return llamar(() -> servicio.buscar(idMedico, filtro),
                lista -> lista.isEmpty() ? "No hay solicitudes que cumplan los filtros." : "");
    }

    // ---- Auxiliares ----

    private <T> ResultadoSolicitudes<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T resultado = operacion.get();
            return ResultadoSolicitudes.correcto(resultado, mensajeExito.apply(resultado));
        } catch (ExcepcionServicioSolicitudes e) {
            if (e.codigo() == CodigoError.SIN_CONEXION) {
                return ResultadoSolicitudes.sinConexion(MensajesSolicitudes.mensaje(e.codigo()));
            }
            String campo = campoDe(e);
            String mensaje = campo != null
                    && (e.codigo() == CodigoError.CAMPO_OBLIGATORIO || e.codigo() == CodigoError.CAMPO_NO_VALIDO)
                            ? MensajesSolicitudes.mensajeDeCampo(e.codigo(), campo)
                            : MensajesSolicitudes.mensaje(e.codigo());
            return ResultadoSolicitudes.error(mensaje, campo);
        }
    }

    /** Solo los errores que llevan en el detalle el nombre de un campo. */
    private static String campoDe(ExcepcionServicioSolicitudes e) {
        return switch (e.codigo()) {
            case CAMPO_OBLIGATORIO, CAMPO_NO_VALIDO, PACIENTE_NO_ENCONTRADO, PACIENTE_DE_BAJA,
                    TIPO_PRUEBA_INACTIVO -> e.detalle();
            default -> null;
        };
    }

    private static <T> ResultadoSolicitudes<T> errorDeValidacion(ErrorCampo error) {
        return ResultadoSolicitudes.error(MensajesSolicitudes.mensajeDeCampo(error.codigo(), error.campo()),
                error.campo());
    }
}

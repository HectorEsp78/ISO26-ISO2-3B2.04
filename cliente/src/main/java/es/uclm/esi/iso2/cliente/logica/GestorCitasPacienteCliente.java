package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioCitas;
import es.uclm.esi.iso2.cliente.servicio.IServicioCitasPaciente;
import es.uclm.esi.iso2.comun.dominio.CancelarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.ConfirmarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.RespuestaCitaDTO;
import es.uclm.esi.iso2.comun.dominio.SolicitudCambioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.ValidadorPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitasPaciente;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU01 (Gestionar citas del paciente).
 *
 * <p>Realiza validaciones previas de interfaz (formato y obligatoriedad), delega las operaciones
 * en {@link IServicioCitasPaciente} y traduce los resultados y errores para las pantallas
 * JavaFX.</p>
 */
public class GestorCitasPacienteCliente {

    public static final String CAMPO_NUEVA_FECHA = "nuevaFecha";
    public static final String CAMPO_NUEVA_HORA = "nuevaHora";
    public static final String CAMPO_MOTIVO = ProtocoloCitasPaciente.CAMPO_MOTIVO;
    public static final int MAX_MOTIVO = 250;
    public static final String MENSAJE_SIN_CITAS = "No tiene citas programadas actualmente.";

    private final IServicioCitasPaciente servicio;
    private final Clock reloj;
    private String dniAutenticado;

    public GestorCitasPacienteCliente(IServicioCitasPaciente servicio, String dniAutenticado) {
        this(servicio, dniAutenticado, Clock.systemDefaultZone());
    }

    /** Permite fijar el reloj para validaciones en pruebas. */
    public GestorCitasPacienteCliente(IServicioCitasPaciente servicio, String dniAutenticado, Clock reloj) {
        this.servicio = servicio;
        this.dniAutenticado = Paciente.normalizarDni(dniAutenticado);
        this.reloj = reloj;
    }

    public String dniAutenticado() {
        return dniAutenticado;
    }

    public void establecerDniAutenticado(String dniAutenticado) {
        this.dniAutenticado = Paciente.normalizarDni(dniAutenticado);
    }

    /** FP / FE-01: Consulta el listado de citas del paciente autenticado. */
    public ResultadoCitas<List<CitaPacienteDTO>> consultarMisCitas() {
        String dni = Paciente.normalizarDni(dniAutenticado);
        if (dni.isEmpty()) {
            return ResultadoCitas.error(
                    MensajesCitasPaciente.mensaje(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitasPaciente.CAMPO_DNI),
                    List.of(ProtocoloCitasPaciente.CAMPO_DNI));
        }
        if (!ValidadorPaciente.dniValido(dni)) {
            return ResultadoCitas.error(
                    MensajesCitasPaciente.mensaje(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitasPaciente.CAMPO_DNI),
                    List.of(ProtocoloCitasPaciente.CAMPO_DNI));
        }
        return llamar(() -> servicio.listarMisCitas(dni), citas -> {
            if (citas.isEmpty()) {
                return MENSAJE_SIN_CITAS;
            }
            return citas.size() == 1
                    ? "Mostrando 1 cita programada."
                    : "Mostrando " + citas.size() + " citas programadas.";
        });
    }

    /** FA-01: Confirma asistencia a una cita en estado PENDIENTE. */
    public ResultadoCitas<CitaPacienteDTO> confirmar(CitaPacienteDTO cita) {
        if (!puedeConfirmar(cita)) {
            return ResultadoCitas.error(
                    MensajesCitasPaciente.mensaje(CodigoError.CITA_NO_MODIFICABLE, null), List.of());
        }
        ConfirmarCitaRequestDTO req = new ConfirmarCitaRequestDTO(cita.idCita(), dniAutenticado);
        return ejecutarOperacion(() -> servicio.confirmarCita(req),
                resp -> "Cita " + cita.codigo() + " confirmada correctamente.");
    }

    /** FA-02: Solicita un cambio de fecha u hora sobre una cita activa. */
    public ResultadoCitas<CitaPacienteDTO> solicitarCambio(CitaPacienteDTO cita, String fecha, String hora,
            String motivo) {
        if (!puedeSolicitarCambio(cita)) {
            return ResultadoCitas.error(
                    MensajesCitasPaciente.mensaje(CodigoError.CITA_NO_MODIFICABLE, null), List.of());
        }
        List<String> errores = new ArrayList<>();
        LocalDate nuevaFecha = parsearFechaObligatoria(fecha, errores);
        LocalTime nuevaHora = parsearHoraObligatoria(hora, errores);
        String motivoLimpio = motivo == null ? "" : motivo.strip();
        if (motivoLimpio.length() > MAX_MOTIVO) {
            errores.add(CAMPO_MOTIVO);
        }
        if (!errores.isEmpty()) {
            return errorDeValidacion(errores, fecha, hora);
        }

        LocalDateTime nuevaFechaHora = nuevaFecha.atTime(nuevaHora);
        SolicitudCambioRequestDTO req = new SolicitudCambioRequestDTO(
                cita.idCita(), dniAutenticado, nuevaFechaHora, motivoLimpio);
        return ejecutarOperacion(() -> servicio.solicitarCambio(req),
                resp -> "Solicitud de cambio registrada para la cita " + cita.codigo() + ".");
    }

    /** FA-03: Cancela una cita activa tras confirmación explícita del paciente. */
    public ResultadoCitas<CitaPacienteDTO> cancelar(CitaPacienteDTO cita) {
        if (!puedeCancelar(cita)) {
            return ResultadoCitas.error(
                    MensajesCitasPaciente.mensaje(CodigoError.CITA_NO_MODIFICABLE, null), List.of());
        }
        CancelarCitaRequestDTO req = new CancelarCitaRequestDTO(cita.idCita(), dniAutenticado);
        return ejecutarOperacion(() -> servicio.cancelarCita(req),
                resp -> "Cita " + cita.codigo() + " cancelada correctamente.");
    }

    /** Solo se pueden confirmar las citas en estado PENDIENTE con fecha futura (FA-01, RN-02, RN-03). */
    public boolean puedeConfirmar(CitaPacienteDTO cita) {
        return cita != null
                && cita.estado() == EstadoCitaPaciente.PENDIENTE
                && cita.fechaHora() != null
                && cita.fechaHora().isAfter(LocalDateTime.now(reloj));
    }

    /** Solo se puede solicitar cambio sobre citas PENDIENTE o CONFIRMADA con fecha futura (FA-02, RN-02, RN-03). */
    public boolean puedeSolicitarCambio(CitaPacienteDTO cita) {
        return cita != null
                && (cita.estado() == EstadoCitaPaciente.PENDIENTE || cita.estado() == EstadoCitaPaciente.CONFIRMADA)
                && cita.fechaHora() != null
                && cita.fechaHora().isAfter(LocalDateTime.now(reloj));
    }

    /** Se pueden cancelar las citas activas (PENDIENTE, CONFIRMADA, CAMBIO_SOLICITADO) no vencidas (FA-03). */
    public boolean puedeCancelar(CitaPacienteDTO cita) {
        return cita != null
                && cita.esActiva()
                && cita.fechaHora() != null
                && cita.fechaHora().isAfter(LocalDateTime.now(reloj));
    }

    /** Mensaje del diálogo de confirmación antes de cancelar una cita (FA-03, RC-01). */
    public String preguntaConfirmacionCancelar(CitaPacienteDTO cita) {
        return "¿Está seguro de que desea cancelar la cita " + cita.codigo()
                + " (" + cita.especialidad() + " · " + cita.facultativo() + ")"
                + " del " + FormatosCitasPaciente.fecha(cita.fechaHora().toLocalDate())
                + " a las " + FormatosCitasPaciente.hora(cita.fechaHora().toLocalTime())
                + "?\nEsta acción liberará el hueco en la agenda y no podrá deshacerse.";
    }

    // ---- Validación de formulario y traducción de respuestas ----

    private ResultadoCitas<CitaPacienteDTO> ejecutarOperacion(Supplier<RespuestaCitaDTO> operacion,
            Function<RespuestaCitaDTO, String> mensajePorDefecto) {
        return llamar(() -> {
            RespuestaCitaDTO resp = operacion.get();
            if (!resp.esExito()) {
                CodigoError codigo = resp.codigoError() == null ? CodigoError.ERROR_INTERNO : resp.codigoError();
                throw new ExcepcionServicioCitas(codigo, null);
            }
            return resp.cita();
        }, cita -> mensajePorDefecto.apply(RespuestaCitaDTO.ok(cita, "")));
    }

    private <T> ResultadoCitas<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T valor = operacion.get();
            return ResultadoCitas.correcto(valor, mensajeExito.apply(valor));
        } catch (ExcepcionServicioCitas e) {
            if (e.codigo() == CodigoError.SIN_CONEXION) {
                return ResultadoCitas.sinConexion(MensajesCitasPaciente.mensaje(CodigoError.SIN_CONEXION, null));
            }
            return ResultadoCitas.error(
                    MensajesCitasPaciente.mensaje(e.codigo(), e.detalle()),
                    camposAfectados(e.codigo(), e.detalle()));
        }
    }

    static List<String> camposAfectados(CodigoError codigo, String detalle) {
        return switch (codigo) {
            case CAMPO_OBLIGATORIO, CAMPO_NO_VALIDO -> detalle == null ? List.of() : enPantalla(detalle);
            case FECHA_PASADA, FUERA_DE_HORARIO, SIN_DISPONIBILIDAD -> List.of(CAMPO_NUEVA_FECHA, CAMPO_NUEVA_HORA);
            case PACIENTE_NO_ENCONTRADO, PACIENTE_DE_BAJA -> List.of(ProtocoloCitasPaciente.CAMPO_DNI);
            default -> List.of();
        };
    }

    private static List<String> enPantalla(String campo) {
        return ProtocoloCitasPaciente.CAMPO_NUEVA_FECHA_HORA.equals(campo)
                ? List.of(CAMPO_NUEVA_FECHA, CAMPO_NUEVA_HORA)
                : List.of(campo);
    }

    private static LocalDate parsearFechaObligatoria(String texto, List<String> errores) {
        if (vacio(texto)) {
            errores.add(CAMPO_NUEVA_FECHA);
            return null;
        }
        try {
            return LocalDate.parse(texto.strip(), Formatos.FECHA_PANTALLA);
        } catch (DateTimeParseException e) {
            errores.add(CAMPO_NUEVA_FECHA);
            return null;
        }
    }

    private static LocalTime parsearHoraObligatoria(String texto, List<String> errores) {
        if (vacio(texto)) {
            errores.add(CAMPO_NUEVA_HORA);
            return null;
        }
        try {
            return LocalTime.parse(texto.strip(), FormatosCitas.HORA_PANTALLA);
        } catch (DateTimeParseException e) {
            errores.add(CAMPO_NUEVA_HORA);
            return null;
        }
    }

    private static ResultadoCitas<CitaPacienteDTO> errorDeValidacion(List<String> errores, String fecha, String hora) {
        String primero = errores.get(0);
        boolean falta = (CAMPO_NUEVA_FECHA.equals(primero) && vacio(fecha))
                || (CAMPO_NUEVA_HORA.equals(primero) && vacio(hora));
        String mensaje = MensajesCitasPaciente.mensaje(
                falta ? CodigoError.CAMPO_OBLIGATORIO : CodigoError.CAMPO_NO_VALIDO, primero);
        if (errores.size() > 1) {
            mensaje += " Revisa también los demás campos marcados.";
        }
        return ResultadoCitas.error(mensaje, errores);
    }

    private static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }
}

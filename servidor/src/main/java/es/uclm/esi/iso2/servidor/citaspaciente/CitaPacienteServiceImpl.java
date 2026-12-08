package es.uclm.esi.iso2.servidor.citaspaciente;

import es.uclm.esi.iso2.comun.dominio.CancelarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.ConfirmarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.RespuestaCitaDTO;
import es.uclm.esi.iso2.comun.dominio.SolicitudCambioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.ValidadorPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitasPaciente;
import es.uclm.esi.iso2.servidor.citas.CitaException;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Implementación de las reglas de negocio de CU01 en el servidor (RN-01 a RN-04).
 *
 * <p>Valida siempre la identidad activa del paciente mediante {@link IPacienteService} (CU12),
 * coordina la cancelación con {@link ICitaService} (CU13) para liberar hueco y solicitudes
 * enlazadas (DEC-089) y persiste estados auxiliares y solicitudes de cambio mediante
 * {@link ICitaPacienteRepository}.</p>
 */
public class CitaPacienteServiceImpl implements ICitaPacienteService {

    public static final LocalTime APERTURA = LocalTime.of(8, 0);
    public static final LocalTime CIERRE = LocalTime.of(20, 0);
    public static final int MAX_MOTIVO = 250;
    public static final String MOTIVO_CANCELACION_PACIENTE = "Cancelada por el paciente";

    private final ICitaPacienteRepository repository;
    private final IPacienteService pacienteService;
    private final ICitaService citaService;
    private final Clock reloj;

    public CitaPacienteServiceImpl(ICitaPacienteRepository repository, IPacienteService pacienteService,
            ICitaService citaService) {
        this(repository, pacienteService, citaService, Clock.systemDefaultZone());
    }

    public CitaPacienteServiceImpl(ICitaPacienteRepository repository, IPacienteService pacienteService,
            ICitaService citaService, Clock reloj) {
        this.repository = repository;
        this.pacienteService = pacienteService;
        this.citaService = citaService;
        this.reloj = reloj;
    }

    @Override
    public List<CitaPacienteDTO> listarCitasPaciente(String dniPaciente) {
        String dni = validarPacienteActivo(dniPaciente);
        return repository.findByDniPacienteOrderByFechaHora(dni).stream()
                .map(CitaEntity::toDTO)
                .toList();
    }

    @Override
    public RespuestaCitaDTO confirmarCita(ConfirmarCitaRequestDTO req) {
        if (req == null) {
            throw new CitaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitasPaciente.CAMPO_ID_CITA);
        }
        String dni = validarPacienteActivo(req.dniPaciente());
        CitaEntity cita = buscarCita(req.idCita());
        validarTitularidadYEstado(cita, dni);
        if (cita.getEstado() != EstadoCitaPaciente.PENDIENTE) {
            throw new CitaException(CodigoError.CITA_NO_MODIFICABLE);
        }
        if (!repository.actualizarEstado(cita.getIdCita(), EstadoCitaPaciente.CONFIRMADA)) {
            throw new CitaException(CodigoError.CITA_NO_MODIFICABLE);
        }
        cita.setEstado(EstadoCitaPaciente.CONFIRMADA);
        return RespuestaCitaDTO.ok(cita.toDTO(), "Cita confirmada correctamente.");
    }

    @Override
    public RespuestaCitaDTO solicitarCambio(SolicitudCambioRequestDTO req) {
        if (req == null) {
            throw new CitaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitasPaciente.CAMPO_ID_CITA);
        }
        String dni = validarPacienteActivo(req.dniPaciente());
        LocalDateTime nuevaFechaHora = req.nuevaFechaHora();
        if (nuevaFechaHora == null) {
            throw new CitaException(CodigoError.CAMPO_OBLIGATORIO,
                    ProtocoloCitasPaciente.CAMPO_NUEVA_FECHA_HORA);
        }
        String motivo = req.motivoCambio() == null ? "" : req.motivoCambio().strip();
        if (motivo.length() > MAX_MOTIVO) {
            throw new CitaException(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitasPaciente.CAMPO_MOTIVO);
        }

        CitaEntity cita = buscarCita(req.idCita());
        validarTitularidadYEstado(cita, dni);
        if (cita.getEstado() != EstadoCitaPaciente.PENDIENTE
                && cita.getEstado() != EstadoCitaPaciente.CONFIRMADA) {
            throw new CitaException(CodigoError.CITA_NO_MODIFICABLE);
        }

        LocalDateTime ahora = LocalDateTime.now(reloj);
        if (!nuevaFechaHora.isAfter(ahora)) {
            throw new CitaException(CodigoError.FECHA_PASADA, ProtocoloCitasPaciente.CAMPO_NUEVA_FECHA_HORA);
        }
        if (!dentroDeHorario(nuevaFechaHora, repository.duracionMinutos(cita.getEspecialidad()))) {
            throw new CitaException(CodigoError.FUERA_DE_HORARIO, ProtocoloCitasPaciente.CAMPO_NUEVA_FECHA_HORA);
        }
        if (!repository.existeDisponibilidad(cita.getEspecialidad(), cita.getFacultativo(), nuevaFechaHora)) {
            throw new CitaException(CodigoError.SIN_DISPONIBILIDAD, ProtocoloCitasPaciente.CAMPO_NUEVA_FECHA_HORA);
        }

        SolicitudCambioEntity solicitud = new SolicitudCambioEntity(
                0L, cita.getIdCita(), nuevaFechaHora, motivo, ahora);
        repository.guardarSolicitudCambio(solicitud);
        if (!repository.actualizarEstado(cita.getIdCita(), EstadoCitaPaciente.CAMBIO_SOLICITADO)) {
            throw new CitaException(CodigoError.CITA_NO_MODIFICABLE);
        }
        cita.setEstado(EstadoCitaPaciente.CAMBIO_SOLICITADO);
        return RespuestaCitaDTO.ok(cita.toDTO(), "Solicitud de cambio registrada correctamente.");
    }

    @Override
    public RespuestaCitaDTO cancelarCita(CancelarCitaRequestDTO req) {
        if (req == null) {
            throw new CitaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitasPaciente.CAMPO_ID_CITA);
        }
        String dni = validarPacienteActivo(req.dniPaciente());
        CitaEntity cita = buscarCita(req.idCita());
        validarTitularidadYEstado(cita, dni);

        if (citaService != null) {
            citaService.cancelarCita(cita.getIdCita(), MOTIVO_CANCELACION_PACIENTE);
        } else if (!repository.actualizarEstado(cita.getIdCita(), EstadoCitaPaciente.CANCELADA)) {
            throw new CitaException(CodigoError.CITA_NO_MODIFICABLE);
        }
        repository.liberarHueco(cita.getIdCita());
        cita.setEstado(EstadoCitaPaciente.CANCELADA);
        return RespuestaCitaDTO.ok(cita.toDTO(), "Cita anulada correctamente.");
    }

    // ---- Validaciones de reglas de negocio ----

    private String validarPacienteActivo(String dni) {
        String normalizado = Paciente.normalizarDni(dni);
        if (normalizado.isEmpty()) {
            throw new CitaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitasPaciente.CAMPO_DNI);
        }
        if (!ValidadorPaciente.dniValido(normalizado)) {
            throw new CitaException(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitasPaciente.CAMPO_DNI);
        }
        EstadoPaciente estado;
        try {
            estado = pacienteService.comprobar(normalizado);
        } catch (PacienteException e) {
            throw new CitaException(e.codigo(), ProtocoloCitasPaciente.CAMPO_DNI);
        }
        if (estado != EstadoPaciente.ACTIVO) {
            throw new CitaException(CodigoError.PACIENTE_DE_BAJA, ProtocoloCitasPaciente.CAMPO_DNI);
        }
        return normalizado;
    }

    private CitaEntity buscarCita(long idCita) {
        return repository.findById(idCita)
                .orElseThrow(() -> new CitaException(CodigoError.CITA_NO_ENCONTRADA));
    }

    /** Verifica titularidad (RN-01), estado activo (RN-02) y fecha futura (RN-03). */
    private void validarTitularidadYEstado(CitaEntity cita, String dni) {
        if (!cita.getDniPaciente().equalsIgnoreCase(dni)) {
            throw new CitaException(CodigoError.CITA_NO_AUTORIZADA);
        }
        if (!cita.esActiva() || cita.getFechaHora() == null
                || !cita.getFechaHora().isAfter(LocalDateTime.now(reloj))) {
            throw new CitaException(CodigoError.CITA_NO_MODIFICABLE);
        }
    }

    /** Horario provisional de atención (DEC-044): lunes a viernes de 08:00 a 20:00. */
    /** DEC-044: la cita debe empezar y acabar el mismo día laborable entre las 08:00 y las 20:00. */
    static boolean dentroDeHorario(LocalDateTime inicio, int duracionMinutos) {
        LocalDateTime fin = inicio.plusMinutes(duracionMinutos);
        DayOfWeek dia = inicio.getDayOfWeek();
        return dia != DayOfWeek.SATURDAY && dia != DayOfWeek.SUNDAY
                && !inicio.toLocalTime().isBefore(APERTURA)
                && fin.toLocalDate().equals(inicio.toLocalDate())
                && !fin.toLocalTime().isAfter(CIERRE);
    }
}

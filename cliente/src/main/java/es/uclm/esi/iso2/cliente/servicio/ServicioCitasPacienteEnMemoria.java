package es.uclm.esi.iso2.cliente.servicio;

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

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Servicio en memoria de CU01 para ejecutar y probar el cliente sin servidor (DEC-059).
 *
 * <p>Aplica las mismas reglas de negocio definidas en CU01 (RN-01 a RN-04, FE-01 a FE-03) y usa
 * datos de ejemplo coherentes con {@code 02_datos.sql} y el catálogo de CU13.</p>
 */
public class ServicioCitasPacienteEnMemoria implements IServicioCitasPaciente {

    public static final LocalTime APERTURA = LocalTime.of(8, 0);
    public static final LocalTime CIERRE = LocalTime.of(20, 0);
    public static final int MAX_MOTIVO = 250;

    private final Map<String, EstadoPaciente> pacientes;
    private final Map<Long, CitaPacienteDTO> citas = new LinkedHashMap<>();
    private final List<SolicitudCambioRequestDTO> solicitudesCambio = new ArrayList<>();
    private final Clock reloj;

    public ServicioCitasPacienteEnMemoria(Map<String, EstadoPaciente> pacientes,
            List<CitaPacienteDTO> citasIniciales, Clock reloj) {
        this.pacientes = new HashMap<>(pacientes);
        if (citasIniciales != null) {
            for (CitaPacienteDTO cita : citasIniciales) {
                this.citas.put(cita.idCita(), cita);
            }
        }
        this.reloj = reloj;
    }

    /** Crea el servicio en memoria con los datos de ejemplo del proyecto. */
    public static ServicioCitasPacienteEnMemoria conDatosDeEjemplo() {
        return conDatosDeEjemplo(Clock.systemDefaultZone());
    }

    static ServicioCitasPacienteEnMemoria conDatosDeEjemplo(Clock reloj) {
        Map<String, EstadoPaciente> pacientesEjemplo = Map.of(
                "12345678Z", EstadoPaciente.ACTIVO,
                "X1234567L", EstadoPaciente.ACTIVO,
                "87654321X", EstadoPaciente.BAJA,
                "11111111H", EstadoPaciente.ACTIVO);

        LocalDate dia1 = ServicioCitasEnMemoria.siguienteDiaLaborable(LocalDate.now(reloj));
        LocalDate dia2 = ServicioCitasEnMemoria.siguienteDiaLaborable(dia1.plusDays(1));
        LocalDate dia3 = ServicioCitasEnMemoria.siguienteDiaLaborable(dia2.plusDays(1));
        LocalDate pasado = LocalDate.now(reloj).minusDays(10);

        List<CitaPacienteDTO> citasEjemplo = List.of(
                new CitaPacienteDTO(1042L, "12345678Z", dia1.atTime(9, 30),
                        "Radiografía de tórax", "Sala de rayos X 1", EstadoCitaPaciente.PENDIENTE),
                new CitaPacienteDTO(1051L, "12345678Z", dia2.atTime(11, 0),
                        "Ecografía abdominal", "Ecógrafo 1", EstadoCitaPaciente.CONFIRMADA),
                new CitaPacienteDTO(1060L, "12345678Z", dia3.atTime(16, 15),
                        "Resonancia magnética de rodilla", "Resonancia 1", EstadoCitaPaciente.CAMBIO_SOLICITADO),
                new CitaPacienteDTO(988L, "12345678Z", pasado.atTime(10, 0),
                        "TAC craneal", "TAC 1", EstadoCitaPaciente.FINALIZADA),
                new CitaPacienteDTO(1070L, "11111111H", dia1.atTime(10, 0),
                        "Radiografía de tórax", "Sala de rayos X 1", EstadoCitaPaciente.CONFIRMADA));

        return new ServicioCitasPacienteEnMemoria(pacientesEjemplo, citasEjemplo, reloj);
    }

    @Override
    public synchronized List<CitaPacienteDTO> listarMisCitas(String dni) {
        String dniNormalizado = validarPacienteActivo(dni);
        return citas.values().stream()
                .filter(c -> c.dniPaciente().equalsIgnoreCase(dniNormalizado))
                .sorted(Comparator.comparing(CitaPacienteDTO::fechaHora).thenComparingLong(CitaPacienteDTO::idCita))
                .toList();
    }

    @Override
    public synchronized RespuestaCitaDTO confirmarCita(ConfirmarCitaRequestDTO req) {
        if (req == null) {
            throw new ExcepcionServicioCitas(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitasPaciente.CAMPO_ID_CITA);
        }
        String dni = validarPacienteActivo(req.dniPaciente());
        CitaPacienteDTO cita = obtenerCitaAutorizada(req.idCita(), dni);
        if (cita.estado() != EstadoCitaPaciente.PENDIENTE || !cita.fechaHora().isAfter(LocalDateTime.now(reloj))) {
            throw new ExcepcionServicioCitas(CodigoError.CITA_NO_MODIFICABLE);
        }
        CitaPacienteDTO actualizada = cita.conEstado(EstadoCitaPaciente.CONFIRMADA);
        citas.put(actualizada.idCita(), actualizada);
        return RespuestaCitaDTO.ok(actualizada, "Cita confirmada correctamente.");
    }

    @Override
    public synchronized RespuestaCitaDTO solicitarCambio(SolicitudCambioRequestDTO req) {
        if (req == null) {
            throw new ExcepcionServicioCitas(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitasPaciente.CAMPO_ID_CITA);
        }
        String dni = validarPacienteActivo(req.dniPaciente());
        CitaPacienteDTO cita = obtenerCitaAutorizada(req.idCita(), dni);
        if ((cita.estado() != EstadoCitaPaciente.PENDIENTE && cita.estado() != EstadoCitaPaciente.CONFIRMADA)
                || !cita.fechaHora().isAfter(LocalDateTime.now(reloj))) {
            throw new ExcepcionServicioCitas(CodigoError.CITA_NO_MODIFICABLE);
        }
        LocalDateTime nuevaFechaHora = req.nuevaFechaHora();
        if (nuevaFechaHora == null) {
            throw new ExcepcionServicioCitas(CodigoError.CAMPO_OBLIGATORIO,
                    ProtocoloCitasPaciente.CAMPO_NUEVA_FECHA_HORA);
        }
        String motivo = req.motivoCambio() == null ? "" : req.motivoCambio().strip();
        if (motivo.length() > MAX_MOTIVO) {
            throw new ExcepcionServicioCitas(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitasPaciente.CAMPO_MOTIVO);
        }
        if (!nuevaFechaHora.isAfter(LocalDateTime.now(reloj))) {
            throw new ExcepcionServicioCitas(CodigoError.FECHA_PASADA,
                    ProtocoloCitasPaciente.CAMPO_NUEVA_FECHA_HORA);
        }
        if (!dentroDeHorario(nuevaFechaHora)) {
            throw new ExcepcionServicioCitas(CodigoError.FUERA_DE_HORARIO,
                    ProtocoloCitasPaciente.CAMPO_NUEVA_FECHA_HORA);
        }
        if (!existeDisponibilidad(cita, nuevaFechaHora)) {
            throw new ExcepcionServicioCitas(CodigoError.SIN_DISPONIBILIDAD,
                    ProtocoloCitasPaciente.CAMPO_NUEVA_FECHA_HORA);
        }

        solicitudesCambio.add(new SolicitudCambioRequestDTO(cita.idCita(), dni, nuevaFechaHora, motivo));
        CitaPacienteDTO actualizada = cita.conEstado(EstadoCitaPaciente.CAMBIO_SOLICITADO);
        citas.put(actualizada.idCita(), actualizada);
        return RespuestaCitaDTO.ok(actualizada, "Solicitud de cambio registrada correctamente.");
    }

    @Override
    public synchronized RespuestaCitaDTO cancelarCita(CancelarCitaRequestDTO req) {
        if (req == null) {
            throw new ExcepcionServicioCitas(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitasPaciente.CAMPO_ID_CITA);
        }
        String dni = validarPacienteActivo(req.dniPaciente());
        CitaPacienteDTO cita = obtenerCitaAutorizada(req.idCita(), dni);
        if (!cita.esActiva() || !cita.fechaHora().isAfter(LocalDateTime.now(reloj))) {
            throw new ExcepcionServicioCitas(CodigoError.CITA_NO_MODIFICABLE);
        }
        CitaPacienteDTO cancelada = cita.conEstado(EstadoCitaPaciente.CANCELADA);
        citas.put(cancelada.idCita(), cancelada);
        return RespuestaCitaDTO.ok(cancelada, "Cita anulada correctamente.");
    }

    /** Devuelve una copia inmutable de las solicitudes de cambio registradas en memoria. */
    public synchronized List<SolicitudCambioRequestDTO> solicitudesCambio() {
        return List.copyOf(solicitudesCambio);
    }

    private String validarPacienteActivo(String dni) {
        String normalizado = Paciente.normalizarDni(dni);
        if (normalizado.isEmpty()) {
            throw new ExcepcionServicioCitas(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitasPaciente.CAMPO_DNI);
        }
        if (!ValidadorPaciente.dniValido(normalizado)) {
            throw new ExcepcionServicioCitas(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitasPaciente.CAMPO_DNI);
        }
        EstadoPaciente estado = pacientes.get(normalizado);
        if (estado == null) {
            throw new ExcepcionServicioCitas(CodigoError.PACIENTE_NO_ENCONTRADO, ProtocoloCitasPaciente.CAMPO_DNI);
        }
        if (estado != EstadoPaciente.ACTIVO) {
            throw new ExcepcionServicioCitas(CodigoError.PACIENTE_DE_BAJA, ProtocoloCitasPaciente.CAMPO_DNI);
        }
        return normalizado;
    }

    private CitaPacienteDTO obtenerCitaAutorizada(long idCita, String dniPaciente) {
        CitaPacienteDTO cita = citas.get(idCita);
        if (cita == null) {
            throw new ExcepcionServicioCitas(CodigoError.CITA_NO_ENCONTRADA);
        }
        if (!cita.dniPaciente().equalsIgnoreCase(dniPaciente)) {
            throw new ExcepcionServicioCitas(CodigoError.CITA_NO_AUTORIZADA);
        }
        return cita;
    }

    private boolean existeDisponibilidad(CitaPacienteDTO citaActual, LocalDateTime nuevaFechaHora) {
        return citas.values().stream()
                .filter(CitaPacienteDTO::esActiva)
                .filter(otra -> otra.idCita() != citaActual.idCita())
                .filter(otra -> otra.fechaHora().equals(nuevaFechaHora))
                .noneMatch(otra -> otra.facultativo().equalsIgnoreCase(citaActual.facultativo())
                        || otra.dniPaciente().equalsIgnoreCase(citaActual.dniPaciente()));
    }

    private static boolean dentroDeHorario(LocalDateTime fechaHora) {
        DayOfWeek dia = fechaHora.getDayOfWeek();
        LocalTime hora = fechaHora.toLocalTime();
        return dia != DayOfWeek.SATURDAY && dia != DayOfWeek.SUNDAY
                && !hora.isBefore(APERTURA) && !hora.isAfter(CIERRE);
    }
}

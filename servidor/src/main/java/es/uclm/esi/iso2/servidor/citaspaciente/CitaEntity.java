package es.uclm.esi.iso2.servidor.citaspaciente;

import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;

import java.time.LocalDateTime;

/**
 * Entidad de servidor que representa una cita desde la perspectiva del paciente (CU01).
 */
public class CitaEntity {

    private long idCita;
    private String dniPaciente;
    private LocalDateTime fechaHora;
    private String especialidad;
    private String facultativo;
    private EstadoCitaPaciente estado;

    public CitaEntity(long idCita, String dniPaciente, LocalDateTime fechaHora,
            String especialidad, String facultativo, EstadoCitaPaciente estado) {
        this.idCita = idCita;
        this.dniPaciente = dniPaciente == null ? "" : dniPaciente;
        this.fechaHora = fechaHora;
        this.especialidad = especialidad == null ? "" : especialidad;
        this.facultativo = facultativo == null ? "" : facultativo;
        this.estado = estado;
    }

    public long getIdCita() {
        return idCita;
    }

    public String getDniPaciente() {
        return dniPaciente;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public String getEspecialidad() {
        return especialidad;
    }

    public String getFacultativo() {
        return facultativo;
    }

    public EstadoCitaPaciente getEstado() {
        return estado;
    }

    public void setEstado(EstadoCitaPaciente estado) {
        this.estado = estado;
    }

    /** Indica si la cita está activa (PENDIENTE, CONFIRMADA o CAMBIO_SOLICITADO). */
    public boolean esActiva() {
        return estado == EstadoCitaPaciente.PENDIENTE
                || estado == EstadoCitaPaciente.CONFIRMADA
                || estado == EstadoCitaPaciente.CAMBIO_SOLICITADO;
    }

    /** Convierte la entidad a su DTO de transferencia para el protocolo. */
    public CitaPacienteDTO toDTO() {
        return new CitaPacienteDTO(idCita, dniPaciente, fechaHora, especialidad, facultativo, estado);
    }
}

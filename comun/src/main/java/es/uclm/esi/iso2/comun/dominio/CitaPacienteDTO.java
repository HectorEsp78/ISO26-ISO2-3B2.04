package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Representación de una cita médica para el portal del paciente (CU01).
 *
 * @param idCita       identificador único de la cita
 * @param dniPaciente  DNI/NIE del paciente titular de la cita
 * @param fechaHora    fecha y hora programada
 * @param especialidad especialidad o tipo de prueba asignado
 * @param facultativo  profesional sanitario o sala/recurso asignado
 * @param estado       estado de la cita para el paciente
 */
public record CitaPacienteDTO(long idCita, String dniPaciente, LocalDateTime fechaHora,
        String especialidad, String facultativo, EstadoCitaPaciente estado) {

    public CitaPacienteDTO {
        dniPaciente = dniPaciente == null ? "" : dniPaciente;
        especialidad = especialidad == null ? "" : especialidad;
        facultativo = facultativo == null ? "" : facultativo;
    }

    /** Indica si la cita admite operaciones mientras no haya vencido (RN-02). */
    public boolean esActiva() {
        return estado == EstadoCitaPaciente.PENDIENTE
                || estado == EstadoCitaPaciente.CONFIRMADA
                || estado == EstadoCitaPaciente.CAMBIO_SOLICITADO;
    }

    /** Código legible de la cita mostrado en pantalla (p. ej. {@code C-1042}). */
    public String codigo() {
        return "C-" + idCita;
    }

    /** Devuelve una copia de la cita con el nuevo estado. */
    public CitaPacienteDTO conEstado(EstadoCitaPaciente nuevoEstado) {
        return new CitaPacienteDTO(idCita, dniPaciente, fechaHora, especialidad, facultativo, nuevoEstado);
    }
}

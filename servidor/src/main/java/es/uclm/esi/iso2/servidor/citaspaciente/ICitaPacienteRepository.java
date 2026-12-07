package es.uclm.esi.iso2.servidor.citaspaciente;

import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Contrato de persistencia para las operaciones de gestión de citas del paciente (CU01).
 */
public interface ICitaPacienteRepository {

    /** Citas registradas de un paciente ordenadas cronológicamente (FP). */
    List<CitaEntity> findByDniPacienteOrderByFechaHora(String dni);

    /** Busca una cita por su identificador. */
    Optional<CitaEntity> findById(long idCita);

    /** Actualiza el estado de la cita si sigue activa. */
    boolean actualizarEstado(long idCita, EstadoCitaPaciente nuevoEstado);

    /** Comprueba si existe hueco disponible para la especialidad/facultativo en la fecha y hora propuestas. */
    boolean existeDisponibilidad(String especialidad, String facultativo, LocalDateTime fechaHora);

    /** Persiste una solicitud de cambio de fecha u hora (FA-02). */
    SolicitudCambioEntity guardarSolicitudCambio(SolicitudCambioEntity solicitud);

    /** Libera el estado auxiliar y hueco asociado a una cita cancelada (FA-03). */
    void liberarHueco(long idCita);
}

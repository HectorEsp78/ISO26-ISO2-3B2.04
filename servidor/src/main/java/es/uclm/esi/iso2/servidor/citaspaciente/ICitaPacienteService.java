package es.uclm.esi.iso2.servidor.citaspaciente;

import es.uclm.esi.iso2.comun.dominio.CancelarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.ConfirmarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.RespuestaCitaDTO;
import es.uclm.esi.iso2.comun.dominio.SolicitudCambioRequestDTO;

import java.util.List;

/**
 * Servicio de negocio del servidor para el caso de uso CU01 (Gestionar citas del paciente).
 */
public interface ICitaPacienteService {

    /** Consulta las citas registradas del paciente ordenadas cronológicamente (FP). */
    List<CitaPacienteDTO> listarCitasPaciente(String dniPaciente);

    /** Confirma asistencia a una cita pendiente del paciente (FA-01). */
    RespuestaCitaDTO confirmarCita(ConfirmarCitaRequestDTO req);

    /** Registra una solicitud de cambio de fecha u hora sobre una cita activa (FA-02). */
    RespuestaCitaDTO solicitarCambio(SolicitudCambioRequestDTO req);

    /** Cancela una cita activa del paciente y libera el hueco en la agenda (FA-03). */
    RespuestaCitaDTO cancelarCita(CancelarCitaRequestDTO req);
}

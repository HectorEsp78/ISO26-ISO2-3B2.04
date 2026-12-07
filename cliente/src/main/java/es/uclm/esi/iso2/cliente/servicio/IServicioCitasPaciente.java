package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.CancelarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.ConfirmarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.RespuestaCitaDTO;
import es.uclm.esi.iso2.comun.dominio.SolicitudCambioRequestDTO;

import java.util.List;

/**
 * Contrato de acceso a las operaciones de gestión de citas del paciente (CU01).
 *
 * <p>En caso de error de negocio o de comunicación, lanza {@link ExcepcionServicioCitas}.</p>
 */
public interface IServicioCitasPaciente {

    /** Consulta las citas registradas del paciente ordenadas cronológicamente (FP). */
    List<CitaPacienteDTO> listarMisCitas(String dni);

    /** Confirma una cita pendiente del paciente (FA-01). */
    RespuestaCitaDTO confirmarCita(ConfirmarCitaRequestDTO req);

    /** Registra una solicitud de cambio de fecha u hora sobre una cita activa (FA-02). */
    RespuestaCitaDTO solicitarCambio(SolicitudCambioRequestDTO req);

    /** Cancela una cita activa del paciente liberando el hueco (FA-03). */
    RespuestaCitaDTO cancelarCita(CancelarCitaRequestDTO req);
}

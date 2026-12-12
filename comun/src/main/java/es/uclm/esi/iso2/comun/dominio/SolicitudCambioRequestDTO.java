package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Petición para solicitar un cambio de fecha u hora sobre una cita activa (CU01, FA-02).
 *
 * @param idCita         identificador de la cita
 * @param dniPaciente    DNI/NIE del paciente autenticado
 * @param nuevaFechaHora nueva fecha y hora propuesta
 * @param motivoCambio   justificación opcional (cadena vacía si no se indica)
 */
public record SolicitudCambioRequestDTO(long idCita, String dniPaciente, LocalDateTime nuevaFechaHora,
        String motivoCambio) {

    public SolicitudCambioRequestDTO {
        dniPaciente = dniPaciente == null ? "" : dniPaciente;
        motivoCambio = motivoCambio == null ? "" : motivoCambio;
    }
}

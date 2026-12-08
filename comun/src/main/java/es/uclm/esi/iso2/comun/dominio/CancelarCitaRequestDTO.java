package es.uclm.esi.iso2.comun.dominio;

/**
 * Petición para cancelar una cita activa del paciente (CU01, FA-03).
 *
 * @param idCita      identificador de la cita
 * @param dniPaciente DNI/NIE del paciente autenticado
 */
public record CancelarCitaRequestDTO(long idCita, String dniPaciente) {

    public CancelarCitaRequestDTO {
        dniPaciente = dniPaciente == null ? "" : dniPaciente;
    }
}

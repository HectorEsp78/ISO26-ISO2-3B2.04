package es.uclm.esi.iso2.comun.dominio;

/**
 * Petición para confirmar una cita pendiente del paciente (CU01, FA-01).
 *
 * @param idCita      identificador de la cita
 * @param dniPaciente DNI/NIE del paciente autenticado
 */
public record ConfirmarCitaRequestDTO(long idCita, String dniPaciente) {

    public ConfirmarCitaRequestDTO {
        dniPaciente = dniPaciente == null ? "" : dniPaciente;
    }
}

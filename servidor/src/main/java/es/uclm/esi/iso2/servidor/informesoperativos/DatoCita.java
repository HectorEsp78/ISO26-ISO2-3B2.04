package es.uclm.esi.iso2.servidor.informesoperativos;

import java.time.LocalDateTime;

/**
 * Cita no cancelada leída por {@link IInformeOperativoDAO}, sin los datos del paciente (RN-11).
 *
 * @param idRecurso recurso de la cita
 * @param inicio    inicio de la cita
 * @param fin       fin de la cita
 */
public record DatoCita(int idRecurso, LocalDateTime inicio, LocalDateTime fin) {
}

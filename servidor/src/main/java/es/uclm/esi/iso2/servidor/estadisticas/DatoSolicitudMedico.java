package es.uclm.esi.iso2.servidor.estadisticas;

import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.Prioridad;

import java.time.LocalDate;

/**
 * Una solicitud del médico tal y como la lee {@link IEstadisticasDAO}, con lo que hace falta de su
 * cita y de su prueba (DEC-130). No lleva datos del paciente (RN-06).
 *
 * @param idTipoPrueba   tipo de prueba de la solicitud
 * @param prioridad      prioridad de la solicitud
 * @param estado         estado de la solicitud
 * @param fechaSolicitud día en que se hizo la solicitud
 * @param diaCita        día de su cita, si tiene una que no está cancelada; si no, {@code null}
 * @param idRecurso      recurso de esa cita, o {@code null}
 * @param minutosCita    duración de esa cita, o {@code 0}
 * @param diaRealizacion día en que se hizo la prueba, si está realizada; si no, {@code null}
 */
public record DatoSolicitudMedico(int idTipoPrueba, Prioridad prioridad, EstadoSolicitud estado,
                                  LocalDate fechaSolicitud, LocalDate diaCita, Integer idRecurso, int minutosCita,
                                  LocalDate diaRealizacion) {
}

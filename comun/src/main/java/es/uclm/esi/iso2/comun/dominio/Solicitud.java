package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Solicitud de prueba diagnóstica registrada por un médico (CU06, apartado 8, y DEC-081).
 *
 * <p>Objeto de solo lectura. El identificador, la fecha de solicitud y el estado los asigna el
 * servidor (RN-06). La cita es {@code null} hasta que CU13 o CU15 asignen una (DEC-067 y
 * DEC-087).</p>
 *
 * @param id                identificador; {@code 0} mientras no se ha guardado
 * @param dniPaciente       DNI/NIE del paciente (RN-02, DEC-055)
 * @param idMedico          médico solicitante (1 a 20 caracteres, DEC-072)
 * @param idTipoPrueba      tipo de prueba del catálogo (RN-03, DEC-047)
 * @param indicacionClinica indicación clínica (1 a 500 caracteres)
 * @param justificacion     justificación (1 a 500 caracteres)
 * @param prioridad         {@link Prioridad} de la solicitud (RN-05)
 * @param fechaSolicitud    la asigna el servidor al registrar (RN-06)
 * @param estado            {@link EstadoSolicitud}; {@code PENDIENTE_DE_CITAR} al crear (RN-06)
 * @param idCita            cita asignada; {@code null} mientras no tenga
 */
public record Solicitud(long id, String dniPaciente, String idMedico, int idTipoPrueba,
        String indicacionClinica, String justificacion, Prioridad prioridad,
        LocalDateTime fechaSolicitud, EstadoSolicitud estado, Long idCita) {
}

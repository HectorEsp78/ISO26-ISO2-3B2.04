package es.uclm.esi.iso2.comun.dominio;

/**
 * Estado de una cita desde la perspectiva del paciente (CU01).
 *
 * <p>Al integrarse con la tabla {@code cita} de CU13:
 * <ul>
 *   <li>{@link #PENDIENTE}, {@link #CONFIRMADA} y {@link #CAMBIO_SOLICITADO} corresponden a citas
 *       activas ({@code EstadoCita.PROGRAMADA} en CU13).</li>
 *   <li>{@link #CANCELADA} corresponde a {@code EstadoCita.CANCELADA}.</li>
 *   <li>{@link #FINALIZADA} corresponde a {@code EstadoCita.REALIZADA}.</li>
 * </ul>
 * </p>
 */
public enum EstadoCitaPaciente {
    PENDIENTE,
    CONFIRMADA,
    CAMBIO_SOLICITADO,
    CANCELADA,
    FINALIZADA
}

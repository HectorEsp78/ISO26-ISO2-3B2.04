package es.uclm.esi.iso2.servidor.informesoperativos;

/**
 * Cita leída por {@link IInformeOperativoDAO} para el informe de cancelaciones, en cualquier estado
 * y sin los datos del paciente (RN-11).
 *
 * @param idTipoPrueba tipo de prueba de la cita
 * @param cancelada    si la cita está {@code CANCELADA}
 * @param motivo       motivo de la cancelación, o {@code null}; no sale del servidor (RN-10)
 */
public record DatoCancelacion(int idTipoPrueba, boolean cancelada, String motivo) {
}

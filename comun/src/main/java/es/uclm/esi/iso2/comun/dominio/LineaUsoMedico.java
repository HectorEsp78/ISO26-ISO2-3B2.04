package es.uclm.esi.iso2.comun.dominio;

import java.util.List;
import java.util.OptionalDouble;

/**
 * Línea de la estadística «Uso por médico» de CU21 (DEC-133): las solicitudes de un médico en el periodo,
 * contadas por estado. Solo lleva el identificador provisional del médico (DEC-072), nunca datos de los
 * pacientes (RN-06 y RN-07).
 *
 * <p>El total y la adherencia se calculan con {@link LineaSolicitudesMedico}, para que la fórmula de CU11
 * (RN-05) esté en un solo sitio (RN-08).</p>
 *
 * @param idMedico    identificador provisional del médico, o {@link #NOMBRE_TOTAL} en la línea de totales
 * @param pendientes  solicitudes pendientes de citar
 * @param citadas     solicitudes con cita
 * @param realizadas  solicitudes con la prueba realizada
 * @param canceladas  solicitudes canceladas
 */
public record LineaUsoMedico(String idMedico, int pendientes, int citadas, int realizadas, int canceladas) {

    /** Nombre de la línea que suma todas las demás. */
    public static final String NOMBRE_TOTAL = LineaSolicitudesMedico.NOMBRE_TOTAL;

    /** Total de solicitudes del médico. */
    public int total() {
        return recuento().total();
    }

    /** Realizadas entre realizadas y canceladas; vacío si ninguna ha terminado (RN-05, FA-06). */
    public OptionalDouble adherencia() {
        return recuento().adherencia();
    }

    /** Línea «Total», que suma cada estado de las líneas indicadas. */
    public static LineaUsoMedico total(List<LineaUsoMedico> lineas) {
        LineaSolicitudesMedico suma = LineaSolicitudesMedico.total(
                lineas.stream().map(LineaUsoMedico::recuento).toList());
        return new LineaUsoMedico(NOMBRE_TOTAL, suma.pendientes(), suma.citadas(), suma.realizadas(),
                suma.canceladas());
    }

    private LineaSolicitudesMedico recuento() {
        return new LineaSolicitudesMedico(0, idMedico, pendientes, citadas, realizadas, canceladas);
    }
}

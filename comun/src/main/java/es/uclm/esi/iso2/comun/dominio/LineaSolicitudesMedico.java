package es.uclm.esi.iso2.comun.dominio;

import java.util.List;
import java.util.OptionalDouble;

/**
 * Línea de las estadísticas de solicitudes de CU11: las solicitudes de un médico de un tipo de
 * prueba, contadas por estado, y su adherencia (DEC-129).
 *
 * @param idTipoPrueba identificador del tipo de prueba ({@code 0} en la línea de totales)
 * @param tipoPrueba   nombre del tipo de prueba
 * @param pendientes   solicitudes {@code PENDIENTE_DE_CITAR}
 * @param citadas      solicitudes {@code CITADA}
 * @param realizadas   solicitudes {@code REALIZADA}
 * @param canceladas   solicitudes {@code CANCELADA}
 */
public record LineaSolicitudesMedico(int idTipoPrueba, String tipoPrueba, int pendientes, int citadas,
                                     int realizadas, int canceladas) {

    public static final String NOMBRE_TOTAL = "Total";

    /** Número de solicitudes de la línea, en cualquier estado. */
    public int total() {
        return pendientes + citadas + realizadas + canceladas;
    }

    /**
     * Adherencia (RN-05): porcentaje de solicitudes realizadas entre las que ya han terminado
     * (realizadas o canceladas), o vacío si todavía no ha terminado ninguna.
     */
    public OptionalDouble adherencia() {
        int terminadas = realizadas + canceladas;
        return terminadas == 0 ? OptionalDouble.empty() : OptionalDouble.of(realizadas * 100.0 / terminadas);
    }

    /** Línea «Total» con la suma de las líneas indicadas. */
    public static LineaSolicitudesMedico total(List<LineaSolicitudesMedico> lineas) {
        int p = 0;
        int ci = 0;
        int r = 0;
        int ca = 0;
        for (LineaSolicitudesMedico l : lineas) {
            p += l.pendientes();
            ci += l.citadas();
            r += l.realizadas();
            ca += l.canceladas();
        }
        return new LineaSolicitudesMedico(0, NOMBRE_TOTAL, p, ci, r, ca);
    }
}

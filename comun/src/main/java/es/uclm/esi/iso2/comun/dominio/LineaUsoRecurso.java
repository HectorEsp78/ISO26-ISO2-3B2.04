package es.uclm.esi.iso2.comun.dominio;

import java.util.List;
import java.util.OptionalDouble;

/**
 * Línea del uso de recursos de CU11: las citas no canceladas de las solicitudes de un médico que
 * usan un recurso (DEC-129, RN-04).
 *
 * @param idRecurso identificador del recurso
 * @param recurso   nombre del recurso
 * @param citas     número de citas
 * @param minutos   suma de la duración de esas citas
 */
public record LineaUsoRecurso(int idRecurso, String recurso, int citas, long minutos) {

    /**
     * Parte de los minutos de todas las líneas que corresponde a esta, en porcentaje, o vacío si
     * entre todas no suman ningún minuto.
     */
    public OptionalDouble porcentajeDe(List<LineaUsoRecurso> todas) {
        long total = todas.stream().mapToLong(LineaUsoRecurso::minutos).sum();
        return total == 0 ? OptionalDouble.empty() : OptionalDouble.of(minutos * 100.0 / total);
    }
}

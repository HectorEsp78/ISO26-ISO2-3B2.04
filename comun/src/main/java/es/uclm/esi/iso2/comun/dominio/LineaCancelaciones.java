package es.uclm.esi.iso2.comun.dominio;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/**
 * Línea del informe de cancelaciones de CU16: los totales de un tipo de prueba (DEC-125).
 *
 * @param idTipoPrueba identificador del tipo de prueba ({@code 0} en la línea de totales)
 * @param tipoPrueba   nombre del tipo de prueba
 * @param totalCitas   número de citas del periodo, en cualquier estado
 * @param porMotivo    número de citas canceladas de cada grupo; los grupos que falten valen {@code 0}
 */
public record LineaCancelaciones(int idTipoPrueba, String tipoPrueba, int totalCitas,
                                 Map<GrupoMotivo, Integer> porMotivo) {

    public static final String NOMBRE_TOTAL = "Total";

    public LineaCancelaciones {
        Map<GrupoMotivo, Integer> completo = new EnumMap<>(GrupoMotivo.class);
        for (GrupoMotivo grupo : GrupoMotivo.values()) {
            completo.put(grupo, porMotivo.getOrDefault(grupo, 0));
        }
        porMotivo = Collections.unmodifiableMap(completo);
    }

    /** Número de citas canceladas, sumando todos los grupos. */
    public int canceladas() {
        return porMotivo.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** Porcentaje de citas canceladas, o vacío si no hay citas. */
    public OptionalDouble porcentaje() {
        return totalCitas == 0
                ? OptionalDouble.empty()
                : OptionalDouble.of(canceladas() * 100.0 / totalCitas);
    }

    /** Línea «Total» con la suma de las líneas indicadas. */
    public static LineaCancelaciones total(List<LineaCancelaciones> lineas) {
        int citas = 0;
        Map<GrupoMotivo, Integer> suma = new EnumMap<>(GrupoMotivo.class);
        for (LineaCancelaciones linea : lineas) {
            citas += linea.totalCitas();
            linea.porMotivo().forEach((grupo, n) -> suma.merge(grupo, n, Integer::sum));
        }
        return new LineaCancelaciones(0, NOMBRE_TOTAL, citas, suma);
    }
}

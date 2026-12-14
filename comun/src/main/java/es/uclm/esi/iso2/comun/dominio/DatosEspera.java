package es.uclm.esi.iso2.comun.dominio;

import java.util.OptionalDouble;

/**
 * Totales de espera de un grupo de entradas de la lista de espera (CU16, RN-08). Los días son
 * naturales.
 *
 * @param numero     número de entradas del grupo
 * @param totalDias  suma de los días de espera de todas ellas
 * @param maximoDias espera más larga
 */
public record DatosEspera(int numero, long totalDias, long maximoDias) {

    /** Espera media en días, o vacío si el grupo no tiene entradas. */
    public OptionalDouble media() {
        return numero == 0 ? OptionalDouble.empty() : OptionalDouble.of((double) totalDias / numero);
    }
}

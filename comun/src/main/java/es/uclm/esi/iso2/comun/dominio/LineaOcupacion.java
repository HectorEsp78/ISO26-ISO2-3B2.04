package es.uclm.esi.iso2.comun.dominio;

import java.util.OptionalDouble;

/**
 * Línea del informe de ocupación de CU16: los totales de un recurso en el periodo (DEC-125).
 *
 * @param idRecurso          identificador del recurso
 * @param recurso            nombre del recurso
 * @param agendas            número de agendas del recurso en el periodo
 * @param minutosDisponibles suma de las franjas {@code DISPONIBLE} de esas agendas (RN-03)
 * @param minutosOcupados    suma de las citas que caben enteras en una de esas franjas (RN-04)
 * @param citasFueraDeAgenda número de las demás citas no canceladas (RN-05)
 */
public record LineaOcupacion(int idRecurso, String recurso, int agendas, long minutosDisponibles,
                             long minutosOcupados, int citasFueraDeAgenda) {

    /**
     * Porcentaje del tiempo disponible que está ocupado.
     *
     * @return el porcentaje, o vacío si el recurso no tiene tiempo disponible en el periodo (FA-05)
     */
    public OptionalDouble porcentaje() {
        return minutosDisponibles == 0
                ? OptionalDouble.empty()
                : OptionalDouble.of(minutosOcupados * 100.0 / minutosDisponibles);
    }
}

package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalTime;

/**
 * Tramo de apertura del centro con su día de la semana (CU17, DEC-150): es una fila del horario
 * general.
 *
 * @param dia      día de la semana, de 1 (lunes) a 7 (domingo)
 * @param apertura hora a la que abre
 * @param cierre   hora a la que cierra
 */
public record TramoSemanal(int dia, LocalTime apertura, LocalTime cierre) {

    public TramoHorario tramo() {
        return new TramoHorario(apertura, cierre);
    }
}

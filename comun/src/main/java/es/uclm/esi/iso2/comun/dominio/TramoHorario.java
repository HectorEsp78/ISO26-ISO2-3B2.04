package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalTime;

/**
 * Tramo de apertura del centro dentro de un día (CU17, DEC-148): de {@code apertura} a {@code cierre}.
 * Las reglas las comprueba {@link ValidadorHorario}.
 *
 * @param apertura hora a la que abre; puede ser {@code null} si no se ha indicado
 * @param cierre   hora a la que cierra; puede ser {@code null} si no se ha indicado
 */
public record TramoHorario(LocalTime apertura, LocalTime cierre) {
}

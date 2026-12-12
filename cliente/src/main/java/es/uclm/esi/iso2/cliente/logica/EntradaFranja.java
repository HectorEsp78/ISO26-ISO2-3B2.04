package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.EstadoFranja;

/**
 * Lo que el usuario ha escrito o elegido en el formulario de franja, tal cual, antes de comprobarlo.
 *
 * @param inicio        hora de inicio escrita como {@code hh:mm}
 * @param fin           hora de fin escrita como {@code hh:mm}
 * @param estado        disponible o bloqueada ({@code null} si no ha elegido ninguno)
 * @param motivoBloqueo motivo si está bloqueada; puede estar vacío
 */
public record EntradaFranja(String inicio, String fin, EstadoFranja estado, String motivoBloqueo) {
}

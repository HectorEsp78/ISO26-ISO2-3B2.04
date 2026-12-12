package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.Recurso;

/**
 * Lo que el usuario ha escrito o elegido en el formulario de agenda, tal cual, antes de comprobarlo.
 *
 * @param recurso       recurso elegido ({@code null} si no ha elegido ninguno)
 * @param fecha         fecha escrita como {@code dd/mm/aaaa}
 * @param apertura      hora de apertura escrita como {@code hh:mm}
 * @param cierre        hora de cierre escrita como {@code hh:mm}
 * @param observaciones texto libre; vacío si no hay
 */
public record EntradaAgenda(Recurso recurso, String fecha, String apertura, String cierre,
        String observaciones) {
}

package es.uclm.esi.iso2.servidor.informesoperativos;

import es.uclm.esi.iso2.comun.dominio.Prioridad;

import java.time.LocalDate;

/**
 * Entrada de la lista de espera leída por {@link IInformeOperativoDAO}, sin los datos del paciente
 * (RN-11). Solo lleva los días porque la espera se mide en días naturales (RN-08).
 *
 * @param idTipoPrueba tipo de prueba de la entrada
 * @param prioridad    prioridad de la entrada
 * @param entrada      día en que entró en la lista
 * @param resolucion   día en que se le asignó un hueco, o {@code null} si sigue en espera
 */
public record DatoEspera(int idTipoPrueba, Prioridad prioridad, LocalDate entrada, LocalDate resolucion) {
}

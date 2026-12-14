package es.uclm.esi.iso2.servidor.informesoperativos;

import java.time.LocalDateTime;

/**
 * Franja de una agenda leída por {@link IInformeOperativoDAO}. Una agenda sin franjas da una sola
 * fila con {@code inicio} y {@code fin} a {@code null}, para que la agenda se cuente.
 *
 * @param idRecurso  recurso de la agenda
 * @param idAgenda   agenda a la que pertenece
 * @param inicio     inicio de la franja, o {@code null} si la agenda no tiene franjas
 * @param fin        fin de la franja, o {@code null} si la agenda no tiene franjas
 * @param disponible si la franja está {@code DISPONIBLE}
 */
public record DatoFranja(int idRecurso, long idAgenda, LocalDateTime inicio, LocalDateTime fin,
                         boolean disponible) {
}

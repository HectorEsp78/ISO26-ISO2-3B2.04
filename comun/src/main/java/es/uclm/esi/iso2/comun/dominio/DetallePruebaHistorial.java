package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Detalle de una prueba del historial del paciente (CU03, flujo 6.2): los datos de la lista, las
 * observaciones de la realización y, si el informe está {@code FINALIZADO}, sus hallazgos y su
 * conclusión (DEC-102). Un informe en {@code BORRADOR} no se envía al paciente.
 *
 * @param prueba            datos de la prueba que se muestran en la lista
 * @param observaciones     observaciones que escribió el médico al registrarla; cadena vacía si no hay
 * @param hallazgos         hallazgos del informe finalizado; cadena vacía si no hay informe disponible
 * @param conclusion        conclusión del informe finalizado; cadena vacía si no hay informe disponible
 * @param fechaInforme      fecha de finalización del informe; {@code null} si no hay informe disponible
 */
public record DetallePruebaHistorial(PruebaHistorial prueba, String observaciones, String hallazgos,
        String conclusion, LocalDateTime fechaInforme) {

    public DetallePruebaHistorial {
        observaciones = observaciones == null ? "" : observaciones;
        hallazgos = hallazgos == null ? "" : hallazgos;
        conclusion = conclusion == null ? "" : conclusion;
    }

    /** {@code true} si el paciente puede leer el informe (está finalizado). */
    public boolean informeDisponible() {
        return prueba.informeDisponible();
    }
}

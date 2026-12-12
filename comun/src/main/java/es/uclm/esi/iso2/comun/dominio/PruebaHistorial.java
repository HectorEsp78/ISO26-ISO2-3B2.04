package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Una prueba realizada tal como la ve el paciente en su historial (CU03, DEC-102). No lleva las
 * incidencias ni los datos internos del registro de CU10.
 *
 * @param idPrueba             identificador de la prueba (CU10)
 * @param tipoPrueba           nombre del tipo de prueba (catálogo de CU06)
 * @param fechaHoraRealizacion fecha y hora en que se hizo la prueba
 * @param idMedico             médico que la registró (identificador provisional, DEC-072)
 * @param informeDisponible    {@code true} si la prueba tiene un informe {@code FINALIZADO} (CU09)
 */
public record PruebaHistorial(long idPrueba, String tipoPrueba, LocalDateTime fechaHoraRealizacion,
        String idMedico, boolean informeDisponible) {

    public PruebaHistorial {
        tipoPrueba = tipoPrueba == null ? "" : tipoPrueba;
        idMedico = idMedico == null ? "" : idMedico;
    }
}

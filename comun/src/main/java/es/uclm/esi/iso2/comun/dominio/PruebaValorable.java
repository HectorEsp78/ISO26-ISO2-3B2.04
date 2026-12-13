package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Prueba realizada del paciente que se puede valorar o a la que se puede referir una incidencia
 * (CU04, DEC-139).
 *
 * @param idPrueba             identificador de la prueba (CU10)
 * @param tipoPrueba           nombre del tipo de prueba (catálogo de CU06)
 * @param fechaHoraRealizacion cuándo se hizo
 * @param valorada             {@code true} si el paciente ya ha enviado la encuesta de esta prueba
 */
public record PruebaValorable(long idPrueba, String tipoPrueba, LocalDateTime fechaHoraRealizacion,
        boolean valorada) {

    public PruebaValorable {
        tipoPrueba = tipoPrueba == null ? "" : tipoPrueba;
    }
}

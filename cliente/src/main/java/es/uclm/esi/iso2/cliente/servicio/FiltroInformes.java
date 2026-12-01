package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.EstadoInforme;

import java.time.LocalDate;

/**
 * Filtros de la búsqueda de informes (flujo 6.4). Cualquiera puede ser {@code null} (o el DNI
 * vacío), que significa «sin filtro».
 *
 * @param dni      DNI/NIE del paciente
 * @param idPrueba prueba del informe
 * @param desde    fecha de creación mínima, incluida
 * @param hasta    fecha de creación máxima, incluida
 * @param estado   estado del informe
 */
public record FiltroInformes(String dni, Long idPrueba, LocalDate desde, LocalDate hasta, EstadoInforme estado) {

    /** Sin ningún filtro: todos los informes del médico. */
    public static FiltroInformes ninguno() {
        return new FiltroInformes(null, null, null, null, null);
    }
}

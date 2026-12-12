package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Datos para asignar un hueco disponible a una entrada en lista de espera (CU15, flujo 6.4).
 *
 * @param idEntrada       identificador de la entrada en estado {@code EN_ESPERA}
 * @param idRecurso       identificador del recurso (sala o equipo)
 * @param inicio          fecha y hora de inicio del hueco elegido
 * @param duracionMinutos duración de la cita; {@code null} para usar la del tipo de prueba
 */
public record AsignarHuecoRequestDTO(long idEntrada, Integer idRecurso, LocalDateTime inicio,
        Integer duracionMinutos) {
}

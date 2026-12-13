package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Encuesta de satisfacción de un paciente sobre una prueba realizada (CU04, DEC-138). Hay una como
 * máximo por prueba.
 *
 * @param id             identificador, lo asigna el sistema
 * @param idPrueba       prueba valorada
 * @param trato          valoración del trato del personal, de 1 a 5
 * @param espera         valoración del tiempo de espera, de 1 a 5
 * @param instalaciones  valoración de las instalaciones, de 1 a 5
 * @param comentario     comentario libre, vacío si no hay
 * @param fechaHora      cuándo la registró el servidor
 */
public record EncuestaSatisfaccion(long id, long idPrueba, int trato, int espera, int instalaciones,
        String comentario, LocalDateTime fechaHora) {

    public EncuestaSatisfaccion {
        comentario = comentario == null ? "" : comentario;
    }
}

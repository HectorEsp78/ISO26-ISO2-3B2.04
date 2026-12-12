package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Datos que introduce el usuario para crear una agenda (CU14, DEC-118).
 *
 * <p>Los campos pueden ser {@code null} si el usuario no los ha rellenado: es el servidor quien
 * decide qué falta.</p>
 */
public record DatosAgenda(Integer idRecurso, LocalDate fecha, LocalTime apertura, LocalTime cierre,
        String observaciones) {
}

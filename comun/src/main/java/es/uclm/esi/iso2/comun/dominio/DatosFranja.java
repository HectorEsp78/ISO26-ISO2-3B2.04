package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalTime;

/**
 * Datos que introduce el usuario para añadir o modificar una franja (CU14, DEC-118).
 *
 * <p>En una modificación, un campo {@code null} deja el valor que ya tenía la franja.</p>
 */
public record DatosFranja(LocalTime inicio, LocalTime fin, EstadoFranja estado, String motivoBloqueo) {
}

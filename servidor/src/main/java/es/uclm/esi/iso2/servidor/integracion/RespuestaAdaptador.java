package es.uclm.esi.iso2.servidor.integracion;

/**
 * Lo que devuelve un adaptador al comprobar la conexión con un sistema externo (DEC-155).
 *
 * @param correcta {@code true} si el sistema ha respondido bien
 * @param detalle  texto de la respuesta o del fallo, para el administrador
 */
public record RespuestaAdaptador(boolean correcta, String detalle) {
}

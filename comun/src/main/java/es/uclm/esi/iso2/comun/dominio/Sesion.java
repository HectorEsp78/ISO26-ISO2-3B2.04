package es.uclm.esi.iso2.comun.dominio;

/**
 * Sesión abierta tras entrar (DEC-162). Es lo único que llega al cliente: nunca el hash.
 *
 * @param token     identificador opaco de 128 bits aleatorios; el cliente lo envía en cada petición
 * @param idUsuario identificador del usuario
 * @param rol       rol del usuario
 */
public record Sesion(String token, String idUsuario, Rol rol) {
}

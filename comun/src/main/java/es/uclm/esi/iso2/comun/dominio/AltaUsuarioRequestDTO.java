package es.uclm.esi.iso2.comun.dominio;

/**
 * Petición para dar de alta un usuario con su rol (CU18, flujo 6.2).
 */
public record AltaUsuarioRequestDTO(String idUsuario, Rol rol) {
}

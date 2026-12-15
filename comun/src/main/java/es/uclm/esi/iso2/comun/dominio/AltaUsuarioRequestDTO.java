package es.uclm.esi.iso2.comun.dominio;

/**
 * Petición para dar de alta un usuario con su nombre completo y su rol (CU18, flujo 6.2).
 */
public record AltaUsuarioRequestDTO(String idUsuario, String nombreCompleto, Rol rol) {
}

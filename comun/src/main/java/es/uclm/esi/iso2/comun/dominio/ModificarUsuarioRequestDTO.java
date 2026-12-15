package es.uclm.esi.iso2.comun.dominio;

/**
 * Petición para modificar el rol asignado a un usuario existente (CU18, flujo 6.2).
 */
public record ModificarUsuarioRequestDTO(String idUsuario, Rol rol) {
}

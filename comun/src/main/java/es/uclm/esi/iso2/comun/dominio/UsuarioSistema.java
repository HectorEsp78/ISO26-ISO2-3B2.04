package es.uclm.esi.iso2.comun.dominio;

/**
 * Usuario del sistema gestionado por CU18 sobre la tabla {@code usuario} definida en CU23
 * (DEC-160). Reutiliza {@link Rol}.
 */
public record UsuarioSistema(String idUsuario, Rol rol, boolean activo) {
}

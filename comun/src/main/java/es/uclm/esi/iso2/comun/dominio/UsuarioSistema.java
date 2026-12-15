package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Usuario del sistema gestionado por CU18 sobre la tabla {@code usuario} definida en CU23
 * (DEC-160). Reutiliza {@link Rol}. El nombre completo lo escribe el administrador y la fecha de alta
 * la asigna el servidor al registrar el usuario (RN-03, CA-01 y CA-03).
 */
public record UsuarioSistema(String idUsuario, String nombreCompleto, Rol rol, boolean activo,
                             LocalDateTime fechaAlta) {
}

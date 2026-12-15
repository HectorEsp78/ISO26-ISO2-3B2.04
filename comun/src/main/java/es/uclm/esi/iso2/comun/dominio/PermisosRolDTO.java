package es.uclm.esi.iso2.comun.dominio;

import java.util.List;

/**
 * Matriz de permisos concedidos a un rol (CU18, flujo 6.4).
 */
public record PermisosRolDTO(Rol rol, List<String> permisosConcedidos) {

    public PermisosRolDTO {
        permisosConcedidos = permisosConcedidos == null ? List.of() : List.copyOf(permisosConcedidos);
    }
}

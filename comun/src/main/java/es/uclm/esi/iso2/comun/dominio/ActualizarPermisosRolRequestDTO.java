package es.uclm.esi.iso2.comun.dominio;

import java.util.List;

/**
 * Petición para reemplazar atómicamente los permisos de un rol (CU18, flujo 6.4).
 */
public record ActualizarPermisosRolRequestDTO(Rol rol, List<String> codigosPermiso) {

    public ActualizarPermisosRolRequestDTO {
        codigosPermiso = codigosPermiso == null ? List.of() : List.copyOf(codigosPermiso);
    }
}

package es.uclm.esi.iso2.comun.dominio;

/**
 * Criterios opcionales para filtrar usuarios del sistema (CU18, flujo 6.1).
 */
public record FiltroUsuariosDTO(String texto, Rol rol, Boolean activo) {

    public static final FiltroUsuariosDTO SIN_FILTROS = new FiltroUsuariosDTO(null, null, null);
}

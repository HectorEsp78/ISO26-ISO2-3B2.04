package es.uclm.esi.iso2.cliente.logica;

/**
 * Resultado de una operación de {@link GestorRolesPermisosCliente} (CU18).
 */
public record ResultadoRolesPermisos<T>(boolean exito, T valor, String mensaje, String campoConError) {

    public static <T> ResultadoRolesPermisos<T> ok(T valor, String mensaje) {
        return new ResultadoRolesPermisos<>(true, valor, mensaje, null);
    }

    public static <T> ResultadoRolesPermisos<T> error(String mensaje) {
        return new ResultadoRolesPermisos<>(false, null, mensaje, null);
    }

    public static <T> ResultadoRolesPermisos<T> error(String mensaje, String campoConError) {
        return new ResultadoRolesPermisos<>(false, null, mensaje, campoConError);
    }
}

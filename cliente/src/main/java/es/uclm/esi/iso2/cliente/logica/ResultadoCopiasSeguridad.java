package es.uclm.esi.iso2.cliente.logica;

/**
 * Resultado de una operación de la pantalla de copias de seguridad (CU24).
 *
 * @param exito       {@code true} si la operación se ha hecho
 * @param valor       lo que devuelve la operación (solo si hay éxito)
 * @param mensaje     mensaje para el administrador, informativo o de error; puede estar vacío
 * @param sinConexion {@code true} si ha fallado por falta de conexión con el servidor
 * @param <T>         tipo del valor
 */
public record ResultadoCopiasSeguridad<T>(boolean exito, T valor, String mensaje, boolean sinConexion) {

    public static <T> ResultadoCopiasSeguridad<T> correcto(T valor, String mensaje) {
        return new ResultadoCopiasSeguridad<>(true, valor, mensaje, false);
    }

    public static <T> ResultadoCopiasSeguridad<T> error(String mensaje) {
        return new ResultadoCopiasSeguridad<>(false, null, mensaje, false);
    }

    public static <T> ResultadoCopiasSeguridad<T> sinConexion(String mensaje) {
        return new ResultadoCopiasSeguridad<>(false, null, mensaje, true);
    }
}

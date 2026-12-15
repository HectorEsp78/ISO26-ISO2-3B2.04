package es.uclm.esi.iso2.cliente.logica;

import java.util.Optional;

/**
 * Resultado de una operación de la pantalla de configuración (CU17).
 *
 * @param exito          {@code true} si la operación se ha hecho
 * @param valor          lo que devuelve la operación (solo si hay éxito)
 * @param mensaje        mensaje para el usuario, informativo o de error; puede estar vacío
 * @param campoConError  nombre del campo que hay que señalar (el del protocolo), o {@code null}
 * @param sinConexion    {@code true} si ha fallado por falta de conexión con el servidor
 * @param <T>            tipo del valor
 */
public record ResultadoConfiguracion<T>(boolean exito, T valor, String mensaje, String campoConError,
        boolean sinConexion) {

    public static <T> ResultadoConfiguracion<T> correcto(T valor, String mensaje) {
        return new ResultadoConfiguracion<>(true, valor, mensaje, null, false);
    }

    public static <T> ResultadoConfiguracion<T> error(String mensaje, String campoConError) {
        return new ResultadoConfiguracion<>(false, null, mensaje, campoConError, false);
    }

    public static <T> ResultadoConfiguracion<T> sinConexion(String mensaje) {
        return new ResultadoConfiguracion<>(false, null, mensaje, null, true);
    }

    public Optional<String> campo() {
        return Optional.ofNullable(campoConError);
    }
}

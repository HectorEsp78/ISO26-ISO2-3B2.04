package es.uclm.esi.iso2.cliente.logica;

import java.util.Optional;

/**
 * Resultado de una operación de la pantalla de notificaciones (CU02).
 *
 * @param exito          {@code true} si la operación se ha hecho
 * @param valor          lo que devuelve la operación (solo si hay éxito)
 * @param mensaje        mensaje para el usuario, informativo o de error; puede estar vacío
 * @param campoConError  nombre del campo que hay que señalar (el del protocolo), o {@code null}
 * @param sinConexion    {@code true} si ha fallado por falta de conexión con el servidor
 * @param <T>            tipo del valor
 */
public record ResultadoNotificaciones<T>(boolean exito, T valor, String mensaje, String campoConError,
        boolean sinConexion) {

    public static <T> ResultadoNotificaciones<T> correcto(T valor, String mensaje) {
        return new ResultadoNotificaciones<>(true, valor, mensaje, null, false);
    }

    public static <T> ResultadoNotificaciones<T> error(String mensaje, String campoConError) {
        return new ResultadoNotificaciones<>(false, null, mensaje, campoConError, false);
    }

    public static <T> ResultadoNotificaciones<T> sinConexion(String mensaje) {
        return new ResultadoNotificaciones<>(false, null, mensaje, null, true);
    }

    public Optional<String> campo() {
        return Optional.ofNullable(campoConError);
    }
}

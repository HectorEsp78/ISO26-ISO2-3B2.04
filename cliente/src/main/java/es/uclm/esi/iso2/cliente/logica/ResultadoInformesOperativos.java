package es.uclm.esi.iso2.cliente.logica;

import java.util.Optional;

/**
 * Resultado de una operación de la pantalla de informes operativos (CU16).
 *
 * @param exito          {@code true} si la operación se ha hecho
 * @param valor          lo que devuelve la operación (solo si hay éxito)
 * @param mensaje        mensaje para el usuario, informativo o de error; puede estar vacío
 * @param campoConError  nombre del campo que hay que señalar (el del protocolo), o {@code null}
 * @param sinConexion    {@code true} si ha fallado por falta de conexión con el servidor
 * @param <T>            tipo del valor
 */
public record ResultadoInformesOperativos<T>(boolean exito, T valor, String mensaje, String campoConError,
        boolean sinConexion) {

    public static <T> ResultadoInformesOperativos<T> correcto(T valor, String mensaje) {
        return new ResultadoInformesOperativos<>(true, valor, mensaje, null, false);
    }

    public static <T> ResultadoInformesOperativos<T> error(String mensaje, String campoConError) {
        return new ResultadoInformesOperativos<>(false, null, mensaje, campoConError, false);
    }

    public static <T> ResultadoInformesOperativos<T> sinConexion(String mensaje) {
        return new ResultadoInformesOperativos<>(false, null, mensaje, null, true);
    }

    public Optional<String> campo() {
        return Optional.ofNullable(campoConError);
    }
}

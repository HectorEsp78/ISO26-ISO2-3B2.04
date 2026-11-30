package es.uclm.esi.iso2.cliente.logica;

import java.util.List;

/**
 * Resultado de una operación de las pantallas de informes.
 *
 * @param <T>            tipo del valor devuelto (un informe, una lista, una imagen...)
 * @param exito          {@code true} si la operación se ha hecho
 * @param valor          valor resultante (solo si hay éxito)
 * @param mensaje        mensaje para el usuario, de éxito o de error
 * @param camposConError nombres de los campos del formulario que hay que señalar, tal como viajan
 *                       en el protocolo (por ejemplo {@code hallazgos}); vacío si no hay ninguno
 * @param sinConexion    {@code true} si ha fallado por falta de conexión con el servidor
 */
public record ResultadoInformes<T>(boolean exito, T valor, String mensaje, List<String> camposConError,
        boolean sinConexion) {

    public ResultadoInformes {
        camposConError = List.copyOf(camposConError);
    }

    public static <T> ResultadoInformes<T> correcto(T valor, String mensaje) {
        return new ResultadoInformes<>(true, valor, mensaje, List.of(), false);
    }

    public static <T> ResultadoInformes<T> error(String mensaje, List<String> camposConError) {
        return new ResultadoInformes<>(false, null, mensaje, camposConError, false);
    }

    public static <T> ResultadoInformes<T> sinConexion(String mensaje) {
        return new ResultadoInformes<>(false, null, mensaje, List.of(), true);
    }
}

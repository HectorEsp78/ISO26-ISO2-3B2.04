package es.uclm.esi.iso2.cliente.logica;

import java.util.List;

/**
 * Resultado de una operación de las pantallas de listas de espera (CU15).
 *
 * @param exito          {@code true} si la operación se ha realizado correctamente
 * @param valor          valor devuelto por la operación (solo si hay éxito)
 * @param mensaje        mensaje para el usuario, de éxito o de error
 * @param camposConError campos del formulario que hay que señalar (vacío si no hay ninguno)
 * @param <T>            tipo del valor
 */
public record ResultadoListaEspera<T>(boolean exito, T valor, String mensaje, List<String> camposConError) {

    public ResultadoListaEspera {
        camposConError = List.copyOf(camposConError);
    }

    public static <T> ResultadoListaEspera<T> correcto(T valor, String mensaje) {
        return new ResultadoListaEspera<>(true, valor, mensaje, List.of());
    }

    public static <T> ResultadoListaEspera<T> error(String mensaje, List<String> camposConError) {
        return new ResultadoListaEspera<>(false, null, mensaje, camposConError);
    }
}

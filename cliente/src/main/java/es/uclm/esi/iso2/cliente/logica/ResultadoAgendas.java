package es.uclm.esi.iso2.cliente.logica;

import java.util.List;

/**
 * Resultado de una operación de las pantallas de agendas (CU14). Es como {@link ResultadoCitas} de
 * CU13: el valor puede ser una agenda, una lista de agendas o los recursos, y los campos con error
 * se indican por su nombre (los de {@link GestorAgendasCliente}).
 *
 * @param exito          {@code true} si la operación se ha hecho
 * @param valor          lo que devuelve la operación (solo si hay éxito)
 * @param mensaje        mensaje para el usuario, de éxito o de error
 * @param camposConError campos del formulario que hay que señalar (vacío si no hay ninguno)
 * @param <T>            tipo del valor
 */
public record ResultadoAgendas<T>(boolean exito, T valor, String mensaje, List<String> camposConError) {

    public ResultadoAgendas {
        camposConError = List.copyOf(camposConError);
    }

    public static <T> ResultadoAgendas<T> correcto(T valor, String mensaje) {
        return new ResultadoAgendas<>(true, valor, mensaje, List.of());
    }

    public static <T> ResultadoAgendas<T> error(String mensaje, List<String> camposConError) {
        return new ResultadoAgendas<>(false, null, mensaje, camposConError);
    }
}

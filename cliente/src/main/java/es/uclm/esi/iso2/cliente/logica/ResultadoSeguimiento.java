package es.uclm.esi.iso2.cliente.logica;

/**
 * Resultado uniforme de las operaciones del cliente para CU07.
 */
public record ResultadoSeguimiento<T>(
        boolean exito,
        T valor,
        String mensaje,
        String campoConError) {

    public static <T> ResultadoSeguimiento<T> correcto(T valor, String mensaje) {
        return new ResultadoSeguimiento<>(true, valor, mensaje, null);
    }

    public static <T> ResultadoSeguimiento<T> error(String mensaje, String campoConError) {
        return new ResultadoSeguimiento<>(false, null, mensaje, campoConError);
    }
}

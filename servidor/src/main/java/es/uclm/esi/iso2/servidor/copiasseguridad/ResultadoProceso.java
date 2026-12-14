package es.uclm.esi.iso2.servidor.copiasseguridad;

/**
 * Resultado de ejecutar un proceso externo con {@link IEjecutorProcesos}.
 *
 * @param codigoSalida código de salida del proceso (-1 si se ha detenido antes de terminar)
 * @param errores      lo que el proceso ha escrito en su salida de error, como mucho
 *                     {@link EjecutorProcesos#MAXIMO_ERRORES} caracteres
 * @param agotado      {@code true} si no ha terminado en el tiempo máximo y se ha detenido
 */
public record ResultadoProceso(int codigoSalida, String errores, boolean agotado) {
}

package es.uclm.esi.iso2.comun.dominio;

/**
 * Resultado de probar la conexión con un sistema externo (CU20, DEC-154).
 *
 * @param sistema el sistema ya actualizado con el estado y la fecha de la prueba
 * @param mensaje lo que ha respondido el sistema externo, o por qué ha fallado
 */
public record PruebaConexion(SistemaExterno sistema, String mensaje) {

    /** {@code true} si el sistema externo ha respondido bien. */
    public boolean correcta() {
        return sistema.estadoConexion() == EstadoConexion.CORRECTA;
    }
}

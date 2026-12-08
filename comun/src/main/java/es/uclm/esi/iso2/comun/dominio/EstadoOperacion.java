package es.uclm.esi.iso2.comun.dominio;

/**
 * Estado de una operación guardada por CU22 (DEC-110).
 *
 * <p>La caducidad no es un estado: una operación {@link #EN_CURSO} cuya fecha de caducidad ya ha
 * pasado se trata como caducada sin cambiar su estado.</p>
 */
public enum EstadoOperacion {
    /** Guardada y pendiente: se puede recuperar, seguir editando, confirmar o descartar. */
    EN_CURSO,
    /** Se confirmó y la operación real se aplicó. Es un estado final. */
    CONFIRMADA,
    /** Se descartó sin aplicar nada. Es un estado final. */
    DESCARTADA
}

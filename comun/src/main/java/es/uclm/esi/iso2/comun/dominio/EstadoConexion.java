package es.uclm.esi.iso2.comun.dominio;

/** Resultado de la última prueba de conexión con un sistema externo (CU20, DEC-153). */
public enum EstadoConexion {
    /** Nunca se ha probado, o se cambió el tipo o la dirección después de la última prueba. */
    SIN_PROBAR,
    /** El sistema externo respondió en la última prueba. */
    CORRECTA,
    /** El sistema externo no respondió o respondió con un error en la última prueba. */
    FALLIDA
}

package es.uclm.esi.iso2.comun.dominio;

/**
 * Enum que representa el estado de una revisión de seguimiento (CU05).
 * Estos valores son consistentes con la semántica de DEC-145.
 */
public enum EstadoRevisionSeguimiento {
    NO_GENERADA,
    SIN_CITA,
    PENDIENTE_DE_CITA,
    CON_CITA,
    FINALIZADO
}
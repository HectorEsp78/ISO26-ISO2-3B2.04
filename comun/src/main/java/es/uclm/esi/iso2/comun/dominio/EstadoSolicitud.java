package es.uclm.esi.iso2.comun.dominio;

/**
 * Estado de una solicitud de prueba diagnóstica (CU06, DEC-081 y DEC-087).
 *
 * <p>CU06 solo crea solicitudes {@link #PENDIENTE_DE_CITAR}; los demás estados los usan CU08,
 * CU10, CU13 y CU15, por eso se incluyen ya para no modificar la misma clase en ramas
 * distintas.</p>
 */
public enum EstadoSolicitud {
    /** Creada por CU06, pendiente de que CU13 o CU15 le asignen una cita. */
    PENDIENTE_DE_CITAR,
    /** Tiene una cita asignada y guarda su identificador. */
    CITADA,
    /** CU10 ha registrado la realización de la prueba. Estado final. */
    REALIZADA,
    /** Se ha cancelado la solicitud. Estado final. */
    CANCELADA
}

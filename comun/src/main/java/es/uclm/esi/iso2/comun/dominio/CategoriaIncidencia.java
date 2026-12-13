package es.uclm.esi.iso2.comun.dominio;

/**
 * Sobre qué trata una incidencia que registra el paciente (CU04, DEC-137). No es el
 * {@link TipoIncidencia} de CU10, que son las incidencias técnicas que anota el médico al hacer una
 * prueba.
 */
public enum CategoriaIncidencia {
    /** El trato recibido del personal. */
    ATENCION,
    /** El tiempo de espera hasta que se hizo la prueba. */
    ESPERA,
    /** Las instalaciones o el equipamiento. */
    INSTALACIONES,
    /** Gestiones administrativas: citas, documentos, información recibida. */
    ADMINISTRATIVA,
    /** Cualquier otra cosa. */
    OTRA
}

package es.uclm.esi.iso2.comun.dominio;

/**
 * Estado de una notificación (DEC-103). Nace {@code PENDIENTE}; pasa a {@code ENVIADA} cuando el
 * servicio de notificaciones la acepta y a {@code LEIDA} cuando el paciente la abre.
 */
public enum EstadoNotificacion {
    PENDIENTE,
    ENVIADA,
    LEIDA
}

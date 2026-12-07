package es.uclm.esi.iso2.comun.dominio;

/**
 * Tipos de notificación que envía CU02 (RN-02, DEC-103). Los tres tienen los mismos datos y solo
 * cambia el texto, que genera el servidor con una plantilla.
 */
public enum TipoNotificacion {
    /** CU09: un informe del paciente ha quedado finalizado. */
    INFORME_DISPONIBLE,
    /** Una cita del paciente empieza en las próximas 24 horas. */
    RECORDATORIO_CITA,
    /** Preparación que debe seguir el paciente antes de la prueba (con 48 horas de antelación). */
    PREPARACION_PRUEBA
}

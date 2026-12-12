package es.uclm.esi.iso2.servidor.notificaciones;

import es.uclm.esi.iso2.comun.dominio.Notificacion;

/**
 * Servicio de Notificaciones, actor secundario de CU02 (DEC-104). Hoy es {@link CanalNotificacionSimulado};
 * un servicio real (correo, SMS de CU20) será otra implementación sin tocar {@link NotificacionService}.
 */
@FunctionalInterface
public interface ICanalNotificacion {

    /**
     * Envía la notificación al paciente.
     *
     * @throws RuntimeException si el servicio no la acepta (se reintentará, RN-06)
     */
    void enviar(Notificacion notificacion);
}

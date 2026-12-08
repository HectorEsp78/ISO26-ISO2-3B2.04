package es.uclm.esi.iso2.servidor.notificaciones;

import es.uclm.esi.iso2.comun.dominio.Notificacion;

/** Versión simulada del Servicio de Notificaciones: solo lo registra en el log (RN-10, DEC-104). */
public final class CanalNotificacionSimulado implements ICanalNotificacion {

    private static final System.Logger LOG = System.getLogger(CanalNotificacionSimulado.class.getName());

    @Override
    public void enviar(Notificacion notificacion) {
        LOG.log(System.Logger.Level.INFO, "Notificación simulada {0} ({1}) para el paciente {2}: {3}",
                notificacion.id(), notificacion.tipo(), notificacion.dniPaciente(), notificacion.asunto());
    }
}

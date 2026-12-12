package es.uclm.esi.iso2.servidor.notificaciones;

import es.uclm.esi.iso2.comun.dominio.Notificacion;

import java.util.List;

/**
 * Operaciones de CU02 que usan la red y el planificador (DEC-104). El aviso de informe de CU09 va
 * por {@code INotificador}, que no cambia. Los errores se lanzan como {@link NotificacionException}.
 */
public interface INotificacionService {

    /** Flujo 6.4: notificaciones del paciente, de la más reciente a la más antigua (vacía si no tiene). */
    List<Notificacion> listarNotificaciones(String dni);

    /**
     * Flujo 6.4: devuelve la notificación y, si no lo estaba, la pasa a {@code LEIDA} con su fecha (RN-07).
     *
     * @throws NotificacionException con {@code NOTIFICACION_NO_ENCONTRADA} si no existe o es de otro
     *                               paciente (no se dice cuál de las dos)
     */
    Notificacion abrirNotificacion(String dni, long id);

    /**
     * Flujos 6.2 y 6.3: genera los avisos de las citas próximas (RN-04 y RN-05), envía los nuevos y
     * reintenta los pendientes. No lanza excepciones: cada fallo se registra.
     *
     * @return cuántas notificaciones se han enviado en esta revisión
     */
    int revisarAvisos();
}

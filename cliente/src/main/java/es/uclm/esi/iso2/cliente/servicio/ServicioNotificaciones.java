package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.Notificacion;
import java.util.List;

/**
 * Operaciones de CU02 que el cliente pide al servidor (DEC-104 y DEC-106). Llevan el DNI/NIE del
 * paciente (identificación provisional hasta CU23, DEC-107) y lanzan {@link ExcepcionNotificaciones}
 * si el servidor las rechaza o no se puede contactar con él.
 */
public interface ServicioNotificaciones {

    /** Flujo 6.4: notificaciones del paciente, de la más reciente a la más antigua. */
    List<Notificacion> listar(String dni);

    /** Flujo 6.4: abre una notificación propia; el servidor la marca como {@code LEIDA}. */
    Notificacion abrir(String dni, long idNotificacion);
}

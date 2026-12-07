package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloNotificaciones;
import es.uclm.esi.iso2.servidor.notificaciones.INotificacionService;
import es.uclm.esi.iso2.servidor.notificaciones.NotificacionException;

import java.util.List;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo de CU02 (DEC-106): convierten los campos recibidos en llamadas a
 * {@link INotificacionService} y su resultado en la línea de respuesta. Aquí solo se comprueba el
 * formato de los campos; las reglas las aplica el servicio.
 */
public final class OperacionesNotificaciones {

    private OperacionesNotificaciones() {
    }

    /** Registra en el manejador las operaciones de notificaciones. */
    public static void registrar(ManejadorPeticiones manejador, INotificacionService servicio) {
        manejador.registrar(ProtocoloNotificaciones.LISTAR_NOTIFICACIONES, a -> responder(1, a,
                () -> ProtocoloNotificaciones.respuestaListado(servicio.listarNotificaciones(a.get(0)))));

        manejador.registrar(ProtocoloNotificaciones.ABRIR_NOTIFICACION, a -> responder(2, a,
                () -> ProtocoloNotificaciones.respuestaNotificacion(
                        servicio.abrirNotificacion(a.get(0), id(a.get(1))))));
    }

    /**
     * Comprueba el número de argumentos, ejecuta la operación y convierte una
     * {@link NotificacionException} en {@code ERROR;<código>[;<detalle>]}.
     *
     * @throws IllegalArgumentException si el número de argumentos no es el esperado (el manejador
     *                                  responde {@code PETICION_NO_VALIDA})
     */
    private static String responder(int argumentos, List<String> a, Supplier<String> operacion) {
        if (a.size() != argumentos) {
            throw new IllegalArgumentException("Se esperaban " + argumentos + " argumentos y hay " + a.size());
        }
        try {
            return operacion.get();
        } catch (NotificacionException e) {
            return Protocolo.respuestaErrorConDetalle(e.codigo(), e.detalle());
        }
    }

    private static long id(String texto) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            throw new NotificacionException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloNotificaciones.CAMPO_ID);
        }
        try {
            return Long.parseLong(limpio);
        } catch (NumberFormatException e) {
            throw new NotificacionException(CodigoError.CAMPO_NO_VALIDO, ProtocoloNotificaciones.CAMPO_ID);
        }
    }
}

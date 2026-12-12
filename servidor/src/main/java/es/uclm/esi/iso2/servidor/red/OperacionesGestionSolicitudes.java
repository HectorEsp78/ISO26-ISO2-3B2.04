package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloGestionSolicitudes;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;
import es.uclm.esi.iso2.servidor.gestionsolicitudes.IGestionSolicitudesService;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;

import java.util.List;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo de CU08 (DEC-124): convierten los campos recibidos en llamadas a
 * {@link IGestionSolicitudesService} y su resultado en la línea de respuesta.
 *
 * <p>La búsqueda de solicitudes es {@code BUSCAR_SOLICITUDES}, que ya registra CU06 en
 * {@link OperacionesSolicitudes}. Aquí solo se comprueba el formato; las reglas las decide el
 * servicio.</p>
 */
public final class OperacionesGestionSolicitudes {

    /** Argumentos de las dos operaciones: {@code idMedico;idSolicitud}. */
    private static final int ARGUMENTOS = ProtocoloGestionSolicitudes.CAMPOS_PETICION - 1;

    private OperacionesGestionSolicitudes() {
    }

    /** Registra en el manejador las operaciones de CU08. */
    public static void registrar(ManejadorPeticiones manejador, IGestionSolicitudesService servicio) {
        manejador.registrar(ProtocoloGestionSolicitudes.OBTENER_DETALLE_SOLICITUD, a -> responder(a,
                () -> ProtocoloGestionSolicitudes.respuestaDetalle(servicio.obtenerDetalle(a.get(0), id(a.get(1))))));

        manejador.registrar(ProtocoloGestionSolicitudes.CANCELAR_SOLICITUD, a -> responder(a,
                () -> ProtocoloSolicitudes.respuestaOk(servicio.cancelarSolicitud(a.get(0), id(a.get(1))))));
    }

    /**
     * Comprueba el número de argumentos, ejecuta la operación y convierte una
     * {@link SolicitudException} en {@code ERROR;<código>;<detalle>}.
     *
     * @throws IllegalArgumentException si el número de argumentos no es el esperado (el manejador
     *                                  responde {@code PETICION_NO_VALIDA})
     */
    private static String responder(List<String> a, Supplier<String> operacion) {
        if (a.size() != ARGUMENTOS) {
            throw new IllegalArgumentException("Se esperaban " + ARGUMENTOS + " argumentos y hay " + a.size());
        }
        try {
            return operacion.get();
        } catch (SolicitudException e) {
            return ProtocoloSolicitudes.respuestaError(e.codigo(), e.detalle());
        }
    }

    /** Identificador de la solicitud: vacío → {@code CAMPO_OBLIGATORIO}; mal formado → {@code CAMPO_NO_VALIDO}. */
    private static long id(String texto) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            throw new SolicitudException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_ID);
        }
        try {
            return Long.parseLong(limpio);
        } catch (NumberFormatException e) {
            throw new SolicitudException(CodigoError.CAMPO_NO_VALIDO, ProtocoloSolicitudes.CAMPO_ID);
        }
    }
}

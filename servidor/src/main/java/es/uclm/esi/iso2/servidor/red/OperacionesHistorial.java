package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;
import es.uclm.esi.iso2.servidor.historial.HistorialException;
import es.uclm.esi.iso2.servidor.historial.IHistorialService;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo de CU03 (DEC-101): convierten los campos recibidos en llamadas a
 * {@link IHistorialService} y su resultado en la línea de respuesta.
 *
 * <p>Aquí solo se comprueba el formato de los campos; las reglas las aplica el servicio.</p>
 */
public final class OperacionesHistorial {

    private OperacionesHistorial() {
    }

    /** Registra en el manejador las operaciones del historial. */
    public static void registrar(ManejadorPeticiones manejador, IHistorialService servicio) {
        manejador.registrar(ProtocoloHistorial.CONSULTAR_HISTORIAL, a -> responder(3, a,
                () -> ProtocoloHistorial.respuestaHistorial(servicio.consultarHistorial(a.get(0),
                        fecha(a.get(1), ProtocoloHistorial.CAMPO_DESDE),
                        fecha(a.get(2), ProtocoloHistorial.CAMPO_HASTA)))));

        manejador.registrar(ProtocoloHistorial.OBTENER_PRUEBA_HISTORIAL, a -> responder(2, a,
                () -> ProtocoloHistorial.respuestaDetalle(servicio.consultarPrueba(a.get(0), idPrueba(a.get(1))))));
    }

    /**
     * Comprueba el número de argumentos, ejecuta la operación y convierte una
     * {@link HistorialException} en {@code ERROR;<código>[;<detalle>]}.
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
        } catch (HistorialException e) {
            return Protocolo.respuestaErrorConDetalle(e.codigo(), e.detalle());
        }
    }

    /** Campo vacío → {@code null}; mal formado → {@code CAMPO_NO_VALIDO} con el nombre del campo. */
    private static LocalDate fecha(String texto, String campo) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(limpio);
        } catch (DateTimeParseException e) {
            throw new HistorialException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }

    private static long idPrueba(String texto) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            throw new HistorialException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloHistorial.CAMPO_ID_PRUEBA);
        }
        try {
            return Long.parseLong(limpio);
        } catch (NumberFormatException e) {
            throw new HistorialException(CodigoError.CAMPO_NO_VALIDO, ProtocoloHistorial.CAMPO_ID_PRUEBA);
        }
    }
}

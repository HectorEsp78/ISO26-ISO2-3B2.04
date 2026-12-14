package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;
import es.uclm.esi.iso2.servidor.estadisticas.EstadisticasException;
import es.uclm.esi.iso2.servidor.estadisticas.IEstadisticasService;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo de CU11 (DEC-131): convierten los campos recibidos en llamadas a
 * {@link IEstadisticasService} y su resultado en la línea de respuesta.
 *
 * <p>Aquí solo se comprueba el formato de los campos; las reglas las aplica el servicio.</p>
 */
public final class OperacionesEstadisticas {

    private OperacionesEstadisticas() {
    }

    /** Registra en el manejador las operaciones de las estadísticas del médico. */
    public static void registrar(ManejadorPeticiones manejador, IEstadisticasService servicio) {
        manejador.registrar(ProtocoloEstadisticas.ESTADISTICAS_SOLICITUDES, a -> responder(a,
                () -> ProtocoloEstadisticas.respuestaSolicitudes(
                        servicio.solicitudes(a.get(0), desde(a), hasta(a), tipoPrueba(a)))));

        manejador.registrar(ProtocoloEstadisticas.ESTADISTICAS_ESPERAS, a -> responder(a,
                () -> ProtocoloEstadisticas.respuestaEsperas(
                        servicio.esperas(a.get(0), desde(a), hasta(a), tipoPrueba(a)))));

        manejador.registrar(ProtocoloEstadisticas.ESTADISTICAS_RECURSOS, a -> responder(a,
                () -> ProtocoloEstadisticas.respuestaRecursos(
                        servicio.recursos(a.get(0), desde(a), hasta(a), tipoPrueba(a)))));
    }

    /**
     * Comprueba el número de argumentos, ejecuta la operación y convierte una
     * {@link EstadisticasException} en {@code ERROR;<código>;<campo>}.
     *
     * @throws IllegalArgumentException si el número de argumentos no es el esperado (el manejador
     *                                  responde {@code PETICION_NO_VALIDA})
     */
    private static String responder(List<String> a, Supplier<String> operacion) {
        if (a.size() != ProtocoloEstadisticas.ARGUMENTOS) {
            throw new IllegalArgumentException(
                    "Se esperaban " + ProtocoloEstadisticas.ARGUMENTOS + " argumentos y hay " + a.size());
        }
        try {
            return operacion.get();
        } catch (EstadisticasException e) {
            return Protocolo.respuestaErrorConDetalle(e.codigo(), e.detalle());
        }
    }

    private static LocalDate desde(List<String> a) {
        return fecha(a.get(1), ProtocoloEstadisticas.CAMPO_DESDE);
    }

    private static LocalDate hasta(List<String> a) {
        return fecha(a.get(2), ProtocoloEstadisticas.CAMPO_HASTA);
    }

    /** Campo vacío → {@code null}; mal formado → {@code CAMPO_NO_VALIDO} con el nombre del campo. */
    static LocalDate fecha(String texto, String campo) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(limpio);
        } catch (DateTimeParseException e) {
            throw new EstadisticasException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }

    /** Campo vacío → {@code null} (no restringe); si no es un número → {@code CAMPO_NO_VALIDO}. */
    private static Integer tipoPrueba(List<String> a) {
        return tipoPrueba(a.get(3));
    }

    /** Tipo de prueba de una petición; vacío = todos. Lo reutiliza CU21. */
    static Integer tipoPrueba(String texto) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(limpio);
        } catch (NumberFormatException e) {
            throw new EstadisticasException(CodigoError.CAMPO_NO_VALIDO, ProtocoloEstadisticas.CAMPO_TIPO_PRUEBA);
        }
    }
}

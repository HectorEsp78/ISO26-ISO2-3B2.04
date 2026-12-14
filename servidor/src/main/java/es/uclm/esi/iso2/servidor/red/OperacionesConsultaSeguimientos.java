package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConsultaSeguimientos;
import es.uclm.esi.iso2.servidor.seguimientos.ConsultaSeguimientosException;
import es.uclm.esi.iso2.servidor.seguimientos.IConsultaSeguimientosService;

import java.util.List;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo de CU05 (DEC-144): convierten los campos recibidos en llamadas a
 * {@link IConsultaSeguimientosService} y su resultado en la línea de respuesta.
 *
 * <p>Aquí solo se comprueba el formato de los campos; las reglas las aplica el servicio.</p>
 */
public final class OperacionesConsultaSeguimientos {

    private OperacionesConsultaSeguimientos() {
    }

    /** Registra en el manejador las operaciones de consulta de seguimientos. */
    public static void registrar(ManejadorPeticiones manejador, IConsultaSeguimientosService servicio) {
        manejador.registrar(ProtocoloConsultaSeguimientos.CONSULTAR_SEGUIMIENTOS_PACIENTE,
                a -> responder(1, a, () -> ProtocoloConsultaSeguimientos.respuestaListado(
                        servicio.listar(a.get(0)))));

        manejador.registrar(ProtocoloConsultaSeguimientos.OBTENER_SEGUIMIENTO_PACIENTE,
                a -> responder(2, a, () -> ProtocoloConsultaSeguimientos.respuestaDetalle(
                        servicio.obtener(a.get(0), idSeguimiento(a.get(1))))));
    }

    /**
     * Comprueba el número de argumentos, ejecuta la operación y convierte una
     * {@link ConsultaSeguimientosException} en {@code ERROR;<código>[;<detalle>]}.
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
        } catch (ConsultaSeguimientosException e) {
            return Protocolo.respuestaErrorConDetalle(e.codigo(), e.detalle());
        }
    }

    private static long idSeguimiento(String texto) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            throw new ConsultaSeguimientosException(CodigoError.CAMPO_OBLIGATORIO,
                    ProtocoloConsultaSeguimientos.CAMPO_ID_SEGUIMIENTO);
        }
        try {
            return Long.parseLong(limpio);
        } catch (NumberFormatException e) {
            throw new ConsultaSeguimientosException(CodigoError.CAMPO_NO_VALIDO,
                    ProtocoloConsultaSeguimientos.CAMPO_ID_SEGUIMIENTO);
        }
    }
}

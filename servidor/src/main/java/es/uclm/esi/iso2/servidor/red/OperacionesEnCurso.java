package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOperaciones;
import es.uclm.esi.iso2.servidor.operaciones.IOperacionEnCursoService;
import es.uclm.esi.iso2.servidor.operaciones.OperacionEnCursoException;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo de CU22 (DEC-114): convierten los campos recibidos en llamadas a
 * {@link IOperacionEnCursoService} y su resultado en la línea de respuesta. Aquí solo se comprueba el
 * formato de los campos; las reglas las aplica el servicio.
 */
public final class OperacionesEnCurso {

    private OperacionesEnCurso() {
    }

    /** Registra en el manejador las operaciones de operaciones en curso. */
    public static void registrar(ManejadorPeticiones manejador, IOperacionEnCursoService servicio) {
        // GUARDAR_OPERACION;idUsuario;id;tipo;n;campo;valor…  (n y los pares los comprueba datosDesdeCampos)
        manejador.registrar(ProtocoloOperaciones.GUARDAR_OPERACION, a -> {
            if (a.size() < 4) {
                throw new IllegalArgumentException("Faltan argumentos: " + a.size());
            }
            Map<String, String> datos = ProtocoloOperaciones.datosDesdeCampos(a, 3);
            return ejecutar(() -> ProtocoloOperaciones.respuestaOk(
                    servicio.guardar(a.get(0), idOpcional(a.get(1)), a.get(2), datos)));
        });

        manejador.registrar(ProtocoloOperaciones.RECUPERAR_OPERACION, a -> responder(2, a,
                () -> ProtocoloOperaciones.respuestaOk(servicio.recuperar(a.get(0), id(a.get(1))))));

        manejador.registrar(ProtocoloOperaciones.LISTAR_OPERACIONES, a -> responder(2, a,
                () -> ProtocoloOperaciones.respuestaLista(servicio.listar(a.get(0), a.get(1)))));

        manejador.registrar(ProtocoloOperaciones.CONFIRMAR_OPERACION, a -> responder(2, a,
                () -> ProtocoloOperaciones.respuestaOk(servicio.confirmar(a.get(0), id(a.get(1))))));

        manejador.registrar(ProtocoloOperaciones.DESCARTAR_OPERACION, a -> responder(2, a,
                () -> ProtocoloOperaciones.respuestaOk(servicio.descartar(a.get(0), id(a.get(1))))));
    }

    /**
     * Comprueba el número de argumentos, ejecuta la operación y convierte una
     * {@link OperacionEnCursoException} en {@code ERROR;<código>[;<detalle>]}.
     *
     * @throws IllegalArgumentException si el número de argumentos no es el esperado (el manejador
     *                                  responde {@code PETICION_NO_VALIDA})
     */
    private static String responder(int argumentos, List<String> a, Supplier<String> operacion) {
        if (a.size() != argumentos) {
            throw new IllegalArgumentException("Se esperaban " + argumentos + " argumentos y hay " + a.size());
        }
        return ejecutar(operacion);
    }

    private static String ejecutar(Supplier<String> operacion) {
        try {
            return operacion.get();
        } catch (OperacionEnCursoException e) {
            return Protocolo.respuestaErrorConDetalle(e.codigo(), e.detalle());
        }
    }

    /** Identificador vacío = operación nueva. */
    private static Long idOpcional(String texto) {
        return texto.isBlank() ? null : id(texto);
    }

    private static long id(String texto) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            throw new OperacionEnCursoException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloOperaciones.CAMPO_ID);
        }
        try {
            return Long.parseLong(limpio);
        } catch (NumberFormatException e) {
            throw new OperacionEnCursoException(CodigoError.CAMPO_NO_VALIDO, ProtocoloOperaciones.CAMPO_ID);
        }
    }
}

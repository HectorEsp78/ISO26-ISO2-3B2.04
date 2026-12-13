package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOpinion;
import es.uclm.esi.iso2.servidor.opiniones.IOpinionService;
import es.uclm.esi.iso2.servidor.opiniones.OpinionException;

import java.util.List;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo de CU04 (DEC-140): convierten los campos recibidos en llamadas a
 * {@link IOpinionService} y su resultado en la línea de respuesta.
 *
 * <p>Aquí solo se comprueba el formato de los números y de la categoría; el resto de validaciones y
 * las reglas las aplica el servicio.</p>
 */
public final class OperacionesOpinion {

    private OperacionesOpinion() {
    }

    /** Registra en el manejador las operaciones de incidencias y encuestas. */
    public static void registrar(ManejadorPeticiones manejador, IOpinionService servicio) {
        manejador.registrar(ProtocoloOpinion.LISTAR_PRUEBAS_VALORABLES, a -> responder(1, a,
                () -> ProtocoloOpinion.respuestaPruebas(servicio.listarPruebasValorables(a.get(0)))));

        manejador.registrar(ProtocoloOpinion.REGISTRAR_INCIDENCIA, a -> responder(4, a,
                () -> ProtocoloOpinion.respuestaIncidencia(servicio.registrarIncidencia(a.get(0),
                        categoria(a.get(1)), idPruebaOpcional(a.get(2)), a.get(3)))));

        manejador.registrar(ProtocoloOpinion.REGISTRAR_ENCUESTA, a -> responder(6, a,
                () -> ProtocoloOpinion.respuestaEncuesta(servicio.registrarEncuesta(a.get(0),
                        idPrueba(a.get(1)), numero(a.get(2), ProtocoloOpinion.CAMPO_TRATO),
                        numero(a.get(3), ProtocoloOpinion.CAMPO_ESPERA),
                        numero(a.get(4), ProtocoloOpinion.CAMPO_INSTALACIONES), a.get(5)))));
    }

    /**
     * Comprueba el número de argumentos, ejecuta la operación y convierte una
     * {@link OpinionException} en {@code ERROR;<código>[;<detalle>]}.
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
        } catch (OpinionException e) {
            return Protocolo.respuestaErrorConDetalle(e.codigo(), e.detalle());
        }
    }

    /** Vacío → {@code null} (el servicio responde {@code CAMPO_OBLIGATORIO}); desconocida → {@code CAMPO_NO_VALIDO}. */
    private static CategoriaIncidencia categoria(String texto) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return CategoriaIncidencia.valueOf(limpio);
        } catch (IllegalArgumentException e) {
            throw new OpinionException(CodigoError.CAMPO_NO_VALIDO, ProtocoloOpinion.CAMPO_CATEGORIA);
        }
    }

    /** Vacío → {@code null}: la incidencia no se refiere a ninguna prueba. */
    private static Long idPruebaOpcional(String texto) {
        return texto.strip().isEmpty() ? null : idPrueba(texto);
    }

    private static long idPrueba(String texto) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            throw new OpinionException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloOpinion.CAMPO_ID_PRUEBA);
        }
        try {
            return Long.parseLong(limpio);
        } catch (NumberFormatException e) {
            throw new OpinionException(CodigoError.CAMPO_NO_VALIDO, ProtocoloOpinion.CAMPO_ID_PRUEBA);
        }
    }

    /** Vacío → {@code null} (el servicio responde {@code CAMPO_OBLIGATORIO}); no numérico → {@code CAMPO_NO_VALIDO}. */
    private static Integer numero(String texto, String campo) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(limpio);
        } catch (NumberFormatException e) {
            throw new OpinionException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }
}

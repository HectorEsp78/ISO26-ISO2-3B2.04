package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;
import es.uclm.esi.iso2.servidor.integracion.IIntegracionService;
import es.uclm.esi.iso2.servidor.integracion.IntegracionException;

import java.util.List;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo de CU20 (DEC-156): convierten los campos recibidos en llamadas a
 * {@link IIntegracionService} y su resultado en la línea de respuesta.
 *
 * <p>Aquí solo se comprueba el formato de los números, los booleanos y el tipo; el resto de
 * validaciones y las reglas las aplica el servicio.</p>
 */
public final class OperacionesIntegracion {

    private OperacionesIntegracion() {
    }

    /** Registra en el manejador las cinco operaciones de los sistemas externos. */
    public static void registrar(ManejadorPeticiones manejador, IIntegracionService servicio) {
        manejador.registrar(ProtocoloIntegracion.LISTAR_SISTEMAS_EXTERNOS, a -> responder(0, a,
                () -> ProtocoloIntegracion.respuestaSistemas(servicio.listarSistemas())));

        manejador.registrar(ProtocoloIntegracion.CREAR_SISTEMA_EXTERNO, a -> responder(3, a,
                () -> ProtocoloIntegracion.respuestaSistema(servicio.crearSistema(a.get(0), tipo(a.get(1)),
                        a.get(2)))));

        manejador.registrar(ProtocoloIntegracion.MODIFICAR_SISTEMA_EXTERNO, a -> responder(4, a,
                () -> ProtocoloIntegracion.respuestaSistema(servicio.modificarSistema(
                        entero(a.get(0), ProtocoloIntegracion.CAMPO_ID), a.get(1), tipo(a.get(2)), a.get(3)))));

        manejador.registrar(ProtocoloIntegracion.CAMBIAR_ESTADO_SISTEMA_EXTERNO, a -> responder(2, a,
                () -> ProtocoloIntegracion.respuestaSistema(servicio.cambiarEstado(
                        entero(a.get(0), ProtocoloIntegracion.CAMPO_ID),
                        booleano(a.get(1), ProtocoloIntegracion.CAMPO_ACTIVO)))));

        manejador.registrar(ProtocoloIntegracion.PROBAR_CONEXION_SISTEMA_EXTERNO, a -> responder(1, a,
                () -> ProtocoloIntegracion.respuestaPrueba(servicio.probarConexion(
                        entero(a.get(0), ProtocoloIntegracion.CAMPO_ID)))));
    }

    /**
     * Comprueba el número de argumentos, ejecuta la operación y convierte una
     * {@link IntegracionException} en {@code ERROR;<código>[;<detalle>]}.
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
        } catch (IntegracionException e) {
            return Protocolo.respuestaErrorConDetalle(e.codigo(), e.detalle());
        }
    }

    /** Vacío → {@code null} (el servicio responde {@code CAMPO_OBLIGATORIO}); no numérico → {@code CAMPO_NO_VALIDO}. */
    private static Integer entero(String texto, String campo) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(limpio);
        } catch (NumberFormatException e) {
            throw new IntegracionException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }

    /** Vacío → {@code null} (el servicio responde {@code CAMPO_OBLIGATORIO}); desconocido → {@code CAMPO_NO_VALIDO}. */
    private static TipoSistemaExterno tipo(String texto) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return ProtocoloIntegracion.tipoDesdeTexto(limpio);
        } catch (IllegalArgumentException e) {
            throw new IntegracionException(CodigoError.CAMPO_NO_VALIDO, ProtocoloIntegracion.CAMPO_TIPO);
        }
    }

    /** {@code true} o {@code false}; vacío → {@code CAMPO_OBLIGATORIO}, otra cosa → {@code CAMPO_NO_VALIDO}. */
    private static boolean booleano(String texto, String campo) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            throw new IntegracionException(CodigoError.CAMPO_OBLIGATORIO, campo);
        }
        if ("true".equals(limpio)) {
            return true;
        }
        if ("false".equals(limpio)) {
            return false;
        }
        throw new IntegracionException(CodigoError.CAMPO_NO_VALIDO, campo);
    }
}

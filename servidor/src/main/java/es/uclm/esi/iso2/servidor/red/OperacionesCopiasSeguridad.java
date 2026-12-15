package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCopiasSeguridad;
import es.uclm.esi.iso2.servidor.copiasseguridad.CopiaSeguridadException;
import es.uclm.esi.iso2.servidor.copiasseguridad.ICopiaSeguridadService;

import java.util.List;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo de CU24 (DEC-167): {@code CREAR_COPIA_SEGURIDAD} y
 * {@code LISTAR_COPIAS_SEGURIDAD}, sin argumentos. Al cliente solo le llegan el nombre, la fecha y el
 * tamaño de cada copia, nunca la carpeta del servidor (RN-08).
 */
public final class OperacionesCopiasSeguridad {

    private OperacionesCopiasSeguridad() {
    }

    /** Registra en el manejador las dos operaciones de las copias de seguridad. */
    public static void registrar(ManejadorPeticiones manejador, ICopiaSeguridadService servicio) {
        manejador.registrar(ProtocoloCopiasSeguridad.CREAR_COPIA_SEGURIDAD, a -> responder(a,
                () -> ProtocoloCopiasSeguridad.respuestaCopia(servicio.crearCopia())));

        manejador.registrar(ProtocoloCopiasSeguridad.LISTAR_COPIAS_SEGURIDAD, a -> responder(a,
                () -> ProtocoloCopiasSeguridad.respuestaLista(servicio.listarCopias())));
    }

    /**
     * Comprueba que no hay argumentos, ejecuta la operación y convierte una
     * {@link CopiaSeguridadException} en {@code ERROR;COPIA_EN_CURSO} o {@code ERROR;COPIA_FALLIDA;motivo}.
     *
     * @throws IllegalArgumentException si llega algún argumento (el manejador responde
     *                                  {@code PETICION_NO_VALIDA})
     */
    private static String responder(List<String> argumentos, Supplier<String> operacion) {
        if (!argumentos.isEmpty()) {
            throw new IllegalArgumentException("Las operaciones de CU24 no llevan argumentos");
        }
        try {
            return operacion.get();
        } catch (CopiaSeguridadException e) {
            return Protocolo.respuestaErrorConDetalle(e.codigo(), e.motivo() == null ? null : e.motivo().name());
        }
    }
}

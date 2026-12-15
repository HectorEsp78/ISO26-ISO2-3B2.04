package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import es.uclm.esi.iso2.servidor.autenticacion.AutenticacionException;
import es.uclm.esi.iso2.servidor.autenticacion.IAutenticacionService;
import es.uclm.esi.iso2.servidor.autenticacion.ISesionService;

/**
 * Operaciones del protocolo de CU23 (DEC-162): convierten los campos recibidos en llamadas a
 * {@link IAutenticacionService} y {@link ISesionService} y su resultado en la línea de respuesta.
 * Las dos son públicas: se atienden aunque el servidor exija sesión.
 */
public final class OperacionesAcceso {

    private OperacionesAcceso() {
    }

    /** Registra en el manejador {@code INICIAR_SESION} y {@code CERRAR_SESION}. */
    public static void registrar(ManejadorPeticiones manejador, IAutenticacionService autenticacion,
            ISesionService sesiones) {
        manejador.registrar(ProtocoloAcceso.INICIAR_SESION, a -> {
            comprobarArgumentos(a.size(), 2);
            try {
                return ProtocoloAcceso.respuestaSesion(
                        autenticacion.iniciarSesion(new DatosAcceso(a.get(0), a.get(1))));
            } catch (AutenticacionException e) {
                return Protocolo.respuestaErrorConDetalle(e.codigo(), e.detalle());
            }
        });
        manejador.registrar(ProtocoloAcceso.CERRAR_SESION, a -> {
            comprobarArgumentos(a.size(), 1);
            sesiones.cerrar(a.get(0));
            return Protocolo.componer(Protocolo.OK);
        });
    }

    /** @throws IllegalArgumentException si el número de argumentos no es el esperado (el manejador responde {@code PETICION_NO_VALIDA}) */
    private static void comprobarArgumentos(int recibidos, int esperados) {
        if (recibidos != esperados) {
            throw new IllegalArgumentException("Se esperaban " + esperados + " argumentos y hay " + recibidos);
        }
    }
}

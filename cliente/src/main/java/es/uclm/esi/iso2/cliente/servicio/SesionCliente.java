package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;

import java.util.Optional;

/**
 * Sesión abierta en este cliente (CU23, DEC-162). Hay una por aplicación: la guardan {@code AplicacionCliente}
 * al entrar y al salir, y la leen todos los servicios por sockets para añadir el token a cada petición sin
 * cambiar sus constructores. Si no hay sesión, las peticiones se envían tal cual, como antes de CU23.
 */
public final class SesionCliente {

    private static volatile Sesion actual;

    private SesionCliente() {
    }

    public static void abrir(Sesion sesion) {
        actual = sesion;
    }

    public static void cerrar() {
        actual = null;
    }

    public static Optional<Sesion> sesion() {
        return Optional.ofNullable(actual);
    }

    /** Mete la petición en el sobre {@code SESION;token;...}, o la devuelve igual si no hay sesión. */
    public static String envolver(String peticion) {
        Sesion sesion = actual;
        return sesion == null ? peticion : ProtocoloAcceso.envolver(sesion.token(), peticion);
    }
}

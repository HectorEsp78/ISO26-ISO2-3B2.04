package es.uclm.esi.iso2.servidor.autenticacion;

import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sesiones abiertas, en la memoria del servidor (DEC-162). Si el servidor se reinicia se pierden y
 * los clientes vuelven a la pantalla de acceso. No caducan por inactividad: no lo pide RF23.
 */
public class SesionService implements ISesionService, VerificacionSesion {

    private static final int BYTES_TOKEN = 16;

    private final Map<String, Sesion> sesiones = new ConcurrentHashMap<>();
    private final SecureRandom azar = new SecureRandom();

    @Override
    public Sesion crear(String idUsuario, Rol rol) {
        byte[] bytes = new byte[BYTES_TOKEN];
        azar.nextBytes(bytes);
        Sesion sesion = new Sesion(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes), idUsuario, rol);
        sesiones.put(sesion.token(), sesion);
        return sesion;
    }

    @Override
    public void cerrar(String token) {
        if (token != null) {
            sesiones.remove(token);
        }
    }

    @Override
    public Sesion verificar(String token) {
        Sesion sesion = token == null || token.isEmpty() ? null : sesiones.get(token);
        if (sesion == null) {
            throw new AutenticacionException(CodigoError.SESION_NO_VALIDA);
        }
        return sesion;
    }
}

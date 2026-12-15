package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloRolesPermisos;
import es.uclm.esi.iso2.servidor.autenticacion.AutenticacionException;
import es.uclm.esi.iso2.servidor.autenticacion.VerificacionSesion;
import es.uclm.esi.iso2.servidor.roles.RolesPermisosException;
import es.uclm.esi.iso2.servidor.roles.VerificacionPermiso;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Traduce cada línea recibida en la respuesta que se envía al cliente (DEC-039).
 *
 * <p>Cada caso de uso registra sus operaciones con {@link #registrar}: CU12 lo hace en
 * {@link OperacionesPacientes} y CU13 lo hará con las suyas (DEC-091). Si una operación lanza
 * una excepción no controlada, se responde {@code ERROR_INTERNO} sin cortar la conexión.</p>
 */
public class ManejadorPeticiones {

    private static final System.Logger LOG = System.getLogger(ManejadorPeticiones.class.getName());

    private final Map<String, Function<List<String>, String>> operaciones = new ConcurrentHashMap<>();
    private volatile VerificacionSesion verificacion;
    private volatile VerificacionPermiso verificacionPermiso;
    private volatile Set<String> operacionesPublicas = Set.of();

    public ManejadorPeticiones() {
        registrar(Protocolo.PING, argumentos -> Protocolo.componer(Protocolo.OK, "PONG"));
    }

    /**
     * Registra una operación.
     *
     * @param nombre    nombre de la operación (primer campo de la petición)
     * @param operacion recibe los argumentos (sin el nombre) y devuelve la línea de respuesta;
     *                  si los argumentos no son válidos lanza {@link IllegalArgumentException}
     * @throws IllegalStateException si ya hay una operación con ese nombre
     */
    public void registrar(String nombre, Function<List<String>, String> operacion) {
        if (operaciones.putIfAbsent(nombre, operacion) != null) {
            throw new IllegalStateException("Operación ya registrada: " + nombre);
        }
    }

    /**
     * Pasa a exigir sesión (CU23, DEC-162). Desde ahora toda petición debe llegar dentro del sobre
     * {@code SESION;token;OPERACION;...}: se comprueba el token y la operación recibe los mismos
     * argumentos que sin el sobre. Solo las operaciones públicas se aceptan sin él. Sin llamar a
     * este método el manejador funciona como antes.
     *
     * @param verificacion comprueba el token
     * @param publicas     operaciones que se atienden sin sesión
     */
    public void exigirSesion(VerificacionSesion verificacion, Set<String> publicas) {
        this.operacionesPublicas = Set.copyOf(publicas);
        this.verificacion = verificacion;
    }

    /**
     * Activa la comprobación transversal de permisos (CU18, flujo 6.5) sobre las peticiones que
     * llegan con sesión autenticada (CU23). Sin llamar a este método el manejador funciona como
     * antes.
     */
    public void exigirPermisos(VerificacionPermiso verificacionPermiso) {
        this.verificacionPermiso = verificacionPermiso;
    }

    /** Atiende una petición y devuelve la respuesta (nunca {@code null}). */
    public String atender(String linea) {
        List<String> campos;
        try {
            campos = Protocolo.descomponer(linea);
        } catch (IllegalArgumentException e) {
            return Protocolo.respuestaError(CodigoError.PETICION_NO_VALIDA, null);
        }
        if (verificacion != null) {
            try {
                campos = comprobarSesion(campos);
            } catch (AutenticacionException e) {
                return Protocolo.respuestaError(e.codigo(), null);
            } catch (RolesPermisosException e) {
                return ProtocoloRolesPermisos.respuestaError(e.codigo(), e.detalle());
            } catch (IllegalArgumentException e) {
                return Protocolo.respuestaError(CodigoError.PETICION_NO_VALIDA, null);
            }
        }
        Function<List<String>, String> operacion = operaciones.get(campos.get(0));
        if (operacion == null) {
            return Protocolo.respuestaError(CodigoError.PETICION_NO_VALIDA, null);
        }
        try {
            return operacion.apply(campos.subList(1, campos.size()));
        } catch (IllegalArgumentException e) {
            return Protocolo.respuestaError(CodigoError.PETICION_NO_VALIDA, null);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.ERROR, "Error al atender " + campos.get(0), e);
            return Protocolo.respuestaError(CodigoError.ERROR_INTERNO, null);
        }
    }

    /**
     * Quita el sobre de la sesión si lo hay, comprobando el token. Sin sobre solo deja pasar las
     * operaciones públicas.
     */
    private List<String> comprobarSesion(List<String> campos) {
        if (!ProtocoloAcceso.SESION.equals(campos.get(0))) {
            if (operacionesPublicas.contains(campos.get(0))) {
                return campos;
            }
            throw new AutenticacionException(CodigoError.SESION_NO_VALIDA);
        }
        if (campos.size() < 3) {
            throw new IllegalArgumentException("Falta el token o la operación");
        }
        Sesion sesion = verificacion.verificar(campos.get(1));
        List<String> peticionInterna = campos.subList(2, campos.size());
        if (verificacionPermiso != null) {
            verificacionPermiso.verificar(sesion, peticionInterna.get(0));
        }
        return peticionInterna;
    }
}

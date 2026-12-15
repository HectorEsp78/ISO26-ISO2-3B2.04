package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.dominio.CatalogoAuditoria;
import es.uclm.esi.iso2.comun.dominio.DatosEventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.DescriptorAuditoria;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloRolesPermisos;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaService;
import es.uclm.esi.iso2.servidor.auditoria.ResolutorPacienteAuditoria;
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
    private final ThreadLocal<Sesion> sesionActual = new ThreadLocal<>();
    private volatile VerificacionSesion verificacion;
    private volatile VerificacionPermiso verificacionPermiso;
    private volatile Set<String> operacionesPublicas = Set.of();
    private volatile IAuditoriaService auditoria;
    private volatile ResolutorPacienteAuditoria resolutor;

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

    public void configurarAuditoria(IAuditoriaService auditoria, ResolutorPacienteAuditoria resolutor) {
        this.auditoria = auditoria;
        this.resolutor = resolutor;
    }

    public Sesion sesionActual() {
        return sesionActual.get();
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
        Sesion sesion = null;
        if (verificacion != null) {
            try {
                Peticion peticion = comprobarSesion(campos);
                campos = peticion.campos();
                sesion = peticion.sesion();
            } catch (AutenticacionException e) {
                return Protocolo.respuestaError(e.codigo(), null);
            } catch (RolesPermisosException e) {
                return ProtocoloRolesPermisos.respuestaError(e.codigo(), e.detalle());
            } catch (IllegalArgumentException e) {
                return Protocolo.respuestaError(CodigoError.PETICION_NO_VALIDA, null);
            }
        }
        String nombre = campos.get(0);
        List<String> argumentos = List.copyOf(campos.subList(1, campos.size()));
        if (verificacionPermiso != null && sesion != null) {
            try {
                verificacionPermiso.verificar(sesion, nombre);
            } catch (RolesPermisosException e) {
                String respuesta = ProtocoloRolesPermisos.respuestaError(e.codigo(), e.detalle());
                auditar(nombre, argumentos, sesion, respuesta);
                return respuesta;
            }
        }
        Function<List<String>, String> operacion = operaciones.get(nombre);
        if (operacion == null) {
            return Protocolo.respuestaError(CodigoError.PETICION_NO_VALIDA, null);
        }
        String respuesta;
        sesionActual.set(sesion);
        try {
            respuesta = operacion.apply(argumentos);
        } catch (IllegalArgumentException e) {
            respuesta = Protocolo.respuestaError(CodigoError.PETICION_NO_VALIDA, null);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.ERROR, "Error al atender " + nombre, e);
            respuesta = Protocolo.respuestaError(CodigoError.ERROR_INTERNO, null);
        } finally {
            sesionActual.remove();
        }
        auditar(nombre, argumentos, sesion, respuesta);
        return respuesta;
    }

    private void auditar(String operacion, List<String> argumentos, Sesion sesion, String respuesta) {
        IAuditoriaService servicio = auditoria;
        if (servicio == null) {
            return;
        }
        DescriptorAuditoria descriptor = CatalogoAuditoria.descriptor(operacion).orElse(null);
        if (descriptor == null) {
            return;
        }
        boolean correcta = correcta(respuesta);
        if (ProtocoloAcceso.INICIAR_SESION.equals(operacion) && correcta) {
            return;
        }
        String motivo = "";
        String detalle = "";
        if (!correcta) {
            List<String> camposError = error(respuesta);
            motivo = camposError.get(0);
            detalle = camposError.get(1);
        }
        String idUsuario = sesion == null ? "desconocido" : usuario(sesion.idUsuario());
        Rol rol = sesion == null || sesion.rol() == null ? Rol.DESCONOCIDO : sesion.rol();
        if (ProtocoloAcceso.INICIAR_SESION.equals(operacion)) {
            idUsuario = argumentos.isEmpty() ? "desconocido" : usuario(argumentos.get(0));
            rol = Rol.DESCONOCIDO;
        }
        String idEntidad = identificador(argumentos, descriptor);
        String paciente = paciente(argumentos, descriptor.indicePaciente());
        if (paciente.isEmpty() && resolutor != null) {
            paciente = recortar(resolutor.resolver(descriptor.entidad(), idEntidad), 20);
        }
        DatosEventoAuditoria datos = new DatosEventoAuditoria(idUsuario, rol, descriptor.operacion(),
                descriptor.descripcion(), descriptor.modulo(), descriptor.entidad(), idEntidad, paciente,
                resultado(correcta, motivo), recortar(motivo, 255),
                recortar(detalle, 255), descriptor.accesoClinico());
        try {
            servicio.registrar(datos);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "No se pudo registrar la auditoría de " + operacion, e);
        }
    }

    /** Un intento rechazado por permisos es DENEGADO; cualquier otro error, FALLO (CU19, RN-05). */
    private static ResultadoEvento resultado(boolean correcta, String motivo) {
        if (correcta) {
            return ResultadoEvento.EXITO;
        }
        return CodigoError.ACCESO_DENEGADO.name().equals(motivo) ? ResultadoEvento.DENEGADO : ResultadoEvento.FALLO;
    }

    private static boolean correcta(String respuesta) {
        return respuesta != null
                && (Protocolo.OK.equals(respuesta) || respuesta.startsWith(Protocolo.OK + ";"));
    }

    private static List<String> error(String respuesta) {
        if (respuesta == null) {
            return List.of("RESPUESTA_NO_VALIDA", "");
        }
        try {
            List<String> campos = Protocolo.descomponer(respuesta);
            if (Protocolo.ERROR.equals(campos.get(0))) {
                String motivo = campos.size() > 1 ? campos.get(1) : "ERROR";
                String detalle = campos.size() > 2 ? campos.get(2) : "";
                return List.of(motivo, detalle);
            }
        } catch (IllegalArgumentException e) {
            return List.of("RESPUESTA_NO_VALIDA", "");
        }
        return List.of("RESPUESTA_NO_VALIDA", "");
    }

    private static String usuario(String valor) {
        String texto = valor == null ? "" : valor.strip();
        return recortar(texto.isEmpty() ? "desconocido" : texto, 20);
    }

    /** Las entidades se identifican con un número, salvo los usuarios y los roles de CU18. */
    private static String identificador(List<String> argumentos, DescriptorAuditoria descriptor) {
        int indice = descriptor.indiceIdEntidad();
        if (indice < 0 || indice >= argumentos.size()) {
            return "";
        }
        String valor = argumentos.get(indice).strip();
        String formato = Set.of("USUARIO", "ROL").contains(descriptor.entidad()) ? "[A-Za-z0-9._-]+" : "\\d+";
        return valor.matches(formato) ? recortar(valor, 40) : "";
    }

    private static String paciente(List<String> argumentos, int indice) {
        if (indice < 0 || indice >= argumentos.size()) {
            return "";
        }
        return recortar(argumentos.get(indice).strip(), 20);
    }

    private static String recortar(String valor, int maximo) {
        return valor.length() <= maximo ? valor : valor.substring(0, maximo);
    }

    /**
     * Quita el sobre de la sesión si lo hay, comprobando el token. Sin sobre solo deja pasar las
     * operaciones públicas.
     */
    private Peticion comprobarSesion(List<String> campos) {
        if (!ProtocoloAcceso.SESION.equals(campos.get(0))) {
            if (operacionesPublicas.contains(campos.get(0))) {
                return new Peticion(campos, null);
            }
            throw new AutenticacionException(CodigoError.SESION_NO_VALIDA);
        }
        if (campos.size() < 3) {
            throw new IllegalArgumentException("Falta el token o la operación");
        }
        Sesion sesion = verificacion.verificar(campos.get(1));
        List<String> peticionInterna = campos.subList(2, campos.size());
        return new Peticion(peticionInterna, sesion);
    }

    private record Peticion(List<String> campos, Sesion sesion) {
    }
}

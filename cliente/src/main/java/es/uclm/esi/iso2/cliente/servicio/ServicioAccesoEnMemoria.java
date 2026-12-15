package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.dominio.ValidadorAcceso;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Acceso simulado en memoria, para probar el cliente sin servidor (modo {@code memoria}, DEC-059). Aplica las
 * mismas reglas que el servidor: mismo error para usuario desconocido y contraseña incorrecta, bloqueo de 15
 * minutos tras 5 fallos seguidos y cuenta desactivada solo con la contraseña correcta. Las contraseñas están en
 * claro porque son datos de ejemplo.
 */
public class ServicioAccesoEnMemoria implements ServicioAcceso {

    public static final String CONTRASENA_DE_EJEMPLO = "Radio2026!";
    private static final int MAX_INTENTOS = 5;
    private static final Duration BLOQUEO = Duration.ofMinutes(15);

    private record Cuenta(String contrasena, Rol rol, boolean activa) {
    }

    private final Map<String, Cuenta> cuentas = new HashMap<>();
    private final Map<String, Integer> fallos = new HashMap<>();
    private final Map<String, Instant> bloqueos = new HashMap<>();
    private final Clock reloj;

    public ServicioAccesoEnMemoria(Clock reloj) {
        this.reloj = reloj;
    }

    /** Los mismos usuarios de ejemplo que {@code 02_datos.sql} del servidor. */
    public static ServicioAccesoEnMemoria conDatosDeEjemplo() {
        ServicioAccesoEnMemoria servicio = new ServicioAccesoEnMemoria(Clock.systemDefaultZone());
        servicio.anadir("admin1", CONTRASENA_DE_EJEMPLO, Rol.ADMINISTRADOR, true);
        servicio.anadir("recepcion1", CONTRASENA_DE_EJEMPLO, Rol.ADMINISTRATIVO, true);
        servicio.anadir("medico1", CONTRASENA_DE_EJEMPLO, Rol.MEDICO, true);
        servicio.anadir("baja1", CONTRASENA_DE_EJEMPLO, Rol.ADMINISTRATIVO, false);
        servicio.anadir("12345678Z", CONTRASENA_DE_EJEMPLO, Rol.PACIENTE, true);
        return servicio;
    }

    public void anadir(String identificador, String contrasena, Rol rol, boolean activa) {
        cuentas.put(identificador, new Cuenta(contrasena, rol, activa));
    }

    @Override
    public synchronized Sesion iniciarSesion(DatosAcceso datos) {
        List<ErrorCampo> errores = new ValidadorAcceso().validar(datos);
        if (!errores.isEmpty()) {
            throw new ExcepcionServicioAcceso(errores.get(0).codigo(), errores.get(0).campo(), null);
        }
        Cuenta cuenta = cuentas.get(datos.identificador());
        if (cuenta == null) {
            throw new ExcepcionServicioAcceso(CodigoError.CREDENCIALES_INCORRECTAS);
        }
        Instant ahora = reloj.instant();
        Instant hasta = bloqueos.get(datos.identificador());
        if (hasta != null && hasta.isAfter(ahora)) {
            long minutos = Math.max(1, (Duration.between(ahora, hasta).toSeconds() + 59) / 60);
            throw new ExcepcionServicioAcceso(CodigoError.CUENTA_BLOQUEADA, String.valueOf(minutos), null);
        }
        if (!cuenta.contrasena().equals(datos.contrasena())) {
            int intentos = (hasta == null ? fallos.getOrDefault(datos.identificador(), 0) : 0) + 1;
            fallos.put(datos.identificador(), intentos);
            bloqueos.remove(datos.identificador());
            if (intentos >= MAX_INTENTOS) {
                bloqueos.put(datos.identificador(), ahora.plus(BLOQUEO));
            }
            throw new ExcepcionServicioAcceso(CodigoError.CREDENCIALES_INCORRECTAS);
        }
        if (!cuenta.activa()) {
            throw new ExcepcionServicioAcceso(CodigoError.CUENTA_DESACTIVADA);
        }
        fallos.remove(datos.identificador());
        bloqueos.remove(datos.identificador());
        return new Sesion(UUID.randomUUID().toString(), datos.identificador(), cuenta.rol());
    }

    @Override
    public void cerrarSesion(String token) {
        // Las sesiones del modo sin servidor no se guardan: no hay nada que cerrar
    }
}

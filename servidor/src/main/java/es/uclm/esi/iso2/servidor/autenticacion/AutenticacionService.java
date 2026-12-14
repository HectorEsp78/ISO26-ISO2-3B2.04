package es.uclm.esi.iso2.servidor.autenticacion;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.dominio.ValidadorAcceso;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Reglas de CU23 (DEC-160 y DEC-161), por este orden: valida los campos, busca la cuenta, rechaza
 * la bloqueada sin ni siquiera comprobar la contraseña, compara el hash, cuenta los fallos y solo con
 * la contraseña correcta mira si el usuario está activo.
 */
public class AutenticacionService implements IAutenticacionService {

    /** Fallos seguidos que bloquean la cuenta (Plan de calidad, RF23). */
    public static final int MAX_INTENTOS = 5;
    /** Cuánto dura el bloqueo (DEC-160). */
    public static final Duration BLOQUEO = Duration.ofMinutes(15);

    private static final byte[] SAL_FICTICIA = new byte[HasheadorContrasenas.BYTES_SAL];

    private final ICredencialDAO dao;
    private final ISesionService sesiones;
    private final HasheadorContrasenas hasheador;
    private final Clock reloj;
    private final int maxIntentos;
    private final Duration bloqueo;
    private final ValidadorAcceso validador = new ValidadorAcceso();

    public AutenticacionService(ICredencialDAO dao, ISesionService sesiones, HasheadorContrasenas hasheador,
            Clock reloj) {
        this(dao, sesiones, hasheador, reloj, MAX_INTENTOS, BLOQUEO);
    }

    public AutenticacionService(ICredencialDAO dao, ISesionService sesiones, HasheadorContrasenas hasheador,
            Clock reloj, int maxIntentos, Duration bloqueo) {
        this.dao = dao;
        this.sesiones = sesiones;
        this.hasheador = hasheador;
        this.reloj = reloj;
        this.maxIntentos = maxIntentos;
        this.bloqueo = bloqueo;
    }

    @Override
    public Sesion iniciarSesion(DatosAcceso datos) {
        List<ErrorCampo> errores = validador.validar(datos);
        if (!errores.isEmpty()) {
            throw new AutenticacionException(errores.get(0).codigo(), errores.get(0).campo());
        }
        Optional<CuentaAcceso> encontrada = dao.buscar(datos.identificador());
        if (encontrada.isEmpty()) {
            // Mismo trabajo que con una cuenta real, para que el tiempo de respuesta no delate si existe.
            hasheador.hash(datos.contrasena(), SAL_FICTICIA);
            throw new AutenticacionException(CodigoError.CREDENCIALES_INCORRECTAS);
        }
        CuentaAcceso cuenta = encontrada.get();
        Instant ahora = reloj.instant();

        boolean bloqueada = cuenta.bloqueadoHasta() != null && cuenta.bloqueadoHasta().isAfter(ahora);
        if (bloqueada) {
            throw new AutenticacionException(CodigoError.CUENTA_BLOQUEADA,
                    String.valueOf(minutosQueFaltan(ahora, cuenta.bloqueadoHasta())));
        }
        boolean correcta = hasheador.coincide(datos.contrasena(),
                HasheadorContrasenas.deBase64(cuenta.sal()), HasheadorContrasenas.deBase64(cuenta.hash()));
        if (!correcta) {
            // Si el bloqueo ya terminó, se vuelve a empezar a contar desde cero.
            int anteriores = cuenta.bloqueadoHasta() == null ? cuenta.intentosFallidos() : 0;
            int intentos = anteriores + 1;
            dao.registrarFallo(cuenta.idUsuario(), intentos, intentos >= maxIntentos ? ahora.plus(bloqueo) : null);
            throw new AutenticacionException(CodigoError.CREDENCIALES_INCORRECTAS);
        }
        if (!cuenta.activo()) {
            throw new AutenticacionException(CodigoError.CUENTA_DESACTIVADA);
        }
        if (cuenta.intentosFallidos() > 0 || cuenta.bloqueadoHasta() != null) {
            dao.reiniciarIntentos(cuenta.idUsuario());
        }
        return sesiones.crear(cuenta.idUsuario(), cuenta.rol());
    }

    /** Minutos que faltan para el desbloqueo, redondeados hacia arriba y como mínimo 1. */
    private static long minutosQueFaltan(Instant ahora, Instant hasta) {
        long segundos = Duration.between(ahora, hasta).toSeconds();
        return Math.max(1, (segundos + 59) / 60);
    }
}

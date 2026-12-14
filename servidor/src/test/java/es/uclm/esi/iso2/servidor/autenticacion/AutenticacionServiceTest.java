package es.uclm.esi.iso2.servidor.autenticacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Reglas de CU23 con un DAO falso en memoria y un reloj fijo (sin base de datos ni sockets). */
class AutenticacionServiceTest {

    private static final Instant AHORA = Instant.parse("2026-12-14T10:00:00Z");

    /** DAO en memoria que se comporta como la tabla credencial. */
    private static final class DaoFalso implements ICredencialDAO {
        final Map<String, CuentaAcceso> cuentas = new HashMap<>();
        int busquedas;

        @Override
        public Optional<CuentaAcceso> buscar(String identificador) {
            busquedas++;
            return Optional.ofNullable(cuentas.get(identificador));
        }

        @Override
        public void registrarFallo(String idUsuario, int intentosFallidos, Instant bloqueadoHasta) {
            CuentaAcceso c = cuentas.get(idUsuario);
            cuentas.put(idUsuario, new CuentaAcceso(idUsuario, c.rol(), c.activo(), c.hash(), c.sal(),
                    intentosFallidos, bloqueadoHasta));
        }

        @Override
        public void reiniciarIntentos(String idUsuario) {
            registrarFallo(idUsuario, 0, null);
        }
    }

    private final HasheadorContrasenas hasheador = new HasheadorContrasenas(10);
    private DaoFalso dao;
    private SesionService sesiones;
    private Instant reloj;
    private AutenticacionService servicio;

    @BeforeEach
    void preparar() {
        dao = new DaoFalso();
        sesiones = new SesionService();
        reloj = AHORA;
        Clock clock = new Clock() {
            @Override
            public java.time.ZoneId getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId zona) {
                return this;
            }

            @Override
            public Instant instant() {
                return reloj;
            }
        };
        servicio = new AutenticacionService(dao, sesiones, hasheador, clock);
        anadir("medico1", Rol.MEDICO, true, 0, null);
        anadir("baja1", Rol.ADMINISTRATIVO, false, 0, null);
    }

    private void anadir(String id, Rol rol, boolean activo, int intentos, Instant bloqueo) {
        byte[] sal = hasheador.nuevaSal();
        dao.cuentas.put(id, new CuentaAcceso(id, rol, activo, HasheadorContrasenas.aBase64(hasheador.hash("clave", sal)),
                HasheadorContrasenas.aBase64(sal), intentos, bloqueo));
    }

    private AutenticacionException fallo(String id, String contrasena) {
        return assertThrows(AutenticacionException.class, () -> servicio.iniciarSesion(new DatosAcceso(id, contrasena)));
    }

    @Test
    @DisplayName("Credenciales correctas: sesión con el usuario y su rol, verificable con su token")
    void entraConCredencialesCorrectas() {
        Sesion sesion = servicio.iniciarSesion(new DatosAcceso("medico1", "clave"));
        assertEquals("medico1", sesion.idUsuario());
        assertEquals(Rol.MEDICO, sesion.rol());
        assertEquals(sesion, sesiones.verificar(sesion.token()));
    }

    @Test
    @DisplayName("Campos mal escritos: error de campo sin consultar la base de datos")
    void validaAntesDeBuscar() {
        AutenticacionException e = fallo("  ", "clave");
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
        assertEquals("identificador", e.detalle());
        e = fallo("medico1", "");
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
        assertEquals("contrasena", e.detalle());
        e = fallo("a".repeat(21), "clave");
        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals(0, dao.busquedas);
    }

    @Test
    @DisplayName("Usuario desconocido y contraseña incorrecta dan el mismo error (RN-02)")
    void mismoErrorParaDesconocidoYContrasenaIncorrecta() {
        AutenticacionException desconocido = fallo("nadie", "clave");
        AutenticacionException incorrecta = fallo("medico1", "mala");
        assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, desconocido.codigo());
        assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, incorrecta.codigo());
        assertNull(desconocido.detalle());
        assertNull(incorrecta.detalle());
    }

    @Test
    @DisplayName("Cada contraseña incorrecta suma un intento; la correcta lo reinicia")
    void cuentaYReiniciaIntentos() {
        fallo("medico1", "mala");
        fallo("medico1", "mala");
        assertEquals(2, dao.cuentas.get("medico1").intentosFallidos());
        servicio.iniciarSesion(new DatosAcceso("medico1", "clave"));
        assertEquals(0, dao.cuentas.get("medico1").intentosFallidos());
    }

    @Test
    @DisplayName("Un usuario desconocido no crea ni modifica ninguna cuenta")
    void desconocidoNoCambiaNada() {
        int antes = dao.cuentas.size();
        fallo("nadie", "mala");
        assertEquals(antes, dao.cuentas.size());
    }

    @Test
    @DisplayName("El 5.º fallo seguido bloquea 15 minutos; el 4.º todavía no")
    void bloqueaAlQuintoFallo() {
        for (int i = 1; i <= 4; i++) {
            fallo("medico1", "mala");
        }
        assertNull(dao.cuentas.get("medico1").bloqueadoHasta());
        assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, fallo("medico1", "mala").codigo());
        assertEquals(AHORA.plusSeconds(15 * 60), dao.cuentas.get("medico1").bloqueadoHasta());
    }

    @Test
    @DisplayName("Cuenta bloqueada: CUENTA_BLOQUEADA con los minutos que faltan, aunque la contraseña sea la correcta")
    void cuentaBloqueada() {
        anadir("medico1", Rol.MEDICO, true, 5, AHORA.plusSeconds(15 * 60));
        AutenticacionException e = fallo("medico1", "clave");
        assertEquals(CodigoError.CUENTA_BLOQUEADA, e.codigo());
        assertEquals("15", e.detalle());
        reloj = AHORA.plusSeconds(14 * 60 + 1);
        assertEquals("1", fallo("medico1", "clave").detalle());
        assertEquals(5, dao.cuentas.get("medico1").intentosFallidos());
    }

    @Test
    @DisplayName("Con la cuenta bloqueada, la contraseña incorrecta no suma intentos ni alarga el bloqueo")
    void bloqueadaNoSumaIntentos() {
        Instant hasta = AHORA.plusSeconds(10 * 60);
        anadir("medico1", Rol.MEDICO, true, 5, hasta);
        fallo("medico1", "mala");
        assertEquals(5, dao.cuentas.get("medico1").intentosFallidos());
        assertEquals(hasta, dao.cuentas.get("medico1").bloqueadoHasta());
    }

    @Test
    @DisplayName("Pasado el bloqueo se puede entrar y la cuenta queda sin fallos ni bloqueo")
    void desbloqueoPorTiempo() {
        anadir("medico1", Rol.MEDICO, true, 5, AHORA.plusSeconds(15 * 60));
        reloj = AHORA.plusSeconds(15 * 60);
        servicio.iniciarSesion(new DatosAcceso("medico1", "clave"));
        assertEquals(0, dao.cuentas.get("medico1").intentosFallidos());
        assertNull(dao.cuentas.get("medico1").bloqueadoHasta());
    }

    @Test
    @DisplayName("Un fallo después de un bloqueo ya caducado cuenta como el primero")
    void falloTrasBloqueoCaducado() {
        anadir("medico1", Rol.MEDICO, true, 5, AHORA.minusSeconds(1));
        fallo("medico1", "mala");
        assertEquals(1, dao.cuentas.get("medico1").intentosFallidos());
        assertNull(dao.cuentas.get("medico1").bloqueadoHasta());
    }

    @Test
    @DisplayName("Usuario desactivado: CUENTA_DESACTIVADA solo con la contraseña correcta")
    void cuentaDesactivada() {
        assertEquals(CodigoError.CUENTA_DESACTIVADA, fallo("baja1", "clave").codigo());
        assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, fallo("baja1", "mala").codigo());
        assertTrue(dao.cuentas.get("baja1").intentosFallidos() == 1);
    }

    @Test
    @DisplayName("Los límites son configurables: con 2 intentos y 1 minuto, el 2.º fallo bloquea 1 minuto")
    void limitesConfigurables() {
        AutenticacionService corto = new AutenticacionService(dao, sesiones, hasheador, Clock.fixed(AHORA, ZoneOffset.UTC),
                2, java.time.Duration.ofMinutes(1));
        assertThrows(AutenticacionException.class, () -> corto.iniciarSesion(new DatosAcceso("medico1", "mala")));
        assertNull(dao.cuentas.get("medico1").bloqueadoHasta());
        assertThrows(AutenticacionException.class, () -> corto.iniciarSesion(new DatosAcceso("medico1", "mala")));
        assertEquals(AHORA.plusSeconds(60), dao.cuentas.get("medico1").bloqueadoHasta());
    }
}

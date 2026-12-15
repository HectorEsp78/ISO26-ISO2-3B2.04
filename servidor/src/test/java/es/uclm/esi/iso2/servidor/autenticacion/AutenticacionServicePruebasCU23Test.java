package es.uclm.esi.iso2.servidor.autenticacion;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Pruebas cruzadas de caja negra (CE + AVL + Each Use + RN-01..RN-05) para {@link AutenticacionService} (CU23).
 */
class AutenticacionServicePruebasCU23Test {

    private static final Instant AHORA = Instant.parse("2026-12-15T10:00:00Z");
    private static final Clock RELOJ = Clock.fixed(AHORA, ZoneOffset.UTC);
    private static final HasheadorContrasenas HASHEADOR = new HasheadorContrasenas(10);

    @Test
    @DisplayName("CP-CU23-07: Login válido con cuenta activa y 0 fallos devuelve sesión y no reinicia intentos")
    void loginValidoSinFallosPrevios() {
        DaoStub dao = new DaoStub();
        dao.poner(cuenta("medico1", Rol.MEDICO, true, "Radio2026!", 0, null));
        AutenticacionService service = new AutenticacionService(dao, new SesionService(), HASHEADOR, RELOJ);

        Sesion sesion = service.iniciarSesion(new DatosAcceso("medico1", "Radio2026!"));
        assertEquals("medico1", sesion.idUsuario());
        assertEquals(Rol.MEDICO, sesion.rol());
        assertEquals(0, dao.reinicios);
    }

    @Test
    @DisplayName("CP-CU23-08: Login válido con fallos previos reinicia intentos a 0 (RN-05)")
    void loginValidoConFallosPreviosReinicia() {
        DaoStub dao = new DaoStub();
        dao.poner(cuenta("medico1", Rol.MEDICO, true, "Radio2026!", 3, null));
        AutenticacionService service = new AutenticacionService(dao, new SesionService(), HASHEADOR, RELOJ);

        Sesion sesion = service.iniciarSesion(new DatosAcceso("medico1", "Radio2026!"));
        assertEquals("medico1", sesion.idUsuario());
        assertEquals(1, dao.reinicios);
    }

    @Test
    @DisplayName("CP-CU23-09: Bloqueo expirado en el límite exacto (bloqueadoHasta == ahora) permite entrar y reinicia")
    void bloqueoExpiradoEnLimiteExacto() {
        DaoStub dao = new DaoStub();
        dao.poner(cuenta("medico1", Rol.MEDICO, true, "Radio2026!", 5, AHORA));
        AutenticacionService service = new AutenticacionService(dao, new SesionService(), HASHEADOR, RELOJ);

        Sesion sesion = service.iniciarSesion(new DatosAcceso("medico1", "Radio2026!"));
        assertEquals("medico1", sesion.idUsuario());
        assertEquals(1, dao.reinicios);
    }

    @Test
    @DisplayName("CP-CU23-25: Usuario inexistente devuelve CREDENCIALES_INCORRECTAS (RN-02)")
    void usuarioInexistente() {
        AutenticacionService service = new AutenticacionService(new DaoStub(), new SesionService(), HASHEADOR, RELOJ);
        AutenticacionException ex = assertThrows(AutenticacionException.class,
                () -> service.iniciarSesion(new DatosAcceso("desconocido", "Radio2026!")));
        assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, ex.codigo());
    }

    @Test
    @DisplayName("CP-CU23-26: 4.º fallo consecutivo (AVL-I7) incrementa intentos sin bloquear")
    void cuartoFalloNoBloquea() {
        DaoStub dao = new DaoStub();
        dao.poner(cuenta("medico1", Rol.MEDICO, true, "Radio2026!", 3, null));
        AutenticacionService service = new AutenticacionService(dao, new SesionService(), HASHEADOR, RELOJ);

        AutenticacionException ex = assertThrows(AutenticacionException.class,
                () -> service.iniciarSesion(new DatosAcceso("medico1", "Mala123!")));
        assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, ex.codigo());
        assertEquals(4, dao.ultimoIntento);
        assertNull(dao.ultimoBloqueo);
    }

    @Test
    @DisplayName("CP-CU23-27: 5.º fallo consecutivo (AVL-I8, RN-03) bloquea la cuenta 15 minutos")
    void quintoFalloBloqueaQuinceMinutos() {
        DaoStub dao = new DaoStub();
        dao.poner(cuenta("medico1", Rol.MEDICO, true, "Radio2026!", 4, null));
        AutenticacionService service = new AutenticacionService(dao, new SesionService(), HASHEADOR, RELOJ);

        AutenticacionException ex = assertThrows(AutenticacionException.class,
                () -> service.iniciarSesion(new DatosAcceso("medico1", "Mala123!")));
        assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, ex.codigo());
        assertEquals(5, dao.ultimoIntento);
        assertEquals(AHORA.plus(Duration.ofMinutes(15)), dao.ultimoBloqueo);
    }

    @Test
    @DisplayName("CP-CU23-28: Cuenta bloqueada rechaza antes de validar contraseña y redondea minutos hacia arriba")
    void cuentaBloqueadaRedondeoMinutos() {
        DaoStub dao = new DaoStub();
        dao.poner(cuenta("medico1", Rol.MEDICO, true, "Radio2026!", 5, AHORA.plusSeconds(1)));
        AutenticacionService service = new AutenticacionService(dao, new SesionService(), HASHEADOR, RELOJ);

        AutenticacionException ex1 = assertThrows(AutenticacionException.class,
                () -> service.iniciarSesion(new DatosAcceso("medico1", "Radio2026!")));
        assertEquals(CodigoError.CUENTA_BLOQUEADA, ex1.codigo());
        assertEquals("1", ex1.detalle());

        dao.poner(cuenta("medico1", Rol.MEDICO, true, "Radio2026!", 5, AHORA.plus(Duration.ofMinutes(14)).plusSeconds(10)));
        AutenticacionException ex15 = assertThrows(AutenticacionException.class,
                () -> service.iniciarSesion(new DatosAcceso("medico1", "Radio2026!")));
        assertEquals(CodigoError.CUENTA_BLOQUEADA, ex15.codigo());
        assertEquals("15", ex15.detalle());
    }

    @Test
    @DisplayName("CP-CU23-29: Tras expirar un bloqueo, un nuevo fallo reinicia la cuenta en 1 intento (no 6)")
    void falloTrasBloqueoExpiradoReiniciaContadorEnUno() {
        DaoStub dao = new DaoStub();
        dao.poner(cuenta("medico1", Rol.MEDICO, true, "Radio2026!", 5, AHORA.minusSeconds(1)));
        AutenticacionService service = new AutenticacionService(dao, new SesionService(), HASHEADOR, RELOJ);

        AutenticacionException ex = assertThrows(AutenticacionException.class,
                () -> service.iniciarSesion(new DatosAcceso("medico1", "Mala123!")));
        assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, ex.codigo());
        assertEquals(1, dao.ultimoIntento);
        assertNull(dao.ultimoBloqueo);
    }

    @Test
    @DisplayName("CP-CU23-30: Cuenta desactivada solo devuelve CUENTA_DESACTIVADA con contraseña correcta (RN-04)")
    void cuentaDesactivadaSoloConContrasenaCorrecta() {
        DaoStub dao = new DaoStub();
        dao.poner(cuenta("baja1", Rol.ADMINISTRATIVO, false, "Radio2026!", 0, null));
        AutenticacionService service = new AutenticacionService(dao, new SesionService(), HASHEADOR, RELOJ);

        AutenticacionException exMala = assertThrows(AutenticacionException.class,
                () -> service.iniciarSesion(new DatosAcceso("baja1", "Incorrecta!")));
        assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, exMala.codigo());

        AutenticacionException exBuena = assertThrows(AutenticacionException.class,
                () -> service.iniciarSesion(new DatosAcceso("baja1", "Radio2026!")));
        assertEquals(CodigoError.CUENTA_DESACTIVADA, exBuena.codigo());
    }

    private static CuentaAcceso cuenta(String id, Rol rol, boolean activo, String contrasena,
            int intentos, Instant bloqueadoHasta) {
        byte[] sal = HASHEADOR.nuevaSal();
        byte[] hash = HASHEADOR.hash(contrasena, sal);
        return new CuentaAcceso(id, rol, activo,
                HasheadorContrasenas.aBase64(hash), HasheadorContrasenas.aBase64(sal),
                intentos, bloqueadoHasta);
    }

    private static final class DaoStub implements ICredencialDAO {
        private final Map<String, CuentaAcceso> cuentas = new HashMap<>();
        int ultimoIntento;
        Instant ultimoBloqueo;
        int reinicios;

        void poner(CuentaAcceso c) {
            cuentas.put(c.idUsuario(), c);
        }

        @Override
        public Optional<CuentaAcceso> buscar(String identificador) {
            return Optional.ofNullable(cuentas.get(identificador));
        }

        @Override
        public void registrarFallo(String idUsuario, int intentosFallidos, Instant bloqueadoHasta) {
            this.ultimoIntento = intentosFallidos;
            this.ultimoBloqueo = bloqueadoHasta;
            CuentaAcceso actual = cuentas.get(idUsuario);
            if (actual != null) {
                cuentas.put(idUsuario, new CuentaAcceso(actual.idUsuario(), actual.rol(), actual.activo(),
                        actual.hash(), actual.sal(), intentosFallidos, bloqueadoHasta));
            }
        }

        @Override
        public void reiniciarIntentos(String idUsuario) {
            reinicios++;
            CuentaAcceso actual = cuentas.get(idUsuario);
            if (actual != null) {
                cuentas.put(idUsuario, new CuentaAcceso(actual.idUsuario(), actual.rol(), actual.activo(),
                        actual.hash(), actual.sal(), 0, null));
            }
        }
    }
}

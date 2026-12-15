package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Duration;
import java.time.LocalDateTime;

import org.junit.jupiter.api.*;

/** Pruebas del acceso simulado en memoria (CU23, DEC-059). */
class ServicioAccesoEnMemoriaTest {

    private RelojAjustable reloj;
    private LocalDateTime ahora;
    private ServicioAccesoEnMemoria servicio;

    @BeforeEach
    void preparar() {
        ahora = RelojAjustable.AHORA;
        reloj = new RelojAjustable(ahora);
        servicio = new ServicioAccesoEnMemoria(reloj);
        servicio.anadir("ana", "Clave-1", Rol.PACIENTE, true);
        servicio.anadir("baja", "Clave-1", Rol.MEDICO, false);
    }

    private void avanzar(Duration tiempo) {
        ahora = ahora.plus(tiempo);
        reloj.poner(ahora);
    }

    private static DatosAcceso datos(String id, String clave) {
        return new DatosAcceso(id, clave);
    }

    private CodigoError fallo(String id, String clave) {
        return assertThrows(ExcepcionServicioAcceso.class, () -> servicio.iniciarSesion(datos(id, clave))).codigo();
    }

    @Test
    @DisplayName("CP-CU23-C13: credenciales correctas → sesión con el rol y un token")
    void entra() {
        Sesion sesion = servicio.iniciarSesion(datos("ana", "Clave-1"));

        assertEquals("ana", sesion.idUsuario());
        assertEquals(Rol.PACIENTE, sesion.rol());
        assertFalse(sesion.token().isBlank());
    }

    @Test
    @DisplayName("CP-CU23-C14: usuario desconocido y contraseña incorrecta dan el mismo error (RN-02)")
    void mismoError() {
        assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, fallo("nadie", "Clave-1"));
        assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, fallo("ana", "otra"));
    }

    @Test
    @DisplayName("CP-CU23-C15: datos vacíos → error del campo antes de mirar las cuentas")
    void datosNoValidos() {
        ExcepcionServicioAcceso e = assertThrows(ExcepcionServicioAcceso.class,
                () -> servicio.iniciarSesion(datos(" ", "Clave-1")));

        assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
        assertEquals("identificador", e.detalle());
    }

    @Test
    @DisplayName("CP-CU23-C16: cuenta desactivada → CUENTA_DESACTIVADA solo con la contraseña correcta")
    void desactivada() {
        assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, fallo("baja", "otra"));
        assertEquals(CodigoError.CUENTA_DESACTIVADA, fallo("baja", "Clave-1"));
    }

    @Test
    @DisplayName("CP-CU23-C17: 5 fallos seguidos bloquean 15 minutos y luego se puede entrar")
    void bloqueo() {
        for (int i = 0; i < 5; i++) {
            assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, fallo("ana", "otra"));
        }

        ExcepcionServicioAcceso bloqueada = assertThrows(ExcepcionServicioAcceso.class,
                () -> servicio.iniciarSesion(datos("ana", "Clave-1")));
        assertEquals(CodigoError.CUENTA_BLOQUEADA, bloqueada.codigo());
        assertEquals("15", bloqueada.detalle());

        avanzar(Duration.ofMinutes(15));
        assertEquals("ana", servicio.iniciarSesion(datos("ana", "Clave-1")).idUsuario());
    }

    @Test
    @DisplayName("CP-CU23-C18: quedan minutos redondeados hacia arriba y nunca menos de 1")
    void minutosRestantes() {
        for (int i = 0; i < 5; i++) {
            fallo("ana", "otra");
        }
        avanzar(Duration.ofSeconds(14 * 60 + 30));

        ExcepcionServicioAcceso e = assertThrows(ExcepcionServicioAcceso.class,
                () -> servicio.iniciarSesion(datos("ana", "Clave-1")));

        assertEquals("1", e.detalle());
    }

    @Test
    @DisplayName("CP-CU23-C19: una entrada correcta pone a cero los fallos seguidos")
    void reiniciaFallos() {
        for (int i = 0; i < 4; i++) {
            fallo("ana", "otra");
        }
        servicio.iniciarSesion(datos("ana", "Clave-1"));

        for (int i = 0; i < 4; i++) {
            assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, fallo("ana", "otra"));
        }
    }

    @Test
    @DisplayName("CP-CU23-C20: después de un bloqueo ya vencido, un fallo cuenta como el primero")
    void falloTrasBloqueoVencido() {
        for (int i = 0; i < 5; i++) {
            fallo("ana", "otra");
        }
        avanzar(Duration.ofMinutes(16));

        assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, fallo("ana", "otra"));
        assertEquals("ana", servicio.iniciarSesion(datos("ana", "Clave-1")).idUsuario());
    }

    @Test
    @DisplayName("CP-CU23-C21: los datos de ejemplo son los del script del servidor")
    void datosDeEjemplo() {
        ServicioAccesoEnMemoria ejemplo = ServicioAccesoEnMemoria.conDatosDeEjemplo();
        String clave = ServicioAccesoEnMemoria.CONTRASENA_DE_EJEMPLO;

        assertEquals(Rol.ADMINISTRADOR, ejemplo.iniciarSesion(datos("admin1", clave)).rol());
        assertEquals(Rol.ADMINISTRATIVO, ejemplo.iniciarSesion(datos("recepcion1", clave)).rol());
        assertEquals(Rol.MEDICO, ejemplo.iniciarSesion(datos("medico1", clave)).rol());
        assertEquals(Rol.PACIENTE, ejemplo.iniciarSesion(datos("12345678Z", clave)).rol());
        assertThrows(ExcepcionServicioAcceso.class, () -> ejemplo.iniciarSesion(datos("baja1", clave)));
    }

    @Test
    @DisplayName("CP-CU23-C22: cerrar sesión no falla aunque no haya nada que cerrar")
    void cerrarSesion() {
        assertDoesNotThrow(() -> servicio.cerrarSesion("cualquiera"));
    }
}

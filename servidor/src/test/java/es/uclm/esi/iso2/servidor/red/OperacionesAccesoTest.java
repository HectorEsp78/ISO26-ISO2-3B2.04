package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import es.uclm.esi.iso2.servidor.autenticacion.AutenticacionException;
import es.uclm.esi.iso2.servidor.autenticacion.IAutenticacionService;
import es.uclm.esi.iso2.servidor.autenticacion.SesionService;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Operaciones de red de CU23 y comprobación de sesión del manejador, con un servicio falso. */
class OperacionesAccesoTest {

    private static final Set<String> PUBLICAS = Set.of(Protocolo.PING, ProtocoloAcceso.INICIAR_SESION,
            ProtocoloAcceso.CERRAR_SESION);

    private SesionService sesiones;
    private ManejadorPeticiones manejador;
    private DatosAcceso ultimosDatos;
    private AutenticacionException aLanzar;

    @BeforeEach
    void preparar() {
        sesiones = new SesionService();
        manejador = new ManejadorPeticiones();
        IAutenticacionService falso = datos -> {
            ultimosDatos = datos;
            if (aLanzar != null) {
                throw aLanzar;
            }
            return sesiones.crear(datos.identificador(), Rol.MEDICO);
        };
        OperacionesAcceso.registrar(manejador, falso, sesiones);
    }

    private Sesion iniciar() {
        List<String> campos = Protocolo.descomponer(manejador.atender("INICIAR_SESION;medico1;clave"));
        assertEquals(Protocolo.OK, campos.get(0));
        return ProtocoloAcceso.sesionDesdeCampos(campos.subList(1, campos.size()));
    }

    @Test
    @DisplayName("INICIAR_SESION: pasa identificador y contraseña al servicio y responde OK;token;usuario;rol")
    void iniciaSesion() {
        Sesion sesion = iniciar();
        assertEquals(new DatosAcceso("medico1", "clave"), ultimosDatos);
        assertEquals("medico1", sesion.idUsuario());
        assertEquals(Rol.MEDICO, sesion.rol());
    }

    @Test
    @DisplayName("INICIAR_SESION: la contraseña con «;» llega entera")
    void contrasenaConPuntoYComa() {
        manejador.atender(ProtocoloAcceso.peticionIniciar(new DatosAcceso("u", "a;b")));
        assertEquals("a;b", ultimosDatos.contrasena());
    }

    @Test
    @DisplayName("INICIAR_SESION: el error del servicio se responde con su código y su detalle")
    void errorConDetalle() {
        aLanzar = new AutenticacionException(CodigoError.CUENTA_BLOQUEADA, "12");
        assertEquals("ERROR;CUENTA_BLOQUEADA;12", manejador.atender("INICIAR_SESION;u;x"));
        aLanzar = new AutenticacionException(CodigoError.CREDENCIALES_INCORRECTAS);
        assertEquals("ERROR;CREDENCIALES_INCORRECTAS", manejador.atender("INICIAR_SESION;u;x"));
    }

    @Test
    @DisplayName("Con un número de argumentos distinto de 2 y de 1 se responde PETICION_NO_VALIDA")
    void argumentosIncorrectos() {
        for (String peticion : new String[] {"INICIAR_SESION", "INICIAR_SESION;u", "INICIAR_SESION;u;c;d",
                "CERRAR_SESION", "CERRAR_SESION;a;b"}) {
            assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender(peticion), peticion);
        }
    }

    @Test
    @DisplayName("CERRAR_SESION: cierra la sesión y responde OK también si ya estaba cerrada")
    void cierraSesion() {
        Sesion sesion = iniciar();
        assertEquals("OK", manejador.atender("CERRAR_SESION;" + sesion.token()));
        assertEquals("OK", manejador.atender("CERRAR_SESION;" + sesion.token()));
        assertEquals("OK", manejador.atender("CERRAR_SESION;inventado"));
        assertEquals(CodigoError.SESION_NO_VALIDA,
                assertThrowsCodigo(sesion.token()));
    }

    private CodigoError assertThrowsCodigo(String token) {
        try {
            sesiones.verificar(token);
            return null;
        } catch (AutenticacionException e) {
            return e.codigo();
        }
    }

    @Test
    @DisplayName("Sin exigirSesion el manejador funciona como siempre: no hay sobre")
    void sinExigirSesion() {
        assertEquals("OK;PONG", manejador.atender("PING"));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("SESION;t;PING"));
    }

    @Test
    @DisplayName("exigirSesion: PING, INICIAR_SESION y CERRAR_SESION se atienden sin sesión")
    void publicasSinSesion() {
        manejador.exigirSesion(sesiones, PUBLICAS);
        assertEquals("OK;PONG", manejador.atender("PING"));
        assertTrue(manejador.atender("INICIAR_SESION;medico1;clave").startsWith("OK;"));
        assertEquals("OK", manejador.atender("CERRAR_SESION;x"));
    }

    @Test
    @DisplayName("exigirSesion: una operación sin sobre da SESION_NO_VALIDA, también si no existe")
    void sinSobre() {
        manejador.exigirSesion(sesiones, PUBLICAS);
        assertEquals("ERROR;SESION_NO_VALIDA", manejador.atender("LISTAR_PACIENTES"));
        assertEquals("ERROR;SESION_NO_VALIDA", manejador.atender("PING_QUE_NO_EXISTE"));
    }

    @Test
    @DisplayName("exigirSesion: con un token válido la operación recibe los mismos argumentos que sin sobre")
    void conSesion() {
        manejador.registrar("ECO", argumentos -> Protocolo.componer(Protocolo.OK, String.join("|", argumentos)));
        manejador.exigirSesion(sesiones, PUBLICAS);
        Sesion sesion = iniciar();
        String respuesta = manejador.atender(ProtocoloAcceso.envolver(sesion.token(), Protocolo.componer("ECO", "a", "b;c")));
        assertEquals(List.of("OK", "a|b;c"), Protocolo.descomponer(respuesta));
        assertEquals("OK;", manejador.atender("SESION;" + sesion.token() + ";ECO"));
    }

    @Test
    @DisplayName("exigirSesion: token inventado o cerrado, SESION_NO_VALIDA; sobre incompleto, PETICION_NO_VALIDA")
    void tokenIncorrecto() {
        manejador.exigirSesion(sesiones, PUBLICAS);
        Sesion sesion = iniciar();
        manejador.atender("CERRAR_SESION;" + sesion.token());
        assertEquals("ERROR;SESION_NO_VALIDA", manejador.atender("SESION;" + sesion.token() + ";PING"));
        assertEquals("ERROR;SESION_NO_VALIDA", manejador.atender("SESION;inventado;PING"));
        assertEquals("ERROR;SESION_NO_VALIDA", manejador.atender("SESION;;PING"));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("SESION;" + sesion.token()));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("SESION"));
    }

    @Test
    @DisplayName("exigirSesion: dentro del sobre se pueden usar también las operaciones públicas")
    void publicasDentroDelSobre() {
        manejador.exigirSesion(sesiones, PUBLICAS);
        Sesion sesion = iniciar();
        assertEquals("OK;PONG", manejador.atender(ProtocoloAcceso.envolver(sesion.token(), "PING")));
        assertFalse(manejador.atender("SESION;" + sesion.token() + ";NO_EXISTE").startsWith("OK"));
    }
}

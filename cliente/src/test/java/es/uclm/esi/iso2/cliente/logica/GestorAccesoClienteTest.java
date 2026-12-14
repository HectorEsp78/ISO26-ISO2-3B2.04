package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioAcceso;
import es.uclm.esi.iso2.cliente.servicio.ServicioAcceso;
import es.uclm.esi.iso2.cliente.servicio.SesionCliente;
import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas de la clase de control de CU23 en el cliente, con un servicio falso. */
class GestorAccesoClienteTest {

    private static final Sesion SESION = new Sesion("tok", "medico1", Rol.MEDICO);

    /** Servicio falso: devuelve la sesión o lanza el error que se le indique, y apunta lo que recibe. */
    private static final class ServicioFalso implements ServicioAcceso {
        ExcepcionServicioAcceso error;
        final List<DatosAcceso> recibidos = new ArrayList<>();
        final List<String> cerrados = new ArrayList<>();

        @Override
        public Sesion iniciarSesion(DatosAcceso datos) {
            recibidos.add(datos);
            if (error != null) {
                throw error;
            }
            return SESION;
        }

        @Override
        public void cerrarSesion(String token) {
            cerrados.add(token);
            if (error != null) {
                throw error;
            }
        }
    }

    private ServicioFalso servicio;
    private GestorAccesoCliente gestor;

    @BeforeEach
    void preparar() {
        SesionCliente.cerrar();
        servicio = new ServicioFalso();
        gestor = new GestorAccesoCliente(servicio);
    }

    @AfterEach
    void limpiar() {
        SesionCliente.cerrar();
    }

    @Test
    @DisplayName("CP-CU23-C23: credenciales correctas → éxito y la sesión queda guardada en el cliente")
    void entra() {
        ResultadoAcceso<Sesion> resultado = gestor.iniciarSesion("medico1", "Radio2026!");

        assertTrue(resultado.exito());
        assertEquals(SESION, resultado.valor());
        assertEquals(SESION, SesionCliente.sesion().orElseThrow());
    }

    @Test
    @DisplayName("CP-CU23-C24: el identificador se recorta y la contraseña se envía tal cual")
    void recortaIdentificador() {
        gestor.iniciarSesion("  medico1  ", " Radio 2026 ");

        assertEquals(new DatosAcceso("medico1", " Radio 2026 "), servicio.recibidos.get(0));
    }

    @Test
    @DisplayName("CP-CU23-C25: identificador vacío o nulo → error del campo y no se llama al servidor")
    void identificadorVacio() {
        for (String id : new String[] {"", "   ", null}) {
            ResultadoAcceso<Sesion> resultado = gestor.iniciarSesion(id, "Radio2026!");

            assertFalse(resultado.exito());
            assertEquals("identificador", resultado.campoConError());
            assertTrue(resultado.mensaje().contains("Identificador"));
        }
        assertTrue(servicio.recibidos.isEmpty());
    }

    @Test
    @DisplayName("CP-CU23-C26: contraseña vacía o demasiado larga → error del campo y no se llama al servidor")
    void contrasenaNoValida() {
        ResultadoAcceso<Sesion> vacia = gestor.iniciarSesion("medico1", "");
        ResultadoAcceso<Sesion> larga = gestor.iniciarSesion("medico1", "x".repeat(129));

        assertEquals("contrasena", vacia.campoConError());
        assertEquals("contrasena", larga.campoConError());
        assertTrue(servicio.recibidos.isEmpty());
    }

    @Test
    @DisplayName("CP-CU23-C27: credenciales incorrectas → mensaje que no dice qué falla y sin campo señalado")
    void credencialesIncorrectas() {
        servicio.error = new ExcepcionServicioAcceso(CodigoError.CREDENCIALES_INCORRECTAS);

        ResultadoAcceso<Sesion> resultado = gestor.iniciarSesion("medico1", "mal");

        assertFalse(resultado.exito());
        assertEquals("Identificador o contraseña incorrectos.", resultado.mensaje());
        assertTrue(resultado.campo().isEmpty());
        assertTrue(SesionCliente.sesion().isEmpty());
    }

    @Test
    @DisplayName("CP-CU23-C28: cuenta bloqueada → el mensaje dice los minutos que faltan")
    void cuentaBloqueada() {
        servicio.error = new ExcepcionServicioAcceso(CodigoError.CUENTA_BLOQUEADA, "12", null);

        ResultadoAcceso<Sesion> resultado = gestor.iniciarSesion("medico1", "mal");

        assertTrue(resultado.mensaje().contains("en 12 minutos"));
    }

    @Test
    @DisplayName("CP-CU23-C29: cuenta desactivada → mensaje que remite al administrador")
    void cuentaDesactivada() {
        servicio.error = new ExcepcionServicioAcceso(CodigoError.CUENTA_DESACTIVADA);

        assertTrue(gestor.iniciarSesion("baja1", "Radio2026!").mensaje().contains("desactivada"));
    }

    @Test
    @DisplayName("CP-CU23-C30: error de campo del servidor → se señala ese campo")
    void errorDeCampoDelServidor() {
        servicio.error = new ExcepcionServicioAcceso(CodigoError.CAMPO_NO_VALIDO, "identificador", null);

        ResultadoAcceso<Sesion> resultado = gestor.iniciarSesion("medico1", "Radio2026!");

        assertEquals("identificador", resultado.campoConError());
        assertFalse(resultado.sinConexion());
    }

    @Test
    @DisplayName("CP-CU23-C31: sin conexión con el servidor → resultado marcado como sin conexión")
    void sinConexion() {
        servicio.error = new ExcepcionServicioAcceso(CodigoError.SIN_CONEXION);

        ResultadoAcceso<Sesion> resultado = gestor.iniciarSesion("medico1", "Radio2026!");

        assertTrue(resultado.sinConexion());
        assertFalse(resultado.exito());
    }

    @Test
    @DisplayName("CP-CU23-C32: al entrar se descarta una sesión anterior que ya no valga")
    void descartaSesionAnterior() {
        SesionCliente.abrir(new Sesion("vieja", "otro", Rol.PACIENTE));
        servicio.error = new ExcepcionServicioAcceso(CodigoError.CREDENCIALES_INCORRECTAS);

        gestor.iniciarSesion("medico1", "mal");

        assertTrue(SesionCliente.sesion().isEmpty());
    }

    @Test
    @DisplayName("CP-CU23-C33: cerrar sesión avisa al servidor y deja el cliente sin sesión")
    void cierra() {
        SesionCliente.abrir(SESION);

        ResultadoAcceso<Void> resultado = gestor.cerrarSesion();

        assertTrue(resultado.exito());
        assertEquals(MensajesAcceso.SESION_CERRADA, resultado.mensaje());
        assertEquals(List.of("tok"), servicio.cerrados);
        assertTrue(SesionCliente.sesion().isEmpty());
    }

    @Test
    @DisplayName("CP-CU23-C34: si el servidor no responde al cerrar, el cliente se queda igualmente sin sesión")
    void cierraSinServidor() {
        SesionCliente.abrir(SESION);
        servicio.error = new ExcepcionServicioAcceso(CodigoError.SIN_CONEXION);

        ResultadoAcceso<Void> resultado = gestor.cerrarSesion();

        assertTrue(resultado.exito());
        assertTrue(SesionCliente.sesion().isEmpty());
    }

    @Test
    @DisplayName("CP-CU23-C35: cerrar sin sesión no llama al servidor")
    void cierraSinSesion() {
        assertTrue(gestor.cerrarSesion().exito());
        assertTrue(servicio.cerrados.isEmpty());
    }
}

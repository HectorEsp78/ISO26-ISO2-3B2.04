package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.io.IOException;

import org.junit.jupiter.api.*;

/** Pruebas del servicio de acceso por sockets contra un servidor simulado (CU23, DEC-162). */
class ServicioAccesoSocketTest {

    private static final DatosAcceso DATOS = new DatosAcceso("medico1", "Radio2026!");

    @AfterEach
    void limpiar() {
        SesionCliente.cerrar();
    }

    private static ServicioAccesoSocket conectar(ServidorSimuladoEstadisticas servidor) {
        ServicioEstadisticasSocket base = servidor.servicio();
        return new ServicioAccesoSocket(base.host(), base.puerto(), 2000);
    }

    @Test
    @DisplayName("CP-CU23-C04: iniciar sesión envía INICIAR_SESION y devuelve la sesión del servidor")
    void iniciarSesion() throws IOException {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;tok123;medico1;MEDICO")) {
            Sesion sesion = conectar(servidor).iniciarSesion(DATOS);

            assertEquals(new Sesion("tok123", "medico1", Rol.MEDICO), sesion);
            assertEquals("INICIAR_SESION;medico1;Radio2026!", servidor.peticion());
        }
    }

    @Test
    @DisplayName("CP-CU23-C05: el servidor responde con un error → ExcepcionServicioAcceso con su código y detalle")
    void errorDelServidor() throws IOException {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("ERROR;CUENTA_BLOQUEADA;12")) {
            ExcepcionServicioAcceso e = assertThrows(ExcepcionServicioAcceso.class,
                    () -> conectar(servidor).iniciarSesion(DATOS));

            assertEquals(CodigoError.CUENTA_BLOQUEADA, e.codigo());
            assertEquals("12", e.detalle());
        }
    }

    @Test
    @DisplayName("CP-CU23-C06: respuesta correcta con datos que no son una sesión → RESPUESTA_NO_VALIDA")
    void respuestaIncompleta() throws IOException {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;solo-un-campo")) {
            ExcepcionServicioAcceso e = assertThrows(ExcepcionServicioAcceso.class,
                    () -> conectar(servidor).iniciarSesion(DATOS));

            assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
        }
    }

    @Test
    @DisplayName("CP-CU23-C07: respuesta con un rol que no existe → RESPUESTA_NO_VALIDA")
    void rolDesconocido() throws IOException {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;tok;medico1;JEFE")) {
            ExcepcionServicioAcceso e = assertThrows(ExcepcionServicioAcceso.class,
                    () -> conectar(servidor).iniciarSesion(DATOS));

            assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
        }
    }

    @Test
    @DisplayName("CP-CU23-C08: línea que no sigue el protocolo → RESPUESTA_NO_VALIDA")
    void respuestaIlegible() throws IOException {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("hola")) {
            ExcepcionServicioAcceso e = assertThrows(ExcepcionServicioAcceso.class,
                    () -> conectar(servidor).iniciarSesion(DATOS));

            assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
        }
    }

    @Test
    @DisplayName("CP-CU23-C09: sin servidor → SIN_CONEXION")
    void sinServidor() throws IOException {
        ServicioEstadisticasSocket base = ServidorSimuladoEstadisticas.servicioSinServidor();
        ServicioAccesoSocket servicio = new ServicioAccesoSocket(base.host(), base.puerto(), 2000);

        ExcepcionServicioAcceso e = assertThrows(ExcepcionServicioAcceso.class, () -> servicio.iniciarSesion(DATOS));

        assertEquals(CodigoError.SIN_CONEXION, e.codigo());
    }

    @Test
    @DisplayName("CP-CU23-C10: cerrar sesión envía CERRAR_SESION con el token")
    void cerrarSesion() throws IOException {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK")) {
            conectar(servidor).cerrarSesion("tok123");

            assertEquals("CERRAR_SESION;tok123", servidor.peticion());
        }
    }

    @Test
    @DisplayName("CP-CU23-C11: con la sesión abierta, cualquier servicio por sockets envía el sobre SESION;token;…")
    void envuelveLasPeticiones() throws IOException {
        SesionCliente.abrir(new Sesion("tok123", "medico1", Rol.MEDICO));
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK")) {
            conectar(servidor).cerrarSesion("tok123");

            assertEquals("SESION;tok123;CERRAR_SESION;tok123", servidor.peticion());
        }
    }

    @Test
    @DisplayName("CP-CU23-C12: el servicio recuerda el host y el puerto")
    void hostYPuerto() {
        ServicioAccesoSocket servicio = new ServicioAccesoSocket("servidor.local", 6000);

        assertEquals("servidor.local", servicio.host());
        assertEquals(6000, servicio.puerto());
    }
}

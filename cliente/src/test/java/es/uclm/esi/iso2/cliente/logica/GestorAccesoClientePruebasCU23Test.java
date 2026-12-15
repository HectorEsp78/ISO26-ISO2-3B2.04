package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioAcceso;
import es.uclm.esi.iso2.cliente.servicio.ServicioAcceso;
import es.uclm.esi.iso2.cliente.servicio.SesionCliente;
import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas cruzadas de caja negra para {@link GestorAccesoCliente}, {@link MensajesAcceso} y {@link SesionCliente} (CU23).
 */
class GestorAccesoClientePruebasCU23Test {

    @BeforeEach
    @AfterEach
    void limpiarSesion() {
        SesionCliente.cerrar();
    }

    @Test
    @DisplayName("CP-CU23-12: Login recorta identificador, conserva contraseña, guarda SesionCliente y cierra sesión")
    void loginYCierreCorrectos() {
        ServicioAccesoStub stub = new ServicioAccesoStub();
        stub.sesionADevolver = new Sesion("tok-admin", "admin1", Rol.ADMINISTRADOR);
        GestorAccesoCliente gestor = new GestorAccesoCliente(stub);

        ResultadoAcceso<Sesion> login = gestor.iniciarSesion("  admin1  ", " Radio2026! ");
        assertTrue(login.exito());
        assertEquals("admin1", stub.ultimoDatos.identificador());
        assertEquals(" Radio2026! ", stub.ultimoDatos.contrasena());
        assertEquals("tok-admin", SesionCliente.sesion().orElseThrow().token());
        assertEquals("SESION;tok-admin;PING", SesionCliente.envolver("PING"));

        ResultadoAcceso<Void> cierre = gestor.cerrarSesion();
        assertTrue(cierre.exito());
        assertEquals(MensajesAcceso.SESION_CERRADA, cierre.mensaje());
        assertEquals("tok-admin", stub.ultimoTokenCerrado);
        assertTrue(SesionCliente.sesion().isEmpty());
        assertEquals("PING", SesionCliente.envolver("PING"));
    }

    @Test
    @DisplayName("CP-CU23-13: cerrarSesion sin sesión abierta no invoca al servidor")
    void cerrarSinSesionNoLlamaAlServidor() {
        ServicioAccesoStub stub = new ServicioAccesoStub();
        GestorAccesoCliente gestor = new GestorAccesoCliente(stub);

        ResultadoAcceso<Void> res = gestor.cerrarSesion();
        assertTrue(res.exito());
        assertEquals(0, stub.llamadasCerrar);
    }

    @Test
    @DisplayName("CP-CU23-32: Errores locales y de servicio traducidos correctamente por MensajesAcceso")
    void erroresLocalesYDeServicio() {
        ServicioAccesoStub stub = new ServicioAccesoStub();
        GestorAccesoCliente gestor = new GestorAccesoCliente(stub);

        // Error local: identificador vacío no invoca al servicio
        ResultadoAcceso<Sesion> vacio = gestor.iniciarSesion("   ", "Radio2026!");
        assertFalse(vacio.exito());
        assertEquals(ProtocoloAcceso.CAMPO_IDENTIFICADOR, vacio.campoConError());
        assertEquals(0, stub.llamadasLogin);

        // Credenciales incorrectas (RN-02: mensaje genérico)
        stub.errorEnLogin = new ExcepcionServicioAcceso(CodigoError.CREDENCIALES_INCORRECTAS);
        ResultadoAcceso<Sesion> cred = gestor.iniciarSesion("admin1", "Mala!");
        assertFalse(cred.exito());
        assertFalse(cred.sinConexion());
        assertEquals("Identificador o contraseña incorrectos.", cred.mensaje());

        // Cuenta bloqueada (1 min, 15 min y sin detalle)
        stub.errorEnLogin = new ExcepcionServicioAcceso(CodigoError.CUENTA_BLOQUEADA, "1", null);
        assertTrue(gestor.iniciarSesion("admin1", "Radio2026!").mensaje().contains("en 1 minuto"));
        assertTrue(MensajesAcceso.mensaje(CodigoError.CUENTA_BLOQUEADA, "15").contains("en 15 minutos"));
        assertTrue(MensajesAcceso.mensaje(CodigoError.CUENTA_BLOQUEADA, null).contains("más tarde"));

        // Cuenta desactivada y sesión no válida
        stub.errorEnLogin = new ExcepcionServicioAcceso(CodigoError.CUENTA_DESACTIVADA);
        assertTrue(gestor.iniciarSesion("baja1", "Radio2026!").mensaje().contains("desactivada"));
        assertTrue(MensajesAcceso.mensaje(CodigoError.SESION_NO_VALIDA, null).contains("sesión"));

        // Sin conexión
        stub.errorEnLogin = new ExcepcionServicioAcceso(CodigoError.SIN_CONEXION);
        ResultadoAcceso<Sesion> sinRed = gestor.iniciarSesion("admin1", "Radio2026!");
        assertFalse(sinRed.exito());
        assertTrue(sinRed.sinConexion());
    }

    @Test
    @DisplayName("CP-CU23-33: cerrarSesion limpia SesionCliente aunque el servidor falle con SIN_CONEXION (RN-06)")
    void cerrarSesionLimpiaLocalmenteAunqueFalleRed() {
        ServicioAccesoStub stub = new ServicioAccesoStub();
        stub.errorEnCerrar = new ExcepcionServicioAcceso(CodigoError.SIN_CONEXION);
        SesionCliente.abrir(new Sesion("tok-1", "medico1", Rol.MEDICO));
        GestorAccesoCliente gestor = new GestorAccesoCliente(stub);

        ResultadoAcceso<Void> res = gestor.cerrarSesion();
        assertTrue(res.exito());
        assertTrue(SesionCliente.sesion().isEmpty());
        assertEquals(1, stub.llamadasCerrar);
    }

    private static final class ServicioAccesoStub implements ServicioAcceso {
        Sesion sesionADevolver;
        ExcepcionServicioAcceso errorEnLogin;
        ExcepcionServicioAcceso errorEnCerrar;
        DatosAcceso ultimoDatos;
        String ultimoTokenCerrado;
        int llamadasLogin;
        int llamadasCerrar;

        @Override
        public Sesion iniciarSesion(DatosAcceso datos) {
            llamadasLogin++;
            ultimoDatos = datos;
            if (errorEnLogin != null) {
                throw errorEnLogin;
            }
            return sesionADevolver;
        }

        @Override
        public void cerrarSesion(String token) {
            llamadasCerrar++;
            ultimoTokenCerrado = token;
            if (errorEnCerrar != null) {
                throw errorEnCerrar;
            }
        }
    }
}

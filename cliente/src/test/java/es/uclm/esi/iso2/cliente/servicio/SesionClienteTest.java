package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;

import org.junit.jupiter.api.*;

/** Pruebas de la sesión que guarda el cliente (CU23, DEC-162). */
class SesionClienteTest {

    private static final Sesion SESION = new Sesion("tok", "medico1", Rol.MEDICO);

    @AfterEach
    void limpiar() {
        SesionCliente.cerrar();
    }

    @Test
    @DisplayName("CP-CU23-C01: sin sesión, la petición se envía igual que antes de CU23")
    void sinSesion() {
        assertTrue(SesionCliente.sesion().isEmpty());
        assertEquals("PING", SesionCliente.envolver("PING"));
    }

    @Test
    @DisplayName("CP-CU23-C02: con sesión, la petición va en el sobre SESION;token;petición")
    void conSesion() {
        SesionCliente.abrir(SESION);

        assertEquals(SESION, SesionCliente.sesion().orElseThrow());
        assertEquals("SESION;tok;PING;a;b", SesionCliente.envolver("PING;a;b"));
    }

    @Test
    @DisplayName("CP-CU23-C03: al cerrar, deja de haber sesión y de envolver")
    void cerrar() {
        SesionCliente.abrir(SESION);
        SesionCliente.cerrar();

        assertTrue(SesionCliente.sesion().isEmpty());
        assertEquals("PING", SesionCliente.envolver("PING"));
    }
}

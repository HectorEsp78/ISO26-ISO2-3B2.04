package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.*;

/** Pruebas de la elección del servicio de CU16 según la configuración (DEC-059). */
class FabricaServicioInformesOperativosTest {

    private Map<String, String> propiedades;

    @BeforeEach
    void setUp() {
        propiedades = new HashMap<>();
    }

    private ServicioInformesOperativos crear() {
        return FabricaServicioInformesOperativos.crear(propiedades::get);
    }

    @Test
    @DisplayName("CP-CU16-84: modo memoria → servicio en memoria")
    void modoMemoria() {
        // Preparar
        propiedades.put("radiodiagnostico.modo", "memoria");

        // Comprobar
        assertTrue(crear() instanceof ServicioInformesOperativosEnMemoria);
    }

    @Test
    @DisplayName("CP-CU16-85: sin configurar nada → sockets con localhost y el puerto 5050")
    void porDefecto() {
        // Ejecutar
        ServicioInformesOperativosSocket servicio = (ServicioInformesOperativosSocket) crear();

        // Comprobar
        assertEquals("localhost", servicio.host());
        assertEquals(5050, servicio.puerto());
    }

    @Test
    @DisplayName("CP-CU16-86: se usan el host y el puerto configurados, también los puertos 1 y 65535")
    void hostYPuertosValidos() {
        // Preparar
        propiedades.put("radiodiagnostico.host", "servidor.hospital");
        propiedades.put("radiodiagnostico.puerto", "1");

        // Ejecutar
        ServicioInformesOperativosSocket minimo = (ServicioInformesOperativosSocket) crear();
        propiedades.put("radiodiagnostico.puerto", "65535");
        ServicioInformesOperativosSocket maximo = (ServicioInformesOperativosSocket) crear();

        // Comprobar
        assertEquals("servidor.hospital", minimo.host());
        assertEquals(1, minimo.puerto());
        assertEquals(65535, maximo.puerto());
    }

    @Test
    @DisplayName("CP-CU16-87: modo desconocido → IllegalArgumentException")
    void modoDesconocido() {
        // Preparar
        propiedades.put("radiodiagnostico.modo", "nube");

        // Comprobar
        assertThrows(IllegalArgumentException.class, this::crear);
    }

    @Test
    @DisplayName("CP-CU16-88: puerto 0, 65536 o que no es un número → IllegalArgumentException")
    void puertosNoValidos() {
        propiedades.put("radiodiagnostico.puerto", "0");
        assertThrows(IllegalArgumentException.class, this::crear);
        propiedades.put("radiodiagnostico.puerto", "65536");
        assertThrows(IllegalArgumentException.class, this::crear);
        propiedades.put("radiodiagnostico.puerto", "abc");
        assertThrows(IllegalArgumentException.class, this::crear);
    }
}

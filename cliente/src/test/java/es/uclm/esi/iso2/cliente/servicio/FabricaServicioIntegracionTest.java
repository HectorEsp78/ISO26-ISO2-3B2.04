package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de la creación del servicio de integración (CU20) según las propiedades. */
class FabricaServicioIntegracionTest {

    @Test
    @DisplayName("CP-CU20-52: por defecto: socket a localhost y puerto por defecto")
    void porDefecto() {
        ServicioIntegracionSocket s = assertInstanceOf(ServicioIntegracionSocket.class,
                FabricaServicioIntegracion.crear(clave -> null));
        assertEquals("localhost", s.host());
        assertEquals(5050, s.puerto());
    }

    @Test
    @DisplayName("CP-CU20-53: host y puerto indicados")
    void hostYPuerto() {
        Map<String, String> p = Map.of("radiodiagnostico.host", "servidor", "radiodiagnostico.puerto", "6000");
        ServicioIntegracionSocket s = assertInstanceOf(ServicioIntegracionSocket.class,
                FabricaServicioIntegracion.crear(p::get));
        assertEquals("servidor", s.host());
        assertEquals(6000, s.puerto());
    }

    @Test
    @DisplayName("CP-CU20-54: modo memoria → datos de ejemplo")
    void memoria() {
        assertInstanceOf(ServicioIntegracionEnMemoria.class,
                FabricaServicioIntegracion.crear(Map.of("radiodiagnostico.modo", "memoria")::get));
    }

    @Test
    @DisplayName("CP-CU20-55: modo o puerto no válidos → IllegalArgumentException")
    void noValidos() {
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioIntegracion.crear(Map.of("radiodiagnostico.modo", "otro")::get));
        for (String puerto : new String[] {"abc", "0", "70000", "-1"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> FabricaServicioIntegracion.crear(Map.of("radiodiagnostico.puerto", puerto)::get), puerto);
        }
    }
}

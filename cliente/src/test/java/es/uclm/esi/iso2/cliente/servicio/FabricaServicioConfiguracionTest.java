package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de la creación del servicio de configuración según las propiedades. */
class FabricaServicioConfiguracionTest {

    @Test
    @DisplayName("Por defecto: socket a localhost y puerto por defecto")
    void porDefecto() {
        ServicioConfiguracionSocket s = assertInstanceOf(ServicioConfiguracionSocket.class,
                FabricaServicioConfiguracion.crear(clave -> null));
        assertEquals("localhost", s.host());
        assertEquals(5050, s.puerto());
    }

    @Test
    @DisplayName("Host y puerto indicados")
    void hostYPuerto() {
        Map<String, String> p = Map.of("radiodiagnostico.host", "servidor", "radiodiagnostico.puerto", "6000");
        ServicioConfiguracionSocket s = assertInstanceOf(ServicioConfiguracionSocket.class,
                FabricaServicioConfiguracion.crear(p::get));
        assertEquals("servidor", s.host());
        assertEquals(6000, s.puerto());
    }

    @Test
    @DisplayName("Modo memoria → datos de ejemplo")
    void memoria() {
        assertInstanceOf(ServicioConfiguracionEnMemoria.class,
                FabricaServicioConfiguracion.crear(Map.of("radiodiagnostico.modo", "memoria")::get));
    }

    @Test
    @DisplayName("Modo o puerto no válidos → IllegalArgumentException")
    void noValidos() {
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioConfiguracion.crear(Map.of("radiodiagnostico.modo", "otro")::get));
        for (String puerto : new String[] {"abc", "0", "70000", "-1"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> FabricaServicioConfiguracion.crear(Map.of("radiodiagnostico.puerto", puerto)::get), puerto);
        }
    }
}

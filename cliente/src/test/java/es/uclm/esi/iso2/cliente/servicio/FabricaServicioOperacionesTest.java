package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de la creación del servicio de operaciones en curso según las propiedades (CP-CU22-nn). */
class FabricaServicioOperacionesTest {

    @Test
    @DisplayName("CP-CU22-75: sin la propiedad del usuario → el de ejemplo; con ella → el indicado (DEC-111)")
    void usuario() {
        assertEquals("recepcion1", FabricaServicioOperaciones.usuario(clave -> null));
        assertEquals("recepcion1", FabricaServicioOperaciones.usuario(clave -> "  "));
        assertEquals("admin2", FabricaServicioOperaciones.usuario(Map.of("radiodiagnostico.usuario", " admin2 ")::get));
    }

    @Test
    @DisplayName("CP-CU22-76: por defecto, socket a localhost y puerto 5050; host y puerto indicados (1 y 65535)")
    void socket() {
        ServicioOperacionesSocket s = assertInstanceOf(ServicioOperacionesSocket.class,
                FabricaServicioOperaciones.crear(clave -> null));
        assertEquals("localhost", s.host());
        assertEquals(5050, s.puerto());
        ServicioOperacionesSocket otro = assertInstanceOf(ServicioOperacionesSocket.class,
                FabricaServicioOperaciones.crear(Map.of("radiodiagnostico.host", "srv", "radiodiagnostico.puerto", "65535")::get));
        assertEquals("srv", otro.host());
        assertEquals(65535, otro.puerto());
        assertEquals(1, assertInstanceOf(ServicioOperacionesSocket.class,
                FabricaServicioOperaciones.crear(Map.of("radiodiagnostico.puerto", "1")::get)).puerto());
    }

    @Test
    @DisplayName("CP-CU22-77: modo memoria → datos de ejemplo")
    void memoria() {
        assertInstanceOf(ServicioOperacionesEnMemoria.class,
                FabricaServicioOperaciones.crear(Map.of("radiodiagnostico.modo", "memoria")::get));
    }

    @Test
    @DisplayName("CP-CU22-78: modo o puerto no válidos (otro, abc, 0, 65536) → IllegalArgumentException")
    void noValidos() {
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioOperaciones.crear(Map.of("radiodiagnostico.modo", "otro")::get));
        for (String puerto : new String[] {"abc", "0", "65536"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> FabricaServicioOperaciones.crear(Map.of("radiodiagnostico.puerto", puerto)::get));
        }
    }
}

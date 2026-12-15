package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU20 (DEC-052) sobre {@link FabricaServicioIntegracion}: puertos en los límites,
 * propiedades con espacios o en blanco y valores que no son un puerto. Complementan a
 * {@code FabricaServicioIntegracionTest} (CP-CU20-52 a 55), que no se modifica.
 */
class FabricaServicioIntegracionPruebasCU20Test {

    private static ServicioIntegracionSocket socket(Map<String, String> propiedades) {
        return assertInstanceOf(ServicioIntegracionSocket.class, FabricaServicioIntegracion.crear(propiedades::get));
    }

    @Test
    @DisplayName("CP-CU20-195: puertos 1 y 65535, modo « memoria » con espacios y host y puerto en blanco → socket con ese puerto; memoria; valores por defecto")
    void cp195ValoresValidosYLimites() {
        assertEquals(1, socket(Map.of("radiodiagnostico.puerto", "1")).puerto());
        assertEquals(65535, socket(Map.of("radiodiagnostico.puerto", "65535")).puerto());

        assertInstanceOf(ServicioIntegracionEnMemoria.class,
                FabricaServicioIntegracion.crear(Map.of("radiodiagnostico.modo", " memoria ")::get));

        ServicioIntegracionSocket enBlanco = socket(Map.of("radiodiagnostico.host", "  ", "radiodiagnostico.puerto", " "));
        assertEquals("localhost", enBlanco.host());
        assertEquals(5050, enBlanco.puerto());
    }

    @Test
    @DisplayName("CP-CU20-199: puertos 0, 65536, -1, «abc» y «8080.5» → IllegalArgumentException")
    void cp199PuertosNoValidos() {
        for (String puerto : new String[] {"0", "65536", "-1", "abc", "8080.5"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> FabricaServicioIntegracion.crear(Map.of("radiodiagnostico.puerto", puerto)::get),
                    "puerto " + puerto);
        }
    }
}

package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

import org.junit.jupiter.api.*;

/** Pruebas de la creación del servicio de CU23 según la configuración (DEC-059). */
class FabricaServicioAccesoTest {

    @Test
    @DisplayName("CP-CU23-C41: modo memoria → acceso simulado")
    void modoMemoria() {
        Map<String, String> p = Map.of("radiodiagnostico.modo", "memoria");

        assertInstanceOf(ServicioAccesoEnMemoria.class, FabricaServicioAcceso.crear(p::get));
    }

    @Test
    @DisplayName("CP-CU23-C42: sin propiedades → socket a localhost:5050")
    void porDefecto() {
        ServicioAccesoSocket servicio = (ServicioAccesoSocket) FabricaServicioAcceso.crear(Map.<String, String>of()::get);

        assertEquals("localhost", servicio.host());
        assertEquals(5050, servicio.puerto());
    }

    @Test
    @DisplayName("CP-CU23-C43: host y puerto indicados → los usa")
    void hostYPuerto() {
        Map<String, String> p = Map.of("radiodiagnostico.host", "servidor.local", "radiodiagnostico.puerto", "6000");

        ServicioAccesoSocket servicio = (ServicioAccesoSocket) FabricaServicioAcceso.crear(p::get);

        assertEquals("servidor.local", servicio.host());
        assertEquals(6000, servicio.puerto());
    }

    @Test
    @DisplayName("CP-CU23-C44: configuración no válida → IllegalArgumentException")
    void noValida() {
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioAcceso.crear(Map.of("radiodiagnostico.modo", "fichero")::get));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioAcceso.crear(Map.of("radiodiagnostico.puerto", "abc")::get));
    }
}

package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;

class FabricaServicioInformesTest {

    private static UnaryOperator<String> config(Map<String, String> valores) {
        return valores::get;
    }

    @Test
    void porDefectoUsaSockets() {
        ServicioInformesSocket s = assertInstanceOf(ServicioInformesSocket.class,
                FabricaServicioInformes.crear(config(Map.of())));
        assertEquals("localhost", s.host());
        assertEquals(5050, s.puerto());
    }

    @Test
    void socketConHostPuertoYMedico() {
        ServicioInformesSocket s = assertInstanceOf(ServicioInformesSocket.class, FabricaServicioInformes.crear(
                config(Map.of("radiodiagnostico.host", " servidor ", "radiodiagnostico.puerto", "6000",
                        "radiodiagnostico.modo", "socket", "radiodiagnostico.medico", "MED7"))));
        assertEquals("servidor", s.host());
        assertEquals(6000, s.puerto());
    }

    @Test
    void modoMemoria() {
        assertInstanceOf(ServicioInformesEnMemoria.class,
                FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.modo", "memoria"))));
    }

    @Test
    void configuracionNoValida() {
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.modo", "nube"))));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.puerto", "abc"))));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.puerto", "0"))));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.puerto", "70000"))));
    }
}

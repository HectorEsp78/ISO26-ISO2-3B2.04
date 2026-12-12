package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import java.util.Properties;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU15 sobre la selección de servicio por configuración. Caso CP-CU15-49. */
class FabricaServicioListasEsperaPruebasCU15Test {

    private static UnaryOperator<String> config(Map<String, String> valores) {
        return valores::get;
    }

    @Test
    @DisplayName("CP-CU15-49: modo memoria crea el servicio en memoria y modo socket (o sin modo) el de sockets con host y puerto")
    void seleccionaElServicio() {
        assertInstanceOf(ServicioListasEsperaEnMemoria.class,
                FabricaServicioListasEspera.crear(config(Map.of("radiodiagnostico.modo", "memoria"))));
        ServicioListasEsperaSocket socket = assertInstanceOf(ServicioListasEsperaSocket.class,
                FabricaServicioListasEspera.crear(config(Map.of("radiodiagnostico.modo", "socket",
                        "radiodiagnostico.host", "servidor.local", "radiodiagnostico.puerto", "5555"))));
        assertEquals("servidor.local", socket.host());
        assertEquals(5555, socket.puerto());
        assertInstanceOf(ServicioListasEsperaSocket.class, FabricaServicioListasEspera.crear(config(Map.of())));
        Properties propiedades = new Properties();
        propiedades.setProperty("radiodiagnostico.modo", "memoria");
        assertInstanceOf(ServicioListasEsperaEnMemoria.class, FabricaServicioListasEspera.crear(propiedades));
    }

    @Test
    @DisplayName("CP-CU15-49: un modo desconocido o un puerto no válido lanzan IllegalArgumentException")
    void configuracionNoValida() {
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioListasEspera.crear(config(Map.of("radiodiagnostico.modo", "otro"))));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioListasEspera.crear(config(Map.of("radiodiagnostico.puerto", "abc"))));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioListasEspera.crear(config(Map.of("radiodiagnostico.puerto", "70000"))));
    }
}

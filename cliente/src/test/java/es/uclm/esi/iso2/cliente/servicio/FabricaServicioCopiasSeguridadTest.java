package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

import org.junit.jupiter.api.*;

/** Prueba la creación del servicio de CU24 según la configuración del cliente (DEC-059). */
class FabricaServicioCopiasSeguridadTest {

    @Test
    @DisplayName("CP-CU24-62: modo memoria, modo socket con host y puerto, y modo o puerto no válidos")
    void segunLaConfiguracion() {
        // Ejecutar
        ServicioCopiasSeguridad memoria = FabricaServicioCopiasSeguridad.crear(
                Map.of(FabricaServicio.PROPIEDAD_MODO, FabricaServicio.MODO_MEMORIA)::get);
        ServicioCopiasSeguridad socket = FabricaServicioCopiasSeguridad.crear(Map.of(
                FabricaServicio.PROPIEDAD_HOST, "servidor.example", FabricaServicio.PROPIEDAD_PUERTO, "6060")::get);

        // Comprobar
        assertInstanceOf(ServicioCopiasSeguridadEnMemoria.class, memoria);
        ServicioCopiasSeguridadSocket porSocket = assertInstanceOf(ServicioCopiasSeguridadSocket.class, socket);
        assertEquals("servidor.example", porSocket.host());
        assertEquals(6060, porSocket.puerto());
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioCopiasSeguridad.crear(
                Map.of(FabricaServicio.PROPIEDAD_MODO, "otro")::get));
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioCopiasSeguridad.crear(
                Map.of(FabricaServicio.PROPIEDAD_PUERTO, "abc")::get));
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioCopiasSeguridad.crear(
                Map.of(FabricaServicio.PROPIEDAD_PUERTO, "70000")::get));
    }
}

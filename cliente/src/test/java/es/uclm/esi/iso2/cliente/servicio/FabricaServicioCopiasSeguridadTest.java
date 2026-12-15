package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.protocolo.Protocolo;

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

    @Test
    @DisplayName("CP-CU24-68: puerto 0 → IllegalArgumentException (el rango válido es 1 a 65535)")
    void puertoCero() {
        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioCopiasSeguridad.crear(
                Map.of(FabricaServicio.PROPIEDAD_PUERTO, "0")::get));
    }

    @Test
    @DisplayName("CP-CU24-69: sin propiedades o con valores en blanco usa modo socket, localhost y el puerto por defecto")
    void valoresPorDefecto() {
        // Ejecutar
        ServicioCopiasSeguridad sinPropiedades = FabricaServicioCopiasSeguridad.crear(Map.<String, String>of()::get);
        ServicioCopiasSeguridad enBlanco = FabricaServicioCopiasSeguridad.crear(Map.of(
                FabricaServicio.PROPIEDAD_HOST, "  ", FabricaServicio.PROPIEDAD_PUERTO, " ")::get);

        // Comprobar
        for (ServicioCopiasSeguridad servicio : java.util.List.of(sinPropiedades, enBlanco)) {
            ServicioCopiasSeguridadSocket porSocket = assertInstanceOf(ServicioCopiasSeguridadSocket.class, servicio);
            assertEquals("localhost", porSocket.host());
            assertEquals(Protocolo.PUERTO_POR_DEFECTO, porSocket.puerto());
        }
    }
}

package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.protocolo.Protocolo;

import java.util.Map;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FabricaServicioAuditoriaTest {

    private static UnaryOperator<String> props(String... clavesYValores) {
        Map<String, String> valores = new java.util.HashMap<>();
        for (int i = 0; i < clavesYValores.length; i += 2) {
            valores.put(clavesYValores[i], clavesYValores[i + 1]);
        }
        return valores::get;
    }

    @Test
    @DisplayName("CP-CU19-51: el modo memoria devuelve el servicio en memoria")
    void memoria() {
        assertInstanceOf(ServicioAuditoriaEnMemoria.class,
                FabricaServicioAuditoria.crear(props(FabricaServicio.PROPIEDAD_MODO,
                        FabricaServicio.MODO_MEMORIA)));
    }

    @Test
    @DisplayName("CP-CU19-52: el modo por defecto es socket en localhost y el puerto del protocolo")
    void socketPorDefecto() {
        ServicioAuditoriaSocket servicio = assertInstanceOf(ServicioAuditoriaSocket.class,
                FabricaServicioAuditoria.crear(props()));
        assertEquals("localhost", servicio.host());
        assertEquals(Protocolo.PUERTO_POR_DEFECTO, servicio.puerto());
    }

    @Test
    @DisplayName("CP-CU19-53: host y puerto se leen de las propiedades y se validan")
    void socketPersonalizado() {
        ServicioAuditoriaSocket servicio = assertInstanceOf(ServicioAuditoriaSocket.class,
                FabricaServicioAuditoria.crear(props(FabricaServicio.PROPIEDAD_HOST, "192.0.2.10",
                        FabricaServicio.PROPIEDAD_PUERTO, "6123")));
        assertEquals("192.0.2.10", servicio.host());
        assertEquals(6123, servicio.puerto());

        assertThrows(IllegalArgumentException.class, () -> FabricaServicioAuditoria.crear(
                props(FabricaServicio.PROPIEDAD_MODO, "otro")));
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioAuditoria.crear(
                props(FabricaServicio.PROPIEDAD_PUERTO, "cero")));
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioAuditoria.crear(
                props(FabricaServicio.PROPIEDAD_PUERTO, "0")));
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioAuditoria.crear(
                props(FabricaServicio.PROPIEDAD_PUERTO, "65536")));
    }
}

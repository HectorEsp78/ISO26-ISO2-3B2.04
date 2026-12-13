package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.protocolo.Protocolo;

import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU07 sobre {@link FabricaServicioSeguimientos} (DEC-084): modo memoria, valores
 * por defecto de sockets y rechazo de configuraciones no válidas. Casos {@code CP-CU07-131..133}.
 */
class FabricaServicioSeguimientosPruebasCU07Test {

    private static IServicioSeguimientos crear(Map<String, String> propiedades) {
        return FabricaServicioSeguimientos.crear(propiedades::get);
    }

    @Test
    @DisplayName("CP-CU07-131: modo memoria devuelve el servicio en memoria con los datos de ejemplo")
    void cp131() {
        IServicioSeguimientos s = crear(Map.of(FabricaServicio.PROPIEDAD_MODO, FabricaServicio.MODO_MEMORIA));
        ServicioSeguimientosEnMemoria memoria = assertInstanceOf(ServicioSeguimientosEnMemoria.class, s);
        assertEquals(2, memoria.buscarSeguimientos("MED-001", null).size());
        Properties props = new Properties();
        props.setProperty(FabricaServicio.PROPIEDAD_MODO, FabricaServicio.MODO_MEMORIA);
        assertInstanceOf(ServicioSeguimientosEnMemoria.class, FabricaServicioSeguimientos.crear(props));
    }

    @Test
    @DisplayName("CP-CU07-132: sin propiedades usa sockets contra localhost:5050 y respeta host y puerto configurados")
    void cp132() {
        ServicioSeguimientosSocket porDefecto = assertInstanceOf(ServicioSeguimientosSocket.class, crear(Map.of()));
        assertEquals("localhost", porDefecto.host());
        assertEquals(Protocolo.PUERTO_POR_DEFECTO, porDefecto.puerto());
        ServicioSeguimientosSocket configurado = assertInstanceOf(ServicioSeguimientosSocket.class, crear(Map.of(
                FabricaServicio.PROPIEDAD_HOST, " 192.168.1.10 ", FabricaServicio.PROPIEDAD_PUERTO, "6000")));
        assertEquals("192.168.1.10", configurado.host());
        assertEquals(6000, configurado.puerto());
    }

    @Test
    @DisplayName("CP-CU07-133: modo desconocido, puerto no numérico o fuera de 1..65535 → IllegalArgumentException")
    void cp133() {
        assertThrows(IllegalArgumentException.class, () -> crear(Map.of(FabricaServicio.PROPIEDAD_MODO, "nube")));
        assertThrows(IllegalArgumentException.class, () -> crear(Map.of(FabricaServicio.PROPIEDAD_PUERTO, "abc")));
        assertThrows(IllegalArgumentException.class, () -> crear(Map.of(FabricaServicio.PROPIEDAD_PUERTO, "0")));
        assertThrows(IllegalArgumentException.class, () -> crear(Map.of(FabricaServicio.PROPIEDAD_PUERTO, "65536")));
    }
}

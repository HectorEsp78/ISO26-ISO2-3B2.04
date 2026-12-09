package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;

import java.util.Map;

import org.junit.jupiter.api.Test;

class FabricaServicioAgendasTest {

    @Test
    void porDefectoUsaElServidorLocal() {
        ServicioAgendasSocket servicio = assertInstanceOf(ServicioAgendasSocket.class,
                FabricaServicioAgendas.crear(clave -> null));
        assertEquals("localhost", servicio.host());
        assertEquals(Protocolo.PUERTO_POR_DEFECTO, servicio.puerto());
    }

    @Test
    void usaElServidorIndicado() {
        Map<String, String> config = Map.of(FabricaServicio.PROPIEDAD_HOST, "192.168.1.10",
                FabricaServicio.PROPIEDAD_PUERTO, "6000");
        ServicioAgendasSocket servicio = assertInstanceOf(ServicioAgendasSocket.class,
                FabricaServicioAgendas.crear(config::get));
        assertEquals("192.168.1.10", servicio.host());
        assertEquals(6000, servicio.puerto());
    }

    @Test
    void modoSinServidor() {
        Map<String, String> config = Map.of(FabricaServicio.PROPIEDAD_MODO, FabricaServicio.MODO_MEMORIA);
        assertInstanceOf(ServicioAgendasEnMemoria.class, FabricaServicioAgendas.crear(config::get));
    }

    @Test
    void configuracionNoValida() {
        Map<String, String> config = Map.of(FabricaServicio.PROPIEDAD_PUERTO, "abc");
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioAgendas.crear(config::get));
    }

    @Test
    void excepcionConDetalle() {
        ExcepcionServicioAgendas e = new ExcepcionServicioAgendas(CodigoError.CAMPO_NO_VALIDO, "fecha");
        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("fecha", e.detalle());
        assertEquals("CAMPO_NO_VALIDO (fecha)", e.getMessage());
    }
}

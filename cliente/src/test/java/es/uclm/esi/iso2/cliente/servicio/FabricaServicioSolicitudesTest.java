package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;

import java.util.Map;

import org.junit.jupiter.api.Test;

class FabricaServicioSolicitudesTest {

    private static ServicioSolicitudes crear(Map<String, String> propiedades) {
        return FabricaServicioSolicitudes.crear(propiedades::get);
    }

    @Test
    void porDefectoUsaSocketsEnLocalhost5050() {
        ServicioSolicitudesSocket s = assertInstanceOf(ServicioSolicitudesSocket.class, crear(Map.of()));
        assertEquals("localhost", s.host());
        assertEquals(Protocolo.PUERTO_POR_DEFECTO, s.puerto());
    }

    @Test
    void hostYPuertoConfigurados() {
        ServicioSolicitudesSocket s = assertInstanceOf(ServicioSolicitudesSocket.class, crear(Map.of(
                FabricaServicio.PROPIEDAD_HOST, " 192.168.1.10 ",
                FabricaServicio.PROPIEDAD_PUERTO, "6000")));
        assertEquals("192.168.1.10", s.host());
        assertEquals(6000, s.puerto());
    }

    @Test
    void valoresEnBlancoUsanLosDePorDefecto() {
        ServicioSolicitudesSocket s = assertInstanceOf(ServicioSolicitudesSocket.class, crear(Map.of(
                FabricaServicio.PROPIEDAD_HOST, "   ",
                FabricaServicio.PROPIEDAD_PUERTO, " ")));
        assertEquals("localhost", s.host());
        assertEquals(Protocolo.PUERTO_POR_DEFECTO, s.puerto());
    }

    @Test
    void puertosEnLosLimites() {
        assertEquals(1, assertInstanceOf(ServicioSolicitudesSocket.class,
                crear(Map.of(FabricaServicio.PROPIEDAD_PUERTO, "1"))).puerto());
        assertEquals(65535, assertInstanceOf(ServicioSolicitudesSocket.class,
                crear(Map.of(FabricaServicio.PROPIEDAD_PUERTO, "65535"))).puerto());
    }

    @Test
    void modoMemoria() {
        ServicioSolicitudes s = assertInstanceOf(ServicioSolicitudesEnMemoria.class,
                crear(Map.of(FabricaServicio.PROPIEDAD_MODO, FabricaServicio.MODO_MEMORIA)));
        assertEquals(5, s.listarTiposPruebaActivos().size());
        assertEquals(2, s.buscar(FabricaServicioSolicitudes.MEDICO_POR_DEFECTO, null).size());
    }

    @Test
    void configuracionNoValida() {
        assertThrows(IllegalArgumentException.class,
                () -> crear(Map.of(FabricaServicio.PROPIEDAD_MODO, "otro")));
        assertThrows(IllegalArgumentException.class,
                () -> crear(Map.of(FabricaServicio.PROPIEDAD_PUERTO, "abc")));
        assertThrows(IllegalArgumentException.class,
                () -> crear(Map.of(FabricaServicio.PROPIEDAD_PUERTO, "0")));
        assertThrows(IllegalArgumentException.class,
                () -> crear(Map.of(FabricaServicio.PROPIEDAD_PUERTO, "65536")));
    }

    @Test
    void idMedico() {
        assertEquals("medico1", FabricaServicioSolicitudes.idMedico(Map.<String, String>of()::get));
        assertEquals("ana", FabricaServicioSolicitudes.idMedico(
                Map.of(FabricaServicioSolicitudes.PROPIEDAD_MEDICO, " ana ")::get));
        assertEquals("medico1", FabricaServicioSolicitudes.idMedico(
                Map.of(FabricaServicioSolicitudes.PROPIEDAD_MEDICO, "   ")::get));
    }

    @Test
    void excepcionConYSinDetalle() {
        ExcepcionServicioSolicitudes sinDetalle = new ExcepcionServicioSolicitudes(CodigoError.ERROR_INTERNO);
        assertEquals("ERROR_INTERNO", sinDetalle.getMessage());
        assertEquals(CodigoError.ERROR_INTERNO, sinDetalle.codigo());
        assertNull(sinDetalle.detalle());

        ExcepcionServicioSolicitudes conDetalle = new ExcepcionServicioSolicitudes(
                CodigoError.CAMPO_NO_VALIDO, "dni", new RuntimeException("causa"));
        assertEquals("CAMPO_NO_VALIDO (dni)", conDetalle.getMessage());
        assertEquals(CodigoError.CAMPO_NO_VALIDO, conDetalle.codigo());
        assertEquals("dni", conDetalle.detalle());
    }
}

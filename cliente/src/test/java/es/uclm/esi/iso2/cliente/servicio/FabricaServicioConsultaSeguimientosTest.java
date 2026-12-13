package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FabricaServicioConsultaSeguimientosTest {

    @Test
    @DisplayName("CP-CU05-51/52: modo memoria y valores por defecto de socket")
    void modos() {
        assertInstanceOf(ServicioConsultaSeguimientosEnMemoria.class,
                FabricaServicioConsultaSeguimientos.crear(propiedades(Map.of(
                        FabricaServicio.PROPIEDAD_MODO, FabricaServicio.MODO_MEMORIA))));

        ServicioConsultaSeguimientosSocket socket = assertInstanceOf(ServicioConsultaSeguimientosSocket.class,
                FabricaServicioConsultaSeguimientos.crear(propiedades(Map.of())));
        assertEquals("localhost", socket.host());
        assertEquals(5050, socket.puerto());
    }

    @Test
    @DisplayName("CP-CU05-53: modo desconocido, puerto no numérico o fuera de rango -> IllegalArgumentException")
    void configuracionNoValida() {
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioConsultaSeguimientos.crear(
                propiedades(Map.of(FabricaServicio.PROPIEDAD_MODO, "otro"))));
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioConsultaSeguimientos.crear(
                propiedades(Map.of(FabricaServicio.PROPIEDAD_PUERTO, "abc"))));
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioConsultaSeguimientos.crear(
                propiedades(Map.of(FabricaServicio.PROPIEDAD_PUERTO, "70000"))));
    }

    @Test
    @DisplayName("dniPaciente: lee la propiedad o devuelve cadena vacía")
    void dniPaciente() {
        assertEquals("12345678Z", FabricaServicioConsultaSeguimientos.dniPaciente(
                propiedades(Map.of(FabricaServicioConsultaSeguimientos.PROPIEDAD_PACIENTE, "12345678Z"))));
        assertEquals("", FabricaServicioConsultaSeguimientos.dniPaciente(propiedades(Map.of())));
    }

    private static UnaryOperator<String> propiedades(Map<String, String> valores) {
        return valores::get;
    }
}

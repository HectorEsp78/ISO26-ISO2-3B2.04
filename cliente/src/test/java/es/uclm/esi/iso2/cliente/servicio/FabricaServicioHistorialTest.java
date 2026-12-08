package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de la creación del servicio del historial según las propiedades. */
class FabricaServicioHistorialTest {

    @Test
    @DisplayName("Por defecto: socket a localhost y puerto por defecto")
    void porDefecto() {
        ServicioHistorialSocket s = assertInstanceOf(ServicioHistorialSocket.class,
                FabricaServicioHistorial.crear(clave -> null));
        assertEquals("localhost", s.host());
        assertEquals(5050, s.puerto());
    }

    @Test
    @DisplayName("Host y puerto indicados")
    void hostYPuerto() {
        Map<String, String> p = Map.of("radiodiagnostico.host", "servidor", "radiodiagnostico.puerto", "6000");
        ServicioHistorialSocket s = assertInstanceOf(ServicioHistorialSocket.class,
                FabricaServicioHistorial.crear(p::get));
        assertEquals("servidor", s.host());
        assertEquals(6000, s.puerto());
    }

    @Test
    @DisplayName("Modo memoria → datos de ejemplo")
    void memoria() {
        assertInstanceOf(ServicioHistorialEnMemoria.class,
                FabricaServicioHistorial.crear(Map.of("radiodiagnostico.modo", "memoria")::get));
    }

    @Test
    @DisplayName("Modo o puerto no válidos → IllegalArgumentException")
    void noValidos() {
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioHistorial.crear(Map.of("radiodiagnostico.modo", "otro")::get));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioHistorial.crear(Map.of("radiodiagnostico.puerto", "abc")::get));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioHistorial.crear(Map.of("radiodiagnostico.puerto", "0")::get));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioHistorial.crear(Map.of("radiodiagnostico.puerto", "70000")::get));
    }

    @Test
    @DisplayName("DNI del paciente: el indicado (sin espacios) o vacío")
    void dniPaciente() {
        assertEquals("12345678Z",
                FabricaServicioHistorial.dniPaciente(Map.of("radiodiagnostico.paciente", " 12345678Z ")::get));
        assertEquals("", FabricaServicioHistorial.dniPaciente(clave -> null));
        assertEquals("", FabricaServicioHistorial.dniPaciente(Map.of("radiodiagnostico.paciente", "  ")::get));
    }
}

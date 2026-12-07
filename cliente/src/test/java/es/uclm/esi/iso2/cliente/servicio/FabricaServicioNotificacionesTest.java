package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de la creación del servicio de notificaciones según las propiedades (CP-CU02-nn). */
class FabricaServicioNotificacionesTest {

    @Test
    @DisplayName("CP-CU02-27: sin la propiedad del paciente → DNI por defecto; con ella → el indicado (RN-09)")
    void dniDelPaciente() {
        assertEquals("12345678Z", FabricaServicioNotificaciones.dniPaciente(clave -> null));
        assertEquals("12345678Z", FabricaServicioNotificaciones.dniPaciente(clave -> "   "));
        assertEquals("11111111H", FabricaServicioNotificaciones.dniPaciente(
                Map.of("radiodiagnostico.paciente", " 11111111H ")::get));
    }

    @Test
    @DisplayName("CP-CU02-88: por defecto, socket a localhost y puerto por defecto")
    void porDefecto() {
        ServicioNotificacionesSocket s = assertInstanceOf(ServicioNotificacionesSocket.class,
                FabricaServicioNotificaciones.crear(clave -> null));
        assertEquals("localhost", s.host());
        assertEquals(5050, s.puerto());
    }

    @Test
    @DisplayName("CP-CU02-89: host y puerto indicados (incluido el máximo 65535 y el mínimo 1)")
    void hostYPuerto() {
        Map<String, String> p = Map.of("radiodiagnostico.host", "servidor", "radiodiagnostico.puerto", "65535");
        ServicioNotificacionesSocket s = assertInstanceOf(ServicioNotificacionesSocket.class,
                FabricaServicioNotificaciones.crear(p::get));
        assertEquals("servidor", s.host());
        assertEquals(65535, s.puerto());
        assertEquals(1, assertInstanceOf(ServicioNotificacionesSocket.class,
                FabricaServicioNotificaciones.crear(Map.of("radiodiagnostico.puerto", "1")::get)).puerto());
    }

    @Test
    @DisplayName("CP-CU02-90: modo memoria → datos de ejemplo")
    void memoria() {
        assertInstanceOf(ServicioNotificacionesEnMemoria.class,
                FabricaServicioNotificaciones.crear(Map.of("radiodiagnostico.modo", "memoria")::get));
    }

    @Test
    @DisplayName("CP-CU02-91: modo o puerto no válidos (otro, abc, 0, 65536) → IllegalArgumentException")
    void noValidos() {
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioNotificaciones.crear(Map.of("radiodiagnostico.modo", "otro")::get));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioNotificaciones.crear(Map.of("radiodiagnostico.puerto", "abc")::get));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioNotificaciones.crear(Map.of("radiodiagnostico.puerto", "0")::get));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioNotificaciones.crear(Map.of("radiodiagnostico.puerto", "65536")::get));
    }
}

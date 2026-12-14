package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

import org.junit.jupiter.api.*;

/** Pruebas de la creación del servicio de CU11 según la configuración (DEC-059). */
class FabricaServicioEstadisticasTest {

    @Test
    @DisplayName("CP-CU11-56: modo memoria → datos de ejemplo del médico indicado")
    void modoMemoria() {
        Map<String, String> p = Map.of("radiodiagnostico.modo", "memoria", "radiodiagnostico.medico", "medico7");

        assertInstanceOf(ServicioEstadisticasEnMemoria.class, FabricaServicioEstadisticas.crear(p::get));
        assertEquals("medico7", FabricaServicioEstadisticas.idMedico(p::get));
    }

    @Test
    @DisplayName("CP-CU11-57: sin propiedades → socket a localhost:5050 y médico medico1")
    void porDefecto() {
        Map<String, String> p = Map.of();

        ServicioEstadisticasSocket servicio = (ServicioEstadisticasSocket) FabricaServicioEstadisticas.crear(p::get);

        assertEquals("localhost", servicio.host());
        assertEquals(5050, servicio.puerto());
        assertEquals("medico1", FabricaServicioEstadisticas.idMedico(p::get));
    }

    @Test
    @DisplayName("CP-CU11-58: modo desconocido, puerto no numérico o fuera de rango → IllegalArgumentException")
    void configuracionNoValida() {
        Map<String, String> modo = Map.of("radiodiagnostico.modo", "fichero");
        Map<String, String> letras = Map.of("radiodiagnostico.puerto", "abc");
        Map<String, String> cero = Map.of("radiodiagnostico.puerto", "0");
        Map<String, String> grande = Map.of("radiodiagnostico.puerto", "70000");

        assertThrows(IllegalArgumentException.class, () -> FabricaServicioEstadisticas.crear(modo::get));
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioEstadisticas.crear(letras::get));
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioEstadisticas.crear(cero::get));
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioEstadisticas.crear(grande::get));
    }

    @Test
    @DisplayName("CP-CU21-45: crearGlobales en modo memoria → servicio de ejemplo")
    void globalesEnMemoria() {
        Map<String, String> p = Map.of("radiodiagnostico.modo", "memoria");

        assertInstanceOf(ServicioEstadisticasGlobalesEnMemoria.class, FabricaServicioEstadisticas.crearGlobales(p::get));
    }

    @Test
    @DisplayName("CP-CU21-46: crearGlobales sin propiedades → socket a localhost:5050; modo desconocido o puerto no válido → IllegalArgumentException")
    void globalesPorDefectoYNoValido() {
        Map<String, String> vacio = Map.of();
        Map<String, String> modo = Map.of("radiodiagnostico.modo", "fichero");
        Map<String, String> puerto = Map.of("radiodiagnostico.puerto", "abc");

        ServicioEstadisticasGlobalesSocket servicio =
                (ServicioEstadisticasGlobalesSocket) FabricaServicioEstadisticas.crearGlobales(vacio::get);

        assertEquals("localhost", servicio.host());
        assertEquals(5050, servicio.puerto());
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioEstadisticas.crearGlobales(modo::get));
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioEstadisticas.crearGlobales(puerto::get));
    }
}

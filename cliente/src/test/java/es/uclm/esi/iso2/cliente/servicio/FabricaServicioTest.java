package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Casos FS-01 a FS-04 del plan de pruebas del CU12 (docs/pruebas/CU12).
 */
class FabricaServicioTest {

    private Map<String, String> propiedades;

    @BeforeEach
    void setUp() {
        propiedades = new HashMap<>();
    }

    @AfterEach
    void tearDown() {
        propiedades = null;
    }

    @Test
    @DisplayName("FS-01 · Sin propiedades se crea el servicio por sockets a localhost:5050")
    void valoresPorDefecto() {
        // Ejecutar
        ServicioPacientes servicio = FabricaServicio.crear(propiedades::get);
        // Comprobar
        assertTrue(servicio instanceof ServicioPacientesSocket);
        ServicioPacientesSocket socket = (ServicioPacientesSocket) servicio;
        assertAll(
                () -> assertEquals("localhost", socket.host()),
                () -> assertEquals(5050, socket.puerto()));
    }

    @Test
    @DisplayName("FS-02 · Modo memoria, modo socket con espacios y un modo desconocido")
    void modos() {
        // Preparar
        Map<String, String> memoria = Map.of(FabricaServicio.PROPIEDAD_MODO, "memoria");
        Map<String, String> socket = Map.of(FabricaServicio.PROPIEDAD_MODO, "  socket  ");
        Map<String, String> ftp = Map.of(FabricaServicio.PROPIEDAD_MODO, "ftp");
        // Ejecutar y comprobar
        assertAll(
                () -> assertTrue(FabricaServicio.crear(memoria::get) instanceof ServicioPacientesEnMemoria),
                () -> assertTrue(FabricaServicio.crear(socket::get) instanceof ServicioPacientesSocket),
                () -> assertThrows(IllegalArgumentException.class, () -> FabricaServicio.crear(ftp::get)));
    }

    @Test
    @DisplayName("FS-03 · Host y puerto indicados en las propiedades")
    void hostYPuerto() {
        // Preparar
        propiedades.put(FabricaServicio.PROPIEDAD_HOST, "servidor");
        propiedades.put(FabricaServicio.PROPIEDAD_PUERTO, "6000");
        // Ejecutar
        ServicioPacientesSocket socket = (ServicioPacientesSocket) FabricaServicio.crear(propiedades::get);
        // Comprobar
        assertAll(
                () -> assertEquals("servidor", socket.host()),
                () -> assertEquals(6000, socket.puerto()));
    }

    @Test
    @DisplayName("FS-04 · Puerto 0, 1, 65535, 65536 y no numérico")
    void puertoValoresLimite() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> conPuerto("0")),
                () -> assertEquals(1, conPuerto("1").puerto()),
                () -> assertEquals(65535, conPuerto("65535").puerto()),
                () -> assertThrows(IllegalArgumentException.class, () -> conPuerto("65536")),
                () -> assertThrows(IllegalArgumentException.class, () -> conPuerto("abc")));
    }

    private static ServicioPacientesSocket conPuerto(String puerto) {
        Map<String, String> p = Map.of(FabricaServicio.PROPIEDAD_PUERTO, puerto);
        return (ServicioPacientesSocket) FabricaServicio.crear(p::get);
    }
}

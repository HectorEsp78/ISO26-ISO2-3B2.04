package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

/**
 * Casos PR-05 y PR-15 del plan de pruebas del CU12 (docs/pruebas/CU12).
 */
class CampoPacienteTest {

    @Test
    @DisplayName("PR-05 · desdeNombreProtocolo con un campo que existe y con uno que no")
    void desdeNombreProtocolo() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(CampoPaciente.TELEFONO, CampoPaciente.desdeNombreProtocolo("telefono")),
                () -> assertThrows(IllegalArgumentException.class, () -> CampoPaciente.desdeNombreProtocolo("edad")));
    }

    @Test
    @DisplayName("PR-15 · buscarPorNombreProtocolo devuelve null si el dato no es un campo de paciente")
    void buscarPorNombreProtocolo() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(CampoPaciente.TARJETA_SANITARIA,
                        CampoPaciente.buscarPorNombreProtocolo("tarjetaSanitaria")),
                () -> assertNull(CampoPaciente.buscarPorNombreProtocolo("hallazgos")));
    }
}

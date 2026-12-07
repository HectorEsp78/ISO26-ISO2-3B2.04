package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import es.uclm.esi.iso2.comun.dominio.Paciente;

/**
 * Casos MF-04 a MF-07 del plan de pruebas del CU12 (docs/pruebas/CU12).
 */
class FormatosTest {

    @Test
    @DisplayName("MF-04 · fechaAIso con fecha válida, vacía, nula, inexistente y ya en ISO")
    void fechaAIso() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("1992-07-15", Formatos.fechaAIso("15/07/1992")),
                () -> assertEquals("", Formatos.fechaAIso(" ")),
                () -> assertEquals("", Formatos.fechaAIso(null)),
                () -> assertEquals("31/02/2020", Formatos.fechaAIso("31/02/2020")),
                () -> assertEquals("1992-07-15", Formatos.fechaAIso("1992-07-15")));
    }

    @Test
    @DisplayName("MF-05 · fechaAPantalla con fecha ISO, vacía, nula y en otro formato")
    void fechaAPantalla() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("15/07/1992", Formatos.fechaAPantalla("1992-07-15")),
                () -> assertEquals("", Formatos.fechaAPantalla("")),
                () -> assertEquals("", Formatos.fechaAPantalla(null)),
                () -> assertEquals("15/07/1992", Formatos.fechaAPantalla("15/07/1992")));
    }

    @Test
    @DisplayName("MF-06 · Conversión del sexo entre la pantalla y el protocolo")
    void sexo() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(Paciente.HOMBRE, Formatos.sexoAProtocolo(Formatos.SEXO_HOMBRE)),
                () -> assertEquals(Paciente.MUJER, Formatos.sexoAProtocolo(Formatos.SEXO_MUJER)),
                () -> assertEquals("", Formatos.sexoAProtocolo(Formatos.SEXO_SIN_INDICAR)),
                () -> assertEquals(Formatos.SEXO_HOMBRE, Formatos.sexoAPantalla(Paciente.HOMBRE)),
                () -> assertEquals(Formatos.SEXO_MUJER, Formatos.sexoAPantalla(Paciente.MUJER)),
                () -> assertEquals(Formatos.SEXO_SIN_INDICAR, Formatos.sexoAPantalla("")));
    }

    @Test
    @DisplayName("MF-07 · oGuion muestra un guion para los valores vacíos")
    void oGuion() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("—", Formatos.oGuion(null)),
                () -> assertEquals("—", Formatos.oGuion("  ")),
                () -> assertEquals("x", Formatos.oGuion("x")));
    }
}

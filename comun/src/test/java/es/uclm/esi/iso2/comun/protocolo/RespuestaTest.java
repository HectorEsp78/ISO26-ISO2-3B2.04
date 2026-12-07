package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import es.uclm.esi.iso2.comun.dominio.CampoPaciente;

import java.util.List;

/**
 * Casos PR-12, PR-13 y PR-17 del plan de pruebas del CU12 (docs/pruebas/CU12).
 */
class RespuestaTest {

    @Test
    @DisplayName("PR-12 · Leer una respuesta OK, un error sin campo y un error con campo")
    void leerRespuestasValidas() {
        // Ejecutar
        Respuesta ok = Respuesta.leer("OK;a;b");
        Respuesta sinCampo = Respuesta.leer("ERROR;DNI_DUPLICADO");
        Respuesta conCampo = Respuesta.leer("ERROR;CAMPO_NO_VALIDO;telefono");
        // Comprobar
        assertAll(
                () -> assertTrue(ok.correcta()),
                () -> assertEquals(List.of("a", "b"), ok.datos()),
                () -> assertNull(ok.codigo()),
                () -> assertFalse(sinCampo.correcta()),
                () -> assertEquals(CodigoError.DNI_DUPLICADO, sinCampo.codigo()),
                () -> assertNull(sinCampo.campo()),
                () -> assertNull(sinCampo.detalle()),
                () -> assertEquals(List.of(), sinCampo.datos()),
                () -> assertEquals(CodigoError.CAMPO_NO_VALIDO, conCampo.codigo()),
                () -> assertEquals(CampoPaciente.TELEFONO, conCampo.campo()),
                () -> assertEquals("telefono", conCampo.detalle()));
    }

    @Test
    @DisplayName("PR-13 · Respuestas que no siguen el protocolo lanzan IllegalArgumentException")
    void leerRespuestasNoValidas() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> Respuesta.leer("")),
                () -> assertThrows(IllegalArgumentException.class, () -> Respuesta.leer("ERROR")),
                () -> assertThrows(IllegalArgumentException.class, () -> Respuesta.leer("ERROR;A;B;C")),
                () -> assertThrows(IllegalArgumentException.class, () -> Respuesta.leer("HOLA")),
                () -> assertThrows(IllegalArgumentException.class, () -> Respuesta.leer("ERROR;NO_EXISTE")));
    }

    @Test
    @DisplayName("PR-17 · Un error con un detalle que no es un campo de paciente no tiene campo")
    void errorConDetalleQueNoEsCampo() {
        // Ejecutar
        Respuesta r = Respuesta.leer("ERROR;CAMPO_NO_VALIDO;hallazgos");
        // Comprobar
        assertAll(
                () -> assertFalse(r.correcta()),
                () -> assertNull(r.campo()),
                () -> assertEquals("hallazgos", r.detalle()));
    }
}

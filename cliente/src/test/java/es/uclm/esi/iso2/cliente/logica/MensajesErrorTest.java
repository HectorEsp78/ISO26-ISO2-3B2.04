package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import es.uclm.esi.iso2.comun.dominio.CampoPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Casos MF-01 a MF-03, MF-08 y MF-09 del plan de pruebas del CU12 (docs/pruebas/CU12).
 */
class MensajesErrorTest {

    /** Códigos generales y de CU12. */
    private static final List<CodigoError> CODIGOS_CU12 = List.of(
            CodigoError.CAMPO_OBLIGATORIO, CodigoError.CAMPO_NO_VALIDO, CodigoError.DNI_DUPLICADO,
            CodigoError.TARJETA_DUPLICADA, CodigoError.PACIENTE_NO_ENCONTRADO, CodigoError.PACIENTE_DE_BAJA,
            CodigoError.PETICION_NO_VALIDA, CodigoError.ERROR_INTERNO, CodigoError.SIN_CONEXION,
            CodigoError.RESPUESTA_NO_VALIDA);

    @Test
    @DisplayName("MF-01 · Cada código de CU12 tiene un mensaje propio y distinto")
    void mensajesDistintos() {
        // Preparar
        Set<String> mensajes = new HashSet<>();
        // Ejecutar
        for (CodigoError codigo : CODIGOS_CU12) {
            mensajes.add(MensajesError.mensaje(codigo, null));
        }
        // Comprobar
        assertAll(
                () -> assertEquals(CODIGOS_CU12.size(), mensajes.size()),
                () -> assertFalse(mensajes.contains("")));
    }

    @Test
    @DisplayName("MF-02 · Los errores de campo nombran el campo y, si no es válido, el formato esperado")
    void mensajesDeCampo() {
        // Ejecutar
        String obligatorio = MensajesError.mensaje(CodigoError.CAMPO_OBLIGATORIO, CampoPaciente.TELEFONO);
        String noValido = MensajesError.mensaje(CodigoError.CAMPO_NO_VALIDO, CampoPaciente.CORREO);
        // Comprobar
        assertAll(
                () -> assertEquals("Falta el campo obligatorio «Teléfono».", obligatorio),
                () -> assertTrue(noValido.contains("«Correo electrónico»")),
                () -> assertTrue(noValido.contains(MensajesError.formatoEsperado(CampoPaciente.CORREO))));
    }

    @Test
    @DisplayName("MF-03 · Campo que se marca: el indicado, o el DNI o la tarjeta en los duplicados")
    void campoAfectado() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(CampoPaciente.NOMBRE,
                        MensajesError.campoAfectado(CodigoError.CAMPO_OBLIGATORIO, CampoPaciente.NOMBRE)),
                () -> assertEquals(CampoPaciente.DNI, MensajesError.campoAfectado(CodigoError.DNI_DUPLICADO, null)),
                () -> assertEquals(CampoPaciente.TARJETA_SANITARIA,
                        MensajesError.campoAfectado(CodigoError.TARJETA_DUPLICADA, null)),
                () -> assertNull(MensajesError.campoAfectado(CodigoError.ERROR_INTERNO, null)));
    }

    @Test
    @DisplayName("MF-08 · Los errores de campo sin campo indicado y los códigos de otros casos de uso")
    void mensajesSinCampoYDeOtrosCasosDeUso() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("Falta un campo obligatorio.", MensajesError.mensaje(CodigoError.CAMPO_OBLIGATORIO, null)),
                () -> assertEquals("Hay un campo con un formato no válido.",
                        MensajesError.mensaje(CodigoError.CAMPO_NO_VALIDO, null)),
                () -> assertEquals("Se ha producido un error inesperado (PRUEBA_NO_ENCONTRADA).",
                        MensajesError.mensaje(CodigoError.PRUEBA_NO_ENCONTRADA, null)));
    }

    @Test
    @DisplayName("MF-09 · Los 9 campos tienen etiqueta y formato esperado")
    void etiquetasYFormatos() {
        // Preparar
        Set<String> etiquetas = new HashSet<>();
        Set<String> formatos = new HashSet<>();
        // Ejecutar
        for (CampoPaciente campo : CampoPaciente.values()) {
            etiquetas.add(MensajesError.etiqueta(campo));
            formatos.add(MensajesError.formatoEsperado(campo));
        }
        // Comprobar
        assertAll(
                () -> assertEquals(9, etiquetas.size()),
                () -> assertEquals(9, formatos.size()),
                () -> assertEquals("DNI/NIE", MensajesError.etiqueta(CampoPaciente.DNI)));
    }
}

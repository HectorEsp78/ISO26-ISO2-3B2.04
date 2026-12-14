package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Reglas de validación de los tipos de prueba de CU17 (DEC-148). */
class ValidadorTipoPruebaTest {

    private static void assertError(Optional<ErrorCampo> error, String campo, CodigoError codigo) {
        assertTrue(error.isPresent(), "Se esperaba el error " + codigo + " en " + campo);
        assertEquals(campo, error.get().campo());
        assertEquals(codigo, error.get().codigo());
    }

    @Test
    @DisplayName("Identificador: obligatorio")
    void id() {
        assertError(ValidadorTipoPrueba.validarId(null), "idTipoPrueba", CodigoError.CAMPO_OBLIGATORIO);
        assertTrue(ValidadorTipoPrueba.validarId(3).isEmpty());
    }

    @Test
    @DisplayName("Nombre: obligatorio sin contar espacios y de hasta 100 caracteres")
    void nombre() {
        assertError(ValidadorTipoPrueba.validarNombre(null), "nombre", CodigoError.CAMPO_OBLIGATORIO);
        assertError(ValidadorTipoPrueba.validarNombre("   "), "nombre", CodigoError.CAMPO_OBLIGATORIO);
        assertTrue(ValidadorTipoPrueba.validarNombre("a".repeat(100)).isEmpty());
        assertTrue(ValidadorTipoPrueba.validarNombre("  " + "a".repeat(100) + "  ").isEmpty());
        assertError(ValidadorTipoPrueba.validarNombre("a".repeat(101)), "nombre", CodigoError.CAMPO_NO_VALIDO);
    }

    @Test
    @DisplayName("Duración: obligatoria, de 5 a 480 minutos y múltiplo de 5")
    void duracion() {
        assertError(ValidadorTipoPrueba.validarDuracion(null), "duracionMinutos", CodigoError.CAMPO_OBLIGATORIO);
        for (int valida : new int[] {5, 10, 15, 30, 475, 480}) {
            assertTrue(ValidadorTipoPrueba.validarDuracion(valida).isEmpty(), "Debería ser válida: " + valida);
        }
        for (int mala : new int[] {Integer.MIN_VALUE, -5, 0, 1, 4, 6, 7, 31, 479, 481, 485, 1000}) {
            assertError(ValidadorTipoPrueba.validarDuracion(mala), "duracionMinutos", CodigoError.CAMPO_NO_VALIDO);
        }
    }

    @Test
    @DisplayName("Preparación: opcional y de hasta 500 caracteres")
    void preparacion() {
        assertTrue(ValidadorTipoPrueba.validarPreparacion(null).isEmpty());
        assertTrue(ValidadorTipoPrueba.validarPreparacion("").isEmpty());
        assertTrue(ValidadorTipoPrueba.validarPreparacion("x".repeat(500)).isEmpty());
        assertError(ValidadorTipoPrueba.validarPreparacion("x".repeat(501)), "preparacion",
                CodigoError.CAMPO_NO_VALIDO);
    }

    @Test
    @DisplayName("Datos completos: el primer error es el del primer campo del formulario")
    void ordenDeValidacion() {
        assertTrue(ValidadorTipoPrueba.validarDatos("Radiografía", 15, "Ayuno").isEmpty());
        assertError(ValidadorTipoPrueba.validarDatos("", 7, "x".repeat(501)), "nombre", CodigoError.CAMPO_OBLIGATORIO);
        assertError(ValidadorTipoPrueba.validarDatos("Rx", 7, "x".repeat(501)), "duracionMinutos",
                CodigoError.CAMPO_NO_VALIDO);
        assertError(ValidadorTipoPrueba.validarDatos("Rx", 15, "x".repeat(501)), "preparacion",
                CodigoError.CAMPO_NO_VALIDO);
    }
}

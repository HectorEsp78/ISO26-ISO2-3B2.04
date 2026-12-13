package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Reglas de validación de CU04 (DEC-138). */
class ValidadorOpinionTest {

    private static void assertError(Optional<ErrorCampo> error, String campo, CodigoError codigo) {
        assertTrue(error.isPresent());
        assertEquals(campo, error.get().campo());
        assertEquals(codigo, error.get().codigo());
    }

    @Test
    @DisplayName("DNI: vacío es obligatorio, mal escrito no es válido, correcto (también NIE) pasa")
    void dni() {
        assertError(ValidadorOpinion.validarDni(null), "dni", CodigoError.CAMPO_OBLIGATORIO);
        assertError(ValidadorOpinion.validarDni("  "), "dni", CodigoError.CAMPO_OBLIGATORIO);
        assertError(ValidadorOpinion.validarDni("12345678A"), "dni", CodigoError.CAMPO_NO_VALIDO);
        assertTrue(ValidadorOpinion.validarDni("12345678Z").isEmpty());
        assertTrue(ValidadorOpinion.validarDni("X1234567L").isEmpty());
    }

    @Test
    @DisplayName("Categoría: obligatoria")
    void categoria() {
        assertError(ValidadorOpinion.validarCategoria(null), "categoria", CodigoError.CAMPO_OBLIGATORIO);
        assertTrue(ValidadorOpinion.validarCategoria(CategoriaIncidencia.ESPERA).isEmpty());
    }

    @Test
    @DisplayName("Descripción: obligatoria sin contar espacios, hasta 500 caracteres")
    void descripcion() {
        assertError(ValidadorOpinion.validarDescripcion(null), "descripcion", CodigoError.CAMPO_OBLIGATORIO);
        assertError(ValidadorOpinion.validarDescripcion("  \t "), "descripcion", CodigoError.CAMPO_OBLIGATORIO);
        assertTrue(ValidadorOpinion.validarDescripcion("a".repeat(500)).isEmpty());
        assertTrue(ValidadorOpinion.validarDescripcion("  " + "a".repeat(500) + "  ").isEmpty());
        assertError(ValidadorOpinion.validarDescripcion("a".repeat(501)), "descripcion", CodigoError.CAMPO_NO_VALIDO);
    }

    @Test
    @DisplayName("Comentario: opcional, hasta 500 caracteres")
    void comentario() {
        assertTrue(ValidadorOpinion.validarComentario(null).isEmpty());
        assertTrue(ValidadorOpinion.validarComentario("").isEmpty());
        assertTrue(ValidadorOpinion.validarComentario("a".repeat(500)).isEmpty());
        assertError(ValidadorOpinion.validarComentario("a".repeat(501)), "comentario", CodigoError.CAMPO_NO_VALIDO);
    }

    @Test
    @DisplayName("Puntuación: de 1 a 5; sin elegir es obligatoria")
    void puntuacion() {
        assertError(ValidadorOpinion.validarPuntuacion("trato", null), "trato", CodigoError.CAMPO_OBLIGATORIO);
        assertError(ValidadorOpinion.validarPuntuacion("trato", 0), "trato", CodigoError.CAMPO_NO_VALIDO);
        assertError(ValidadorOpinion.validarPuntuacion("espera", 6), "espera", CodigoError.CAMPO_NO_VALIDO);
        assertTrue(ValidadorOpinion.validarPuntuacion("espera", 1).isEmpty());
        assertTrue(ValidadorOpinion.validarPuntuacion("espera", 5).isEmpty());
    }

    @Test
    @DisplayName("Incidencia: el primer error es el de la categoría, luego el de la descripción")
    void incidencia() {
        assertError(ValidadorOpinion.validarIncidencia(null, ""), "categoria", CodigoError.CAMPO_OBLIGATORIO);
        assertError(ValidadorOpinion.validarIncidencia(CategoriaIncidencia.OTRA, ""), "descripcion",
                CodigoError.CAMPO_OBLIGATORIO);
        assertTrue(ValidadorOpinion.validarIncidencia(CategoriaIncidencia.OTRA, "Algo").isEmpty());
    }

    @Test
    @DisplayName("Encuesta: el primer error es trato, espera, instalaciones y comentario, en ese orden")
    void encuesta() {
        assertError(ValidadorOpinion.validarEncuesta(null, null, null, "a".repeat(501)), "trato",
                CodigoError.CAMPO_OBLIGATORIO);
        assertError(ValidadorOpinion.validarEncuesta(3, 9, 0, "a".repeat(501)), "espera", CodigoError.CAMPO_NO_VALIDO);
        assertError(ValidadorOpinion.validarEncuesta(3, 3, 0, "a".repeat(501)), "instalaciones",
                CodigoError.CAMPO_NO_VALIDO);
        assertError(ValidadorOpinion.validarEncuesta(3, 3, 3, "a".repeat(501)), "comentario",
                CodigoError.CAMPO_NO_VALIDO);
        assertTrue(ValidadorOpinion.validarEncuesta(3, 3, 3, null).isEmpty());
    }
}

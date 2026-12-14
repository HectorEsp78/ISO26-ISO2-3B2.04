package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Reglas de validación del horario del centro de CU17 (DEC-148). */
class ValidadorHorarioTest {

    private static TramoHorario t(int h1, int m1, int h2, int m2) {
        return new TramoHorario(LocalTime.of(h1, m1), LocalTime.of(h2, m2));
    }

    private static void assertError(Optional<ErrorCampo> error, String campo, CodigoError codigo) {
        assertTrue(error.isPresent(), "Se esperaba el error " + codigo + " en " + campo);
        assertEquals(campo, error.get().campo());
        assertEquals(codigo, error.get().codigo());
    }

    @Test
    @DisplayName("Día: obligatorio y de 1 (lunes) a 7 (domingo)")
    void dia() {
        assertError(ValidadorHorario.validarDia(null), "dia", CodigoError.CAMPO_OBLIGATORIO);
        for (int valido = 1; valido <= 7; valido++) {
            assertTrue(ValidadorHorario.validarDia(valido).isEmpty(), "Debería ser válido: " + valido);
        }
        for (int malo : new int[] {Integer.MIN_VALUE, -1, 0, 8, 100}) {
            assertError(ValidadorHorario.validarDia(malo), "dia", CodigoError.CAMPO_NO_VALIDO);
        }
    }

    @Test
    @DisplayName("Tramos: sin lista es obligatorio; vacía (día cerrado), uno o varios ordenados son válidos")
    void tramosValidos() {
        assertError(ValidadorHorario.validarTramos(null), "tramos", CodigoError.CAMPO_OBLIGATORIO);
        assertTrue(ValidadorHorario.validarTramos(List.of()).isEmpty());
        assertTrue(ValidadorHorario.validarTramos(List.of(t(8, 0, 20, 0))).isEmpty());
        assertTrue(ValidadorHorario.validarTramos(List.of(t(8, 0, 14, 0), t(16, 0, 20, 0))).isEmpty());
        assertTrue(ValidadorHorario.validarTramos(List.of(t(0, 0, 23, 55))).isEmpty());
    }

    @Test
    @DisplayName("Tramos: el orden en que se escriben no importa")
    void tramosDesordenados() {
        assertTrue(ValidadorHorario.validarTramos(List.of(t(16, 0, 20, 0), t(8, 0, 14, 0))).isEmpty());
        assertError(ValidadorHorario.validarTramos(List.of(t(13, 0, 20, 0), t(8, 0, 14, 0))), "tramos",
                CodigoError.HORARIO_SOLAPADO);
    }

    @Test
    @DisplayName("Tramos: dos tramos que solo se tocan no se solapan")
    void tramosQueSeTocan() {
        assertTrue(ValidadorHorario.validarTramos(List.of(t(8, 0, 14, 0), t(14, 0, 20, 0))).isEmpty());
    }

    @Test
    @DisplayName("Tramos: se detectan los solapes, también uno dentro de otro o con la misma apertura")
    void tramosSolapados() {
        List<List<TramoHorario>> solapados = List.of(
                List.of(t(8, 0, 14, 0), t(13, 55, 20, 0)),
                List.of(t(8, 0, 20, 0), t(10, 0, 12, 0)),
                List.of(t(8, 0, 10, 0), t(8, 0, 12, 0)),
                List.of(t(8, 0, 10, 0), t(12, 0, 14, 0), t(9, 0, 13, 0)));
        for (List<TramoHorario> tramos : solapados) {
            assertError(ValidadorHorario.validarTramos(tramos), "tramos", CodigoError.HORARIO_SOLAPADO);
        }
    }

    @Test
    @DisplayName("Tramos: la apertura tiene que ser anterior al cierre")
    void aperturaAnteriorAlCierre() {
        assertError(ValidadorHorario.validarTramos(List.of(t(10, 0, 10, 0))), "tramos", CodigoError.CAMPO_NO_VALIDO);
        assertError(ValidadorHorario.validarTramos(List.of(t(12, 0, 8, 0))), "tramos", CodigoError.CAMPO_NO_VALIDO);
    }

    @Test
    @DisplayName("Tramos: las horas son múltiplos de 5 minutos y sin segundos")
    void multiplosDeCinco() {
        assertError(ValidadorHorario.validarTramos(List.of(t(8, 1, 14, 0))), "tramos", CodigoError.CAMPO_NO_VALIDO);
        assertError(ValidadorHorario.validarTramos(List.of(t(8, 0, 14, 7))), "tramos", CodigoError.CAMPO_NO_VALIDO);
        assertError(ValidadorHorario.validarTramos(List.of(new TramoHorario(LocalTime.of(8, 0, 30), LocalTime.of(9, 0)))),
                "tramos", CodigoError.CAMPO_NO_VALIDO);
        assertError(ValidadorHorario.validarTramos(List.of(new TramoHorario(LocalTime.of(8, 0), LocalTime.of(9, 0, 0, 1)))),
                "tramos", CodigoError.CAMPO_NO_VALIDO);
    }

    @Test
    @DisplayName("Tramos: faltan la apertura, el cierre o el propio tramo")
    void tramosIncompletos() {
        assertError(ValidadorHorario.validarTramos(List.of(new TramoHorario(null, LocalTime.of(9, 0)))), "tramos",
                CodigoError.CAMPO_OBLIGATORIO);
        assertError(ValidadorHorario.validarTramos(List.of(new TramoHorario(LocalTime.of(9, 0), null))), "tramos",
                CodigoError.CAMPO_OBLIGATORIO);
        List<TramoHorario> conNulo = new ArrayList<>();
        conNulo.add(null);
        assertError(ValidadorHorario.validarTramos(conNulo), "tramos", CodigoError.CAMPO_OBLIGATORIO);
    }

    @Test
    @DisplayName("Tramos: como mucho 4 por día")
    void maximoDeTramos() {
        List<TramoHorario> cuatro = List.of(t(8, 0, 9, 0), t(10, 0, 11, 0), t(12, 0, 13, 0), t(14, 0, 15, 0));
        assertTrue(ValidadorHorario.validarTramos(cuatro).isEmpty());
        List<TramoHorario> cinco = new ArrayList<>(cuatro);
        cinco.add(t(16, 0, 17, 0));
        assertError(ValidadorHorario.validarTramos(cinco), "tramos", CodigoError.CAMPO_NO_VALIDO);
    }

    @Test
    @DisplayName("Horario de un día: se valida primero el día y después los tramos")
    void ordenDeValidacion() {
        assertTrue(ValidadorHorario.validarHorarioDia(1, List.of(t(8, 0, 20, 0))).isEmpty());
        assertError(ValidadorHorario.validarHorarioDia(9, List.of(t(12, 0, 8, 0))), "dia", CodigoError.CAMPO_NO_VALIDO);
        assertError(ValidadorHorario.validarHorarioDia(null, null), "dia", CodigoError.CAMPO_OBLIGATORIO);
        assertError(ValidadorHorario.validarHorarioDia(1, List.of(t(12, 0, 8, 0))), "tramos",
                CodigoError.CAMPO_NO_VALIDO);
    }
}

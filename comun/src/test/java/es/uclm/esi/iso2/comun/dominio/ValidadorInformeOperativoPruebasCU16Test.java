package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ValidadorInformeOperativoPruebasCU16Test {

    @Test
    @DisplayName("CP-CU16-89: 29/02/2024 a 29/02/2024 -> sin error (AVL-V bisiesto)")
    void bisiestoValido() {
        assertTrue(ValidadorInformeOperativo.validarPeriodo(
                LocalDate.of(2024, 2, 29), LocalDate.of(2024, 2, 29)).isEmpty());
    }

    @Test
    @DisplayName("CP-CU16-90: 29/02/2024 a 28/02/2024 -> CAMPO_NO_VALIDO en hasta (AVL-I)")
    void bisiestoInvertido() {
        ErrorCampo error = ValidadorInformeOperativo.validarPeriodo(
                LocalDate.of(2024, 2, 29), LocalDate.of(2024, 2, 28)).orElseThrow();
        assertEquals(CodigoError.CAMPO_NO_VALIDO, error.codigo());
        assertEquals("hasta", error.campo());
    }

    @Test
    @DisplayName("CP-CU16-91: hasta futura -> sin error (DEC-125)")
    void hastaFutura() {
        assertTrue(ValidadorInformeOperativo.validarPeriodo(
                LocalDate.of(2026, 12, 13), LocalDate.of(2027, 12, 13)).isEmpty());
    }
}

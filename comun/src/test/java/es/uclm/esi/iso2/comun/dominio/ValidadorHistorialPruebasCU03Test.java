package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU03 (DEC-052) sobre {@link ValidadorHistorial}: DNI/NIE y rango de fechas.
 * Casos CP-CU03-01 a 07, 39 a 49. Los valores válidos de NIE llevan la letra de control correcta
 * (X1234567L, Y1234567X, Z1234567R).
 */
class ValidadorHistorialPruebasCU03Test {

    private static final ErrorCampo OBLIGATORIO = new ErrorCampo(ProtocoloHistorial.CAMPO_DNI,
            CodigoError.CAMPO_OBLIGATORIO);
    private static final ErrorCampo NO_VALIDO = new ErrorCampo(ProtocoloHistorial.CAMPO_DNI,
            CodigoError.CAMPO_NO_VALIDO);
    private static final LocalDate DIA = LocalDate.of(2026, 10, 15);

    private static void dniValido(String dni) {
        Optional<ErrorCampo> error = ValidadorHistorial.validarDni(dni);
        assertTrue(error.isEmpty(), "Se esperaba que «" + dni + "» fuera válido y es " + error);
    }

    private static void dniRechazado(String dni, ErrorCampo esperado) {
        assertEquals(Optional.of(esperado), ValidadorHistorial.validarDni(dni), "DNI «" + dni + "»");
    }

    // ---- DNI/NIE válidos (Each Use) ----

    @Test
    @DisplayName("CP-CU03-01: DNI de 8 números y letra correcta")
    void dniNominal() {
        dniValido("12345678Z");
    }

    @Test
    @DisplayName("CP-CU03-02: NIE que empieza por X")
    void nieX() {
        dniValido("X1234567L");
    }

    @Test
    @DisplayName("CP-CU03-03: NIE que empieza por Y")
    void nieY() {
        dniValido("Y1234567X");
    }

    @Test
    @DisplayName("CP-CU03-04: NIE que empieza por Z")
    void nieZ() {
        dniValido("Z1234567R");
    }

    @Test
    @DisplayName("CP-CU03-05: DNI con espacios alrededor y en minúsculas")
    void dniConEspaciosYMinusculas() {
        dniValido(" 12345678z ");
    }

    // ---- Rango de fechas ----

    @Test
    @DisplayName("CP-CU03-06: rango abierto (sin fechas, solo desde o solo hasta) es válido")
    void rangoAbierto() {
        assertTrue(ValidadorHistorial.validarRango(null, null).isEmpty());
        assertTrue(ValidadorHistorial.validarRango(DIA, null).isEmpty());
        assertTrue(ValidadorHistorial.validarRango(null, DIA).isEmpty());
    }

    @Test
    @DisplayName("CP-CU03-07: desde igual a hasta (un solo día) es válido")
    void rangoDeUnDia() {
        assertTrue(ValidadorHistorial.validarRango(DIA, DIA).isEmpty());
    }

    // ---- DNI/NIE inválidos (aislados) ----

    @Test
    @DisplayName("CP-CU03-39: DNI vacío → CAMPO_OBLIGATORIO en dni")
    void dniVacio() {
        dniRechazado("", OBLIGATORIO);
    }

    @Test
    @DisplayName("CP-CU03-40: DNI en blanco → CAMPO_OBLIGATORIO en dni")
    void dniEnBlanco() {
        dniRechazado("   ", OBLIGATORIO);
    }

    @Test
    @DisplayName("CP-CU03-41: DNI null → CAMPO_OBLIGATORIO en dni")
    void dniNulo() {
        dniRechazado(null, OBLIGATORIO);
    }

    @Test
    @DisplayName("CP-CU03-42: DNI con letra de control errónea → CAMPO_NO_VALIDO en dni")
    void dniLetraErronea() {
        dniRechazado("12345678A", NO_VALIDO);
    }

    @Test
    @DisplayName("CP-CU03-43: DNI con 7 números y letra → CAMPO_NO_VALIDO en dni")
    void dniSieteDigitos() {
        dniRechazado("1234567L", NO_VALIDO);
    }

    @Test
    @DisplayName("CP-CU03-44: DNI con 9 números y letra → CAMPO_NO_VALIDO en dni")
    void dniNueveDigitos() {
        dniRechazado("123456789Z", NO_VALIDO);
    }

    @Test
    @DisplayName("CP-CU03-45: NIE con prefijo W (solo valen X, Y y Z) → CAMPO_NO_VALIDO en dni")
    void niePrefijoW() {
        dniRechazado("W1234567L", NO_VALIDO);
    }

    @Test
    @DisplayName("CP-CU03-46: NIE con letra de control errónea → CAMPO_NO_VALIDO en dni")
    void nieLetraErronea() {
        dniRechazado("X1234567A", NO_VALIDO);
    }

    @Test
    @DisplayName("CP-CU03-47: DNI con un carácter no permitido → CAMPO_NO_VALIDO en dni")
    void dniCaracterNoPermitido() {
        dniRechazado("1234-678Z", NO_VALIDO);
    }

    @Test
    @DisplayName("CP-CU03-48: DNI sin letra → CAMPO_NO_VALIDO en dni")
    void dniSinLetra() {
        dniRechazado("12345678", NO_VALIDO);
    }

    @Test
    @DisplayName("CP-CU03-49: hasta un día antes que desde → CAMPO_NO_VALIDO en hasta")
    void rangoInvertido() {
        assertEquals(Optional.of(new ErrorCampo(ProtocoloHistorial.CAMPO_HASTA, CodigoError.CAMPO_NO_VALIDO)),
                ValidadorHistorial.validarRango(DIA, DIA.minusDays(1)));
    }
}

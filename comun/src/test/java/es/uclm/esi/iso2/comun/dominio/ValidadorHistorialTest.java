package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Pruebas de las validaciones de CU03 (DNI del paciente y rango de fechas). */
class ValidadorHistorialTest {

    @ParameterizedTest
    @ValueSource(strings = {"12345678Z", " 12345678z ", "X1234567L"})
    @DisplayName("DNI/NIE válidos (con espacios o en minúsculas también)")
    void dniValido(String dni) {
        assertTrue(ValidadorHistorial.validarDni(dni).isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    @DisplayName("DNI vacío → CAMPO_OBLIGATORIO en dni")
    void dniVacio(String dni) {
        assertEquals(Optional.of(new ErrorCampo(ProtocoloHistorial.CAMPO_DNI, CodigoError.CAMPO_OBLIGATORIO)),
                ValidadorHistorial.validarDni(dni));
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345678A", "123", "X1234567A"})
    @DisplayName("DNI no válido → CAMPO_NO_VALIDO en dni")
    void dniNoValido(String dni) {
        assertEquals(Optional.of(new ErrorCampo(ProtocoloHistorial.CAMPO_DNI, CodigoError.CAMPO_NO_VALIDO)),
                ValidadorHistorial.validarDni(dni));
    }

    @Test
    @DisplayName("Rango: vacío, abierto o de un solo día es válido; «hasta» antes de «desde» no")
    void rango() {
        LocalDate dia = LocalDate.of(2026, 11, 15);
        assertTrue(ValidadorHistorial.validarRango(null, null).isEmpty());
        assertTrue(ValidadorHistorial.validarRango(dia, null).isEmpty());
        assertTrue(ValidadorHistorial.validarRango(null, dia).isEmpty());
        assertTrue(ValidadorHistorial.validarRango(dia, dia).isEmpty());
        assertEquals(Optional.of(new ErrorCampo(ProtocoloHistorial.CAMPO_HASTA, CodigoError.CAMPO_NO_VALIDO)),
                ValidadorHistorial.validarRango(dia, dia.minusDays(1)));
    }
}

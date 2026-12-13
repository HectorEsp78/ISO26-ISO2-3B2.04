package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ValidadorConsultaSeguimientosTest {

    private static final String DNI_VALIDO = "12345678Z";

    @Test
    @DisplayName("CP-CU05-01: DNI nulo o vacío -> CAMPO_OBLIGATORIO en dni")
    void dniObligatorio() {
        for (String dni : new String[] {null, "", "   "}) {
            Optional<ErrorCampo> error = ValidadorConsultaSeguimientos.validarDni(dni);
            assertTrue(error.isPresent());
            assertEquals(CodigoError.CAMPO_OBLIGATORIO, error.get().codigo());
            assertEquals("dni", error.get().campo());
        }
    }

    @Test
    @DisplayName("CP-CU05-02: DNI con formato incorrecto -> CAMPO_NO_VALIDO en dni")
    void dniNoValido() {
        Optional<ErrorCampo> error = ValidadorConsultaSeguimientos.validarDni("12345678A");
        assertTrue(error.isPresent());
        assertEquals(CodigoError.CAMPO_NO_VALIDO, error.get().codigo());
        assertEquals("dni", error.get().campo());
    }

    @Test
    @DisplayName("CP-CU05-03: DNI válido -> sin error")
    void dniValido() {
        assertTrue(ValidadorConsultaSeguimientos.validarDni(DNI_VALIDO).isEmpty());
    }

    @Test
    @DisplayName("CP-CU05-04: id de seguimiento 0 o negativo -> CAMPO_NO_VALIDO en idSeguimiento")
    void idNoValido() {
        for (long id : new long[] {0, -1}) {
            Optional<ErrorCampo> error = ValidadorConsultaSeguimientos.validarId(id);
            assertTrue(error.isPresent());
            assertEquals(CodigoError.CAMPO_NO_VALIDO, error.get().codigo());
            assertEquals("idSeguimiento", error.get().campo());
        }
    }

    @Test
    @DisplayName("CP-CU05-05: id de seguimiento positivo -> sin error")
    void idValido() {
        assertTrue(ValidadorConsultaSeguimientos.validarId(1).isEmpty());
    }
}

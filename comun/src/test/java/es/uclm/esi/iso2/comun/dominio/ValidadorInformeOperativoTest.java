package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.*;

/** Pruebas de la validación del periodo de CU16 (FA-01 y FA-02). */
class ValidadorInformeOperativoTest {

    private LocalDate desde;
    private LocalDate hasta;

    @BeforeEach
    void setUp() {
        desde = LocalDate.of(2026, 12, 1);
        hasta = LocalDate.of(2026, 12, 31);
    }

    @Test
    @DisplayName("CP-CU16-01: un periodo del 01/12/2026 al 31/12/2026 es válido")
    void periodoValido() {
        assertTrue(ValidadorInformeOperativo.validarPeriodo(desde, hasta).isEmpty());
    }

    @Test
    @DisplayName("CP-CU16-02: falta «desde» → CAMPO_OBLIGATORIO en desde")
    void faltaDesde() {
        // Ejecutar
        Optional<ErrorCampo> error = ValidadorInformeOperativo.validarPeriodo(null, hasta);

        // Comprobar
        assertEquals(Optional.of(new ErrorCampo("desde", CodigoError.CAMPO_OBLIGATORIO)), error);
    }

    @Test
    @DisplayName("CP-CU16-03: falta «hasta» → CAMPO_OBLIGATORIO en hasta")
    void faltaHasta() {
        // Ejecutar
        Optional<ErrorCampo> error = ValidadorInformeOperativo.validarPeriodo(desde, null);

        // Comprobar
        assertEquals(Optional.of(new ErrorCampo("hasta", CodigoError.CAMPO_OBLIGATORIO)), error);
    }

    @Test
    @DisplayName("CP-CU16-04: faltan las dos fechas → se avisa de la primera, desde")
    void faltanLasDos() {
        // Ejecutar
        Optional<ErrorCampo> error = ValidadorInformeOperativo.validarPeriodo(null, null);

        // Comprobar
        assertEquals(Optional.of(new ErrorCampo("desde", CodigoError.CAMPO_OBLIGATORIO)), error);
    }

    @Test
    @DisplayName("CP-CU16-05: un periodo de un solo día es válido")
    void periodoDeUnDia() {
        assertTrue(ValidadorInformeOperativo.validarPeriodo(desde, desde).isEmpty());
    }

    @Test
    @DisplayName("CP-CU16-06: «hasta» un día antes de «desde» → CAMPO_NO_VALIDO en hasta")
    void hastaAnteriorADesde() {
        // Ejecutar
        Optional<ErrorCampo> error = ValidadorInformeOperativo.validarPeriodo(desde, desde.minusDays(1));

        // Comprobar
        assertEquals(Optional.of(new ErrorCampo("hasta", CodigoError.CAMPO_NO_VALIDO)), error);
    }
}

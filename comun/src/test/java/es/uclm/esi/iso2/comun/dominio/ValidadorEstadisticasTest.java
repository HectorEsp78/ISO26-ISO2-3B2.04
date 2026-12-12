package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.*;

/** Pruebas de la validación de la consulta de CU11 (DEC-130). */
class ValidadorEstadisticasTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    @Test
    @DisplayName("CP-CU11-01: medico1 del 01/12/2026 al 31/12/2026 → sin error")
    void consultaCorrecta() {
        assertEquals(Optional.empty(), ValidadorEstadisticas.validar("medico1", DESDE, HASTA));
    }

    @Test
    @DisplayName("CP-CU11-02: médico vacío → CAMPO_OBLIGATORIO en idMedico")
    void medicoVacio() {
        assertEquals(Optional.of(new ErrorCampo(ProtocoloEstadisticas.CAMPO_MEDICO, CodigoError.CAMPO_OBLIGATORIO)),
                ValidadorEstadisticas.validar("  ", DESDE, HASTA));
    }

    @Test
    @DisplayName("CP-CU11-03: médico de 21 caracteres → CAMPO_NO_VALIDO en idMedico")
    void medicoDemasiadoLargo() {
        assertEquals(Optional.of(new ErrorCampo(ProtocoloEstadisticas.CAMPO_MEDICO, CodigoError.CAMPO_NO_VALIDO)),
                ValidadorEstadisticas.validar("m".repeat(21), DESDE, HASTA));
    }

    @Test
    @DisplayName("CP-CU11-04: falta «desde» → CAMPO_OBLIGATORIO en desde")
    void faltaDesde() {
        assertEquals(Optional.of(new ErrorCampo(ProtocoloEstadisticas.CAMPO_DESDE, CodigoError.CAMPO_OBLIGATORIO)),
                ValidadorEstadisticas.validar("medico1", null, HASTA));
    }

    @Test
    @DisplayName("CP-CU11-05: falta «hasta» → CAMPO_OBLIGATORIO en hasta")
    void faltaHasta() {
        assertEquals(Optional.of(new ErrorCampo(ProtocoloEstadisticas.CAMPO_HASTA, CodigoError.CAMPO_OBLIGATORIO)),
                ValidadorEstadisticas.validar("medico1", DESDE, null));
    }

    @Test
    @DisplayName("CP-CU11-06: «hasta» igual a «desde» → sin error (un solo día)")
    void unSoloDia() {
        assertEquals(Optional.empty(), ValidadorEstadisticas.validar("medico1", DESDE, DESDE));
    }

    @Test
    @DisplayName("CP-CU11-07: «hasta» un día antes de «desde» → CAMPO_NO_VALIDO en hasta")
    void periodoInvertido() {
        assertEquals(Optional.of(new ErrorCampo(ProtocoloEstadisticas.CAMPO_HASTA, CodigoError.CAMPO_NO_VALIDO)),
                ValidadorEstadisticas.validar("medico1", DESDE, DESDE.minusDays(1)));
    }

    @Test
    @DisplayName("CP-CU11-08: médico nulo y sin fechas → el primer error es el del médico")
    void primeroElMedico() {
        assertEquals(Optional.of(new ErrorCampo(ProtocoloEstadisticas.CAMPO_MEDICO, CodigoError.CAMPO_OBLIGATORIO)),
                ValidadorEstadisticas.validar(null, null, null));
    }
}

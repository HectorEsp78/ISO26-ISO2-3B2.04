package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas (DEC-052) de {@link LineaUsoMedico} para CU21.
 * Complementa {@code LineaUsoMedicoTest} (CP-CU21-01..05) con los valores límite de adherencia y suma.
 */
class LineaUsoMedicoPruebasCU21Test {

    @Test
    @DisplayName("CP-CU21-56: límites de adherencia (100 % solo realizadas, 0 % solo canceladas) y total con 1 línea")
    void limitesAdherenciaYTotalUnaLinea() {
        LineaUsoMedico cien = new LineaUsoMedico("medico1", 2, 1, 4, 0);
        LineaUsoMedico cero = new LineaUsoMedico("medico2", 1, 0, 0, 3);

        assertEquals(7, cien.total());
        assertEquals(100.0, cien.adherencia().orElseThrow(), 0.0001);
        assertEquals(4, cero.total());
        assertEquals(0.0, cero.adherencia().orElseThrow(), 0.0001);

        LineaUsoMedico totalUna = LineaUsoMedico.total(List.of(cien));
        assertEquals(LineaUsoMedico.NOMBRE_TOTAL, totalUna.idMedico());
        assertEquals(2, totalUna.pendientes());
        assertEquals(1, totalUna.citadas());
        assertEquals(4, totalUna.realizadas());
        assertEquals(0, totalUna.canceladas());
        assertEquals(100.0, totalUna.adherencia().orElseThrow(), 0.0001);
    }
}

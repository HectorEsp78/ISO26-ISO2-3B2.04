package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.*;

/** Pruebas del porcentaje de ocupación de CU16 (FA-05). */
class LineaOcupacionTest {

    @Test
    @DisplayName("CP-CU16-49: 90 minutos ocupados de 120 disponibles son el 75 %")
    void conTiempoDisponible() {
        // Preparar
        LineaOcupacion linea = new LineaOcupacion(1, "TAC 1", 1, 120, 90, 0);

        // Comprobar
        assertEquals(75.0, linea.porcentaje().getAsDouble());
    }

    @Test
    @DisplayName("CP-CU16-50: sin tiempo disponible no hay porcentaje de ocupación")
    void sinTiempoDisponible() {
        // Preparar
        LineaOcupacion linea = new LineaOcupacion(1, "TAC 1", 1, 0, 0, 2);

        // Comprobar
        assertTrue(linea.porcentaje().isEmpty());
    }
}

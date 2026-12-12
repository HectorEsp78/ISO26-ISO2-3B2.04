package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.*;

/** Pruebas de los totales y el porcentaje del informe de cancelaciones de CU16. */
class LineaCancelacionesTest {

    @Test
    @DisplayName("CP-CU16-20: la línea «Total» suma las citas y los motivos → 7 de 60, el 11,7 %")
    void lineaTotal() {
        // Preparar
        LineaCancelaciones tac = new LineaCancelaciones(1, "TAC de abdomen", 20,
                Map.of(GrupoMotivo.PACIENTE, 2, GrupoMotivo.OTROS, 1));
        LineaCancelaciones ecografia = new LineaCancelaciones(2, "Ecografía abdominal", 40,
                Map.of(GrupoMotivo.PACIENTE, 1, GrupoMotivo.MEDICO, 3));

        // Ejecutar
        LineaCancelaciones total = LineaCancelaciones.total(List.of(tac, ecografia));

        // Comprobar
        assertEquals("Total", total.tipoPrueba());
        assertEquals(60, total.totalCitas());
        assertEquals(7, total.canceladas());
        assertEquals(3, total.porMotivo().get(GrupoMotivo.PACIENTE));
        assertEquals(3, total.porMotivo().get(GrupoMotivo.MEDICO));
        assertEquals(0, total.porMotivo().get(GrupoMotivo.BAJA_PACIENTE));
        assertEquals(1, total.porMotivo().get(GrupoMotivo.OTROS));
        assertEquals(11.7, total.porcentaje().getAsDouble(), 0.05);
    }

    @Test
    @DisplayName("CP-CU16-48: sin citas no hay porcentaje de cancelaciones")
    void sinCitas() {
        // Ejecutar
        LineaCancelaciones total = LineaCancelaciones.total(List.of());

        // Comprobar
        assertEquals(0, total.totalCitas());
        assertTrue(total.porcentaje().isEmpty());
    }
}

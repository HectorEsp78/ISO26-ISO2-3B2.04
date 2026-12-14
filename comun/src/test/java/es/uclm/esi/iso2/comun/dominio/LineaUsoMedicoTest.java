package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas de la línea «Uso por médico» de CU21 (DEC-133). */
class LineaUsoMedicoTest {

    @Test
    @DisplayName("CP-CU21-01: 3 realizadas y 1 cancelada → 4 terminadas y 75 % de adherencia")
    void adherencia() {
        LineaUsoMedico linea = new LineaUsoMedico("medico1", 2, 1, 3, 1);

        assertEquals(7, linea.total());
        assertEquals(75.0, linea.adherencia().getAsDouble(), 0.0001);
    }

    @Test
    @DisplayName("CP-CU21-02: ninguna realizada ni cancelada → sin adherencia")
    void sinAdherencia() {
        LineaUsoMedico linea = new LineaUsoMedico("medico1", 2, 1, 0, 0);

        assertTrue(linea.adherencia().isEmpty());
    }

    @Test
    @DisplayName("CP-CU21-03: con los mismos recuentos, la adherencia coincide con la de LineaSolicitudesMedico (RN-08)")
    void mismaFormulaQueCu11() {
        LineaUsoMedico uso = new LineaUsoMedico("medico1", 1, 2, 5, 3);
        LineaSolicitudesMedico cu11 = new LineaSolicitudesMedico(1, "TAC", 1, 2, 5, 3);

        assertEquals(cu11.adherencia(), uso.adherencia());
        assertEquals(cu11.total(), uso.total());
    }

    @Test
    @DisplayName("CP-CU21-04: la línea «Total» suma cada estado de todas las líneas")
    void total() {
        LineaUsoMedico total = LineaUsoMedico.total(List.of(
                new LineaUsoMedico("medico1", 1, 2, 3, 4), new LineaUsoMedico("medico2", 10, 20, 30, 40)));

        assertEquals(new LineaUsoMedico("Total", 11, 22, 33, 44), total);
        assertEquals(LineaUsoMedico.NOMBRE_TOTAL, total.idMedico());
    }

    @Test
    @DisplayName("CP-CU21-05: «Total» de una lista vacía → todo a 0 y sin adherencia")
    void totalVacio() {
        LineaUsoMedico total = LineaUsoMedico.total(List.of());

        assertEquals(new LineaUsoMedico("Total", 0, 0, 0, 0), total);
        assertTrue(total.adherencia().isEmpty());
    }
}

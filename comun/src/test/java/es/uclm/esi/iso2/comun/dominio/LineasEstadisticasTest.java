package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.OptionalDouble;

import org.junit.jupiter.api.*;

/** Pruebas de las líneas de las estadísticas de CU11 (DEC-129). */
class LineasEstadisticasTest {

    @Test
    @DisplayName("CP-CU11-09: 1 pendiente, 2 citadas, 3 realizadas y 1 cancelada → 7 solicitudes y 75 % de adherencia")
    void totalYAdherencia() {
        LineaSolicitudesMedico linea = new LineaSolicitudesMedico(1, "TAC", 1, 2, 3, 1);

        assertEquals(7, linea.total());
        assertEquals(75.0, linea.adherencia().getAsDouble(), 0.001);
    }

    @Test
    @DisplayName("CP-CU11-10: ninguna solicitud realizada ni cancelada → sin adherencia")
    void sinTerminadas() {
        assertEquals(OptionalDouble.empty(), new LineaSolicitudesMedico(1, "TAC", 4, 2, 0, 0).adherencia());
    }

    @Test
    @DisplayName("CP-CU11-11: la línea «Total» suma cada estado de todas las líneas")
    void lineaTotal() {
        LineaSolicitudesMedico total = LineaSolicitudesMedico.total(List.of(
                new LineaSolicitudesMedico(1, "TAC", 1, 2, 3, 4),
                new LineaSolicitudesMedico(2, "Eco", 10, 20, 30, 40)));

        assertEquals(new LineaSolicitudesMedico(0, LineaSolicitudesMedico.NOMBRE_TOTAL, 11, 22, 33, 44), total);
    }

    @Test
    @DisplayName("CP-CU11-12: «Total» de ninguna línea → todo a 0 y sin adherencia")
    void totalVacio() {
        LineaSolicitudesMedico total = LineaSolicitudesMedico.total(List.of());

        assertEquals(0, total.total());
        assertTrue(total.adherencia().isEmpty());
    }

    @Test
    @DisplayName("CP-CU11-13: 30 minutos de 120 en total → 25 %")
    void porcentajeDeUso() {
        LineaUsoRecurso tac = new LineaUsoRecurso(1, "TAC 1", 1, 30);
        LineaUsoRecurso eco = new LineaUsoRecurso(2, "Ecógrafo 1", 6, 90);

        assertEquals(25.0, tac.porcentajeDe(List.of(tac, eco)).getAsDouble(), 0.001);
        assertEquals(75.0, eco.porcentajeDe(List.of(tac, eco)).getAsDouble(), 0.001);
    }

    @Test
    @DisplayName("CP-CU11-14: entre todas las líneas 0 minutos → sin porcentaje")
    void sinMinutos() {
        LineaUsoRecurso linea = new LineaUsoRecurso(1, "TAC 1", 1, 0);

        assertEquals(OptionalDouble.empty(), linea.porcentajeDe(List.of(linea)));
    }
}

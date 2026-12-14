package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.OptionalDouble;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU11 (DEC-052 y DEC-096) sobre {@link LineaSolicitudesMedico},
 * {@link LineaUsoRecurso} y {@link DatosEspera}: las reglas de la adherencia (RN-05), del reparto
 * por recurso (RN-04) y de la media de espera (RN-03) con valores límite. Complementan a
 * {@code LineasEstadisticasTest} (CP-CU11-09 a 14).
 */
class LineasEstadisticasPruebasCU11Test {

    private static final double DELTA = 1e-9;

    @Test
    @DisplayName("CP-CU11-89: solo canceladas → adherencia del 0 % (presente, no un guion)")
    void cp89SoloCanceladasEsCeroPorCiento() {
        OptionalDouble adherencia = new LineaSolicitudesMedico(1, "TAC", 0, 0, 0, 2).adherencia();

        assertTrue(adherencia.isPresent(), "Con solicitudes terminadas hay adherencia, aunque sea 0");
        assertEquals(0.0, adherencia.getAsDouble(), DELTA);
    }

    @Test
    @DisplayName("CP-CU11-90: solo realizadas → adherencia del 100 %")
    void cp90SoloRealizadasEsCienPorCiento() {
        assertEquals(100.0, new LineaSolicitudesMedico(1, "TAC", 0, 0, 4, 0).adherencia().getAsDouble(), DELTA);
    }

    @Test
    @DisplayName("CP-CU11-91: las pendientes y las citadas no cuentan en la adherencia (RN-05)")
    void cp91PendientesYCitadasNoCuentan() {
        assertEquals(50.0, new LineaSolicitudesMedico(1, "TAC", 10, 5, 1, 1).adherencia().getAsDouble(), DELTA);
    }

    @Test
    @DisplayName("CP-CU11-92: la adherencia del «Total» sale de la suma de estados, no de la media de porcentajes")
    void cp92AdherenciaDelTotalSaleDeLaSuma() {
        LineaSolicitudesMedico a = new LineaSolicitudesMedico(1, "A", 0, 0, 1, 0);
        LineaSolicitudesMedico b = new LineaSolicitudesMedico(2, "B", 0, 0, 1, 3);

        LineaSolicitudesMedico total = LineaSolicitudesMedico.total(List.of(a, b));

        assertEquals(0, total.idTipoPrueba());
        assertEquals("Total", total.tipoPrueba());
        assertEquals(2, total.realizadas());
        assertEquals(3, total.canceladas());
        assertEquals(5, total.total());
        assertEquals(40.0, total.adherencia().getAsDouble(), DELTA);
    }

    @Test
    @DisplayName("CP-CU11-93: el reparto por recurso suma 100 % y un recurso de 0 minutos tiene el 0 %")
    void cp93RepartoPorRecurso() {
        LineaUsoRecurso r1 = new LineaUsoRecurso(1, "A", 1, 20);
        LineaUsoRecurso r2 = new LineaUsoRecurso(2, "B", 1, 30);
        LineaUsoRecurso r3 = new LineaUsoRecurso(3, "C", 2, 50);
        LineaUsoRecurso r4 = new LineaUsoRecurso(4, "D", 0, 0);
        List<LineaUsoRecurso> todas = List.of(r1, r2, r3, r4);

        assertEquals(20.0, r1.porcentajeDe(todas).getAsDouble(), DELTA);
        assertEquals(30.0, r2.porcentajeDe(todas).getAsDouble(), DELTA);
        assertEquals(50.0, r3.porcentajeDe(todas).getAsDouble(), DELTA);
        assertTrue(r4.porcentajeDe(todas).isPresent());
        assertEquals(0.0, r4.porcentajeDe(todas).getAsDouble(), DELTA);
        double suma = todas.stream().mapToDouble(l -> l.porcentajeDe(todas).getAsDouble()).sum();
        assertEquals(100.0, suma, DELTA);
    }

    @Test
    @DisplayName("CP-CU11-94: la media de espera divide el total entre el número; sin solicitudes no hay media")
    void cp94MediaDeEspera() {
        assertEquals(7.0 / 3, new DatosEspera(3, 7, 5).media().getAsDouble(), DELTA);
        assertTrue(new DatosEspera(1, 0, 0).media().isPresent());
        assertEquals(0.0, new DatosEspera(1, 0, 0).media().getAsDouble(), DELTA);
        assertTrue(new DatosEspera(0, 0, 0).media().isEmpty());
    }
}

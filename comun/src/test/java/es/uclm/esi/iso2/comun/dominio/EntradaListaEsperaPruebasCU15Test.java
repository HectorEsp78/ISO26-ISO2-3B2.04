package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU15 sobre el dominio de la lista de espera ({@link EntradaListaEspera}):
 * ordenación por prioridad y antigüedad (RN-04), conservación de la fecha de entrada al cambiar
 * la prioridad (RN-05) y transiciones de estado (RN-07, RN-08). Casos CP-CU15-01, 20, 34 y 43.
 */
class EntradaListaEsperaPruebasCU15Test {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 1, 9, 0);

    private static EntradaListaEspera entrada(long id, Prioridad prioridad, LocalDateTime fecha) {
        return new EntradaListaEspera(id, 40 + id, "12345678Z", 1, prioridad, fecha,
                EstadoListaEspera.EN_ESPERA, null, null, null, null, null);
    }

    @Test
    @DisplayName("CP-CU15-01: la lista se ordena por prioridad (URGENTE, PREFERENTE, ORDINARIO) y, dentro de cada una, por fecha de entrada (RN-04)")
    void ordenPrioridadYFifo() {
        List<EntradaListaEspera> lista = new ArrayList<>(List.of(
                entrada(1, Prioridad.ORDINARIO, T0),
                entrada(2, Prioridad.PREFERENTE, T0.plusHours(1)),
                entrada(3, Prioridad.URGENTE, T0.plusHours(5)),
                entrada(4, Prioridad.URGENTE, T0.plusHours(2)),
                entrada(5, Prioridad.PREFERENTE, T0)));
        lista.sort(EntradaListaEspera.ORDEN_LISTA);
        assertEquals(List.of(4L, 3L, 5L, 2L, 1L), lista.stream().map(EntradaListaEspera::id).toList());
    }

    @Test
    @DisplayName("CP-CU15-01: con la misma prioridad y la misma fecha desempata el identificador; una fecha nula va la última")
    void desempateYFechaNula() {
        List<EntradaListaEspera> lista = new ArrayList<>(List.of(
                entrada(9, Prioridad.URGENTE, null),
                entrada(8, Prioridad.URGENTE, T0),
                entrada(7, Prioridad.URGENTE, T0)));
        lista.sort(EntradaListaEspera.ORDEN_LISTA);
        assertEquals(List.of(7L, 8L, 9L), lista.stream().map(EntradaListaEspera::id).toList());
    }

    @Test
    @DisplayName("CP-CU15-20: cambiar la prioridad guarda el motivo, conserva la fecha de entrada y reordena la lista (RN-05)")
    void cambiarPrioridadConservaFecha() {
        EntradaListaEspera antigua = entrada(1, Prioridad.ORDINARIO, T0);
        EntradaListaEspera reciente = entrada(2, Prioridad.PREFERENTE, T0.plusDays(1));
        EntradaListaEspera subida = antigua.conPrioridad(Prioridad.URGENTE, "Empeora");
        assertEquals(Prioridad.URGENTE, subida.prioridad());
        assertEquals("Empeora", subida.motivoCambioPrioridad());
        assertEquals(T0, subida.fechaEntrada());
        assertEquals(EstadoListaEspera.EN_ESPERA, subida.estado());
        List<EntradaListaEspera> lista = new ArrayList<>(List.of(reciente, subida));
        lista.sort(EntradaListaEspera.ORDEN_LISTA);
        assertEquals(1L, lista.get(0).id());
    }

    @Test
    @DisplayName("CP-CU15-34: asignar guarda la cita y la fecha de resolución y deja la entrada fuera de la espera (RN-07)")
    void asignada() {
        LocalDateTime resolucion = T0.plusDays(2);
        EntradaListaEspera asignada = entrada(1, Prioridad.URGENTE, T0).asignada(77, resolucion);
        assertEquals(EstadoListaEspera.ASIGNADA, asignada.estado());
        assertEquals(Long.valueOf(77), asignada.idCitaAsignada());
        assertEquals(resolucion, asignada.fechaResolucion());
        assertEquals(T0, asignada.fechaEntrada());
        assertFalse(asignada.enEspera());
    }

    @Test
    @DisplayName("CP-CU15-43: retirar es una baja lógica con motivo: pasa a RETIRADA y conserva el resto de datos (RN-08)")
    void retirada() {
        LocalDateTime resolucion = T0.plusDays(1);
        EntradaListaEspera retirada = entrada(1, Prioridad.ORDINARIO, T0).retirada("Ya no la necesita", resolucion);
        assertEquals(EstadoListaEspera.RETIRADA, retirada.estado());
        assertEquals("Ya no la necesita", retirada.motivoRetirada());
        assertEquals(resolucion, retirada.fechaResolucion());
        assertNull(retirada.idCitaAsignada());
        assertFalse(retirada.enEspera());
    }

    @Test
    @DisplayName("CP-CU15-01: una entrada nueva está en espera y los textos nulos se guardan vacíos; el DNI se normaliza")
    void normalizacion() {
        EntradaListaEspera e = new EntradaListaEspera(1, 2, " 12345678z ", 1, Prioridad.URGENTE, T0,
                EstadoListaEspera.EN_ESPERA, null, null, null, null, null);
        assertTrue(e.enEspera());
        assertEquals("12345678Z", e.dniPaciente());
        assertEquals("", e.motivoCambioPrioridad());
        assertEquals("", e.motivoRetirada());
        assertEquals("", e.observaciones());
        assertEquals(9L, e.conId(9).id());
    }
}

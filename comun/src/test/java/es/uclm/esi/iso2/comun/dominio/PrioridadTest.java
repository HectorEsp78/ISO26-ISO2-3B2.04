package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PrioridadTest {

    @Test
    void contieneLasTresPrioridades() {
        assertEquals(3, Prioridad.values().length);
        assertEquals(Prioridad.URGENTE, Prioridad.valueOf("URGENTE"));
        assertEquals(Prioridad.PREFERENTE, Prioridad.valueOf("PREFERENTE"));
        assertEquals(Prioridad.ORDINARIO, Prioridad.valueOf("ORDINARIO"));
    }
}

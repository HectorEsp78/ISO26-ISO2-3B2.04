package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TipoPruebaTest {

    @Test
    void constructorDeTresCamposUsaLosValoresPorDefecto() {
        TipoPrueba t = new TipoPrueba(1, "TAC", 30);
        assertEquals(1, t.id());
        assertEquals("TAC", t.nombre());
        assertEquals(30, t.duracionMinutos());
        assertEquals("", t.preparacion());
        assertFalse(t.requiereContraste());
        assertFalse(t.requiereConsentimiento());
        assertTrue(t.activo());
    }

    @Test
    void preparacionNulaQuedaVacia() {
        assertEquals("", new TipoPrueba(1, "TAC", 30, null, false, false, true).preparacion());
    }

    @Test
    void accesoALosCampos() {
        TipoPrueba t = new TipoPrueba(2, "RM", 45, "Ayuno", true, true, false);
        assertEquals(2, t.id());
        assertEquals("RM", t.nombre());
        assertEquals(45, t.duracionMinutos());
        assertEquals("Ayuno", t.preparacion());
        assertTrue(t.requiereContraste());
        assertTrue(t.requiereConsentimiento());
        assertFalse(t.activo());
    }
}

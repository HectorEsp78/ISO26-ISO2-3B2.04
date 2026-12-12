package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.*;

/** Pruebas de la espera media de CU16 (RN-08). */
class DatosEsperaTest {

    @Test
    @DisplayName("CP-CU16-51: dos entradas con 7 días en total esperan 3,5 días de media")
    void mediaConEntradas() {
        assertEquals(3.5, new DatosEspera(2, 7, 5).media().getAsDouble());
    }

    @Test
    @DisplayName("CP-CU16-52: sin entradas no hay espera media")
    void mediaSinEntradas() {
        assertTrue(new DatosEspera(0, 0, 0).media().isEmpty());
    }
}

package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DatosInformesOperativosPruebasCU16Test {

    @Test
    @DisplayName("CP-CU16-97 (corrección del caso, no defecto): 0 disponibles -> sin porcentaje; 120 disponibles y 0 ocupados -> 0,0")
    void ocupacionPorcentaje() {
        assertTrue(new LineaOcupacion(1, "TAC", 1, 0, 0, 0).porcentaje().isEmpty());
        assertEquals(0.0, new LineaOcupacion(1, "TAC", 1, 120, 0, 0).porcentaje().orElseThrow());
    }

    @Test
    @DisplayName("CP-CU16-98: media sin entradas y media 0 con entradas")
    void medias() {
        assertTrue(new DatosEspera(0, 7, 7).media().isEmpty());
        assertEquals(0.0, new DatosEspera(2, 0, 0).media().orElseThrow());
    }

    @Test
    @DisplayName("CP-CU16-99 (corrección del caso): porcentaje vacío con total 0 y 0,0 % sin canceladas")
    void porcentajes() {
        assertTrue(new LineaCancelaciones(1, "TAC", 0, Map.of()).porcentaje().isEmpty());
        assertEquals(0.0, new LineaCancelaciones(1, "TAC", 10, Map.of()).porcentaje().orElseThrow());
    }
}

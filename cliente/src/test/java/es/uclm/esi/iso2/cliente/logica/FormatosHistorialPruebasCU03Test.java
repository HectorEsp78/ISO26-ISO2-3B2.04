package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU03 (DEC-052) sobre los formatos de pantalla del historial.
 * Casos CP-CU03-27 a 29, 38 y 88 a 94.
 */
class FormatosHistorialPruebasCU03Test {

    @Test
    @DisplayName("CP-CU03-27: fecha dd/MM/aaaa, también con espacios alrededor → 2026-10-01")
    void fechaValida() {
        assertEquals(Optional.of(LocalDate.of(2026, 10, 1)), FormatosHistorial.fecha("01/10/2026"));
        assertEquals(Optional.of(LocalDate.of(2026, 10, 1)), FormatosHistorial.fecha(" 01/10/2026 "));
    }

    @Test
    @DisplayName("CP-CU03-28: 29/02/2028 (año bisiesto) es una fecha válida")
    void fechaBisiesto() {
        assertEquals(Optional.of(LocalDate.of(2028, 2, 29)), FormatosHistorial.fecha("29/02/2028"));
    }

    @Test
    @DisplayName("CP-CU03-29: null, vacío o en blanco → sin fecha")
    void sinFecha() {
        assertEquals(Optional.empty(), FormatosHistorial.fecha(null));
        assertEquals(Optional.empty(), FormatosHistorial.fecha(""));
        assertEquals(Optional.empty(), FormatosHistorial.fecha("   "));
    }

    @Test
    @DisplayName("CP-CU03-38: fecha y hora dd/MM/aaaa HH:mm, estado del informe y «—» para textos vacíos")
    void formatosDePantalla() {
        assertEquals("01/10/2026 09:05", FormatosHistorial.aPantalla(LocalDateTime.of(2026, 10, 1, 9, 5)));
        assertEquals("—", FormatosHistorial.aPantalla(null));
        LocalDateTime f = LocalDateTime.of(2026, 10, 1, 9, 0);
        assertEquals("Disponible", FormatosHistorial.estadoInforme(new PruebaHistorial(1, "RX", f, "m", true)));
        assertEquals("Pendiente", FormatosHistorial.estadoInforme(new PruebaHistorial(1, "RX", f, "m", false)));
        assertEquals("—", FormatosHistorial.textoOGuion(null));
        assertEquals("—", FormatosHistorial.textoOGuion("  "));
        assertEquals("Normal", FormatosHistorial.textoOGuion("Normal"));
    }

    private static void noEsFecha(String texto) {
        assertEquals(Optional.empty(), FormatosHistorial.fecha(texto), texto);
    }

    @Test
    @DisplayName("CP-CU03-88: fecha en formato ISO (2026-10-01) → no es fecha válida")
    void fechaIso() {
        noEsFecha("2026-10-01");
    }

    @Test
    @DisplayName("CP-CU03-89: fecha sin ceros (1/10/2026) → no es fecha válida")
    void fechaSinCeros() {
        noEsFecha("1/10/2026");
    }

    @Test
    @DisplayName("CP-CU03-90: 29/02/2027 (año no bisiesto) → no es fecha válida")
    void febreroNoBisiesto() {
        noEsFecha("29/02/2027");
    }

    @Test
    @DisplayName("CP-CU03-91: 31/04/2026 → no es fecha válida")
    void dia31DeAbril() {
        noEsFecha("31/04/2026");
    }

    @Test
    @DisplayName("CP-CU03-92: día 00 → no es fecha válida")
    void dia0() {
        noEsFecha("00/10/2026");
    }

    @Test
    @DisplayName("CP-CU03-93: mes 13 → no es fecha válida")
    void mes13() {
        noEsFecha("01/13/2026");
    }

    @Test
    @DisplayName("CP-CU03-94: texto cualquiera (abc) → no es fecha válida")
    void textoLibre() {
        noEsFecha("abc");
    }
}

package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.*;

/** Prueba cómo se muestran el tamaño y la fecha de las copias de CU24. */
class FormatosCopiasSeguridadTest {

    @Test
    @DisplayName("CP-CU24-47: 0, 1023, 1024, 1 048 576 y 1 288 490 189 bytes → 0 B, 1023 B, 1,0 KB, 1,0 MB y 1,2 GB")
    void tamano() {
        // Ejecutar y comprobar
        assertEquals("0 B", FormatosCopiasSeguridad.tamano(0));
        assertEquals("1023 B", FormatosCopiasSeguridad.tamano(1023));
        assertEquals("1,0 KB", FormatosCopiasSeguridad.tamano(1024));
        assertEquals("1,0 MB", FormatosCopiasSeguridad.tamano(1_048_576));
        assertEquals("1,2 GB", FormatosCopiasSeguridad.tamano(1_288_490_189L));
    }

    @Test
    @DisplayName("CP-CU24-64: 1 003 930 y 1 048 575 bytes → 980,4 KB y 1,0 MB (no 1024,0 KB); 2 TB sigue en TB")
    void tamanoEnElCambioDeUnidad() {
        // Ejecutar y comprobar
        assertEquals("980,4 KB", FormatosCopiasSeguridad.tamano(1_003_930));
        assertEquals("1,0 MB", FormatosCopiasSeguridad.tamano(1_048_575));
        assertEquals("2048,0 TB", FormatosCopiasSeguridad.tamano(2L * 1024 * 1024 * 1024 * 1024 * 1024));
    }

    @Test
    @DisplayName("CP-CU24-48: 14/12/2026 23:58:00 → «14/12/2026 23:58:00»")
    void fechaHora() {
        // Ejecutar y comprobar
        assertEquals("14/12/2026 23:58:00", FormatosCopiasSeguridad.fechaHora(LocalDateTime.of(2026, 12, 14, 23, 58, 0)));
        assertEquals("", FormatosCopiasSeguridad.fechaHora(null));
    }
}

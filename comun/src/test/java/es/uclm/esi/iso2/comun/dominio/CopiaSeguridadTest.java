package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.*;

/** Pruebas de la copia de seguridad de CU24. */
class CopiaSeguridadTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 14, 23, 58, 0);

    @Test
    @DisplayName("CP-CU24-49: tamaño 0 es válido; nombre vacío, tamaño negativo o datos nulos se rechazan")
    void validacion() {
        // Ejecutar
        CopiaSeguridad vacia = new CopiaSeguridad("copia.sql", FECHA, 0);

        // Comprobar
        assertEquals(0, vacia.tamano());
        assertThrows(IllegalArgumentException.class, () -> new CopiaSeguridad("  ", FECHA, 10));
        assertThrows(IllegalArgumentException.class, () -> new CopiaSeguridad("copia.sql", FECHA, -1));
        assertThrows(NullPointerException.class, () -> new CopiaSeguridad(null, FECHA, 10));
        assertThrows(NullPointerException.class, () -> new CopiaSeguridad("copia.sql", null, 10));
    }
}

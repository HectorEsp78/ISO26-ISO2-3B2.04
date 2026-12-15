package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas cruzadas de CU19 (DEC-052 y DEC-096): número de páginas (RN-11). */
class PaginaEventosPruebasCU19Test {

    private static int paginas(long total) {
        return new PaginaEventos(List.of(), total, 1, 50).totalPaginas();
    }

    @Test
    @DisplayName("CP-CU19-65: el número de páginas es correcto en los límites de 50 por página")
    void numeroDePaginas() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(0, paginas(0)),
                () -> assertEquals(1, paginas(50)),
                () -> assertEquals(2, paginas(51)),
                () -> assertEquals(2, paginas(100)));
    }
}

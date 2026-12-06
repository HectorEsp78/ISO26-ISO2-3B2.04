package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.comun.dominio.EstadoInforme;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class FormatosInformesTest {

    @Test
    void nombreDeLosEstados() {
        assertEquals("Borrador", FormatosInformes.estado(EstadoInforme.BORRADOR));
        assertEquals("Finalizado", FormatosInformes.estado(EstadoInforme.FINALIZADO));
    }

    @Test
    void fechaYHora() {
        assertEquals("26/11/2026 09:05", FormatosInformes.fechaHora(LocalDateTime.of(2026, 11, 26, 9, 5)));
        assertEquals("", FormatosInformes.fechaHora(null));
    }

    @Test
    void tamanoLegible() {
        assertEquals("0 B", FormatosInformes.tamano(0));
        assertEquals("1023 B", FormatosInformes.tamano(1023));
        assertEquals("1 KB", FormatosInformes.tamano(1024));
        assertEquals("1023 KB", FormatosInformes.tamano(1024 * 1024 - 1));
        assertEquals("1,0 MB", FormatosInformes.tamano(1024 * 1024));
        assertEquals("5,0 MB", FormatosInformes.tamano(5 * 1024 * 1024));
    }
}

package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class FormatosSolicitudesTest {

    @Test
    void fechaHoraValidaEInvalida() {
        assertEquals(LocalDateTime.of(2026, 12, 1, 9, 30),
                FormatosSolicitudes.fechaHora(" 01/12/2026 09:30 ").orElseThrow());
        assertTrue(FormatosSolicitudes.fechaHora(null).isEmpty());
        assertTrue(FormatosSolicitudes.fechaHora("").isEmpty());
        assertTrue(FormatosSolicitudes.fechaHora("   ").isEmpty());
        assertTrue(FormatosSolicitudes.fechaHora("31/02/2026 09:30").isEmpty());
        assertTrue(FormatosSolicitudes.fechaHora("01/12/2026").isEmpty());
    }

    @Test
    void fechaValidaEInvalida() {
        assertEquals(LocalDate.of(2026, 12, 1),
                FormatosSolicitudes.fecha(" 01/12/2026 ").orElseThrow());
        assertTrue(FormatosSolicitudes.fecha(null).isEmpty());
        assertTrue(FormatosSolicitudes.fecha("").isEmpty());
        assertTrue(FormatosSolicitudes.fecha("   ").isEmpty());
        assertTrue(FormatosSolicitudes.fecha("31/02/2026").isEmpty());
    }

    @Test
    void aPantallaFechas() {
        assertEquals("—", FormatosSolicitudes.aPantalla((LocalDateTime) null));
        assertEquals("01/12/2026 09:30",
                FormatosSolicitudes.aPantalla(LocalDateTime.of(2026, 12, 1, 9, 30)));
        assertEquals("—", FormatosSolicitudes.aPantalla((LocalDate) null));
        assertEquals("01/12/2026", FormatosSolicitudes.aPantalla(LocalDate.of(2026, 12, 1)));
    }

    @Test
    void aPantallaEstados() {
        assertEquals("Pendiente de citar",
                FormatosSolicitudes.aPantalla(EstadoSolicitud.PENDIENTE_DE_CITAR));
        assertEquals("Citada", FormatosSolicitudes.aPantalla(EstadoSolicitud.CITADA));
        assertEquals("Realizada", FormatosSolicitudes.aPantalla(EstadoSolicitud.REALIZADA));
        assertEquals("Cancelada", FormatosSolicitudes.aPantalla(EstadoSolicitud.CANCELADA));
    }

    @Test
    void aPantallaPrioridades() {
        assertEquals("Urgente", FormatosSolicitudes.aPantalla(Prioridad.URGENTE));
        assertEquals("Preferente", FormatosSolicitudes.aPantalla(Prioridad.PREFERENTE));
        assertEquals("Ordinario", FormatosSolicitudes.aPantalla(Prioridad.ORDINARIO));
    }

    @Test
    void aPantallaBooleano() {
        assertEquals("Sí", FormatosSolicitudes.aPantalla(true));
        assertEquals("No", FormatosSolicitudes.aPantalla(false));
    }

    @Test
    void preparacionDelTipo() {
        assertEquals("No requiere", FormatosSolicitudes.preparacion(null));
        assertEquals("No requiere", FormatosSolicitudes.preparacion(
                new TipoPrueba(1, "Rx", 15, "", false, false, true)));
        assertEquals("No requiere", FormatosSolicitudes.preparacion(
                new TipoPrueba(1, "Rx", 15, "   ", false, false, true)));
        assertEquals("Ayuno de 6 horas", FormatosSolicitudes.preparacion(
                new TipoPrueba(2, "Eco", 30, "Ayuno de 6 horas", false, false, true)));
    }

    @Test
    void oGuion() {
        assertEquals("—", FormatosSolicitudes.oGuion(null));
        assertEquals("—", FormatosSolicitudes.oGuion(""));
        assertEquals("—", FormatosSolicitudes.oGuion("   "));
        assertEquals("x", FormatosSolicitudes.oGuion("x"));
    }
}

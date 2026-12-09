package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;

class MensajesYFormatosAgendasTest {

    @Test
    void etiquetasDeLosCampos() {
        assertEquals("Agenda", MensajesAgendas.etiqueta(ProtocoloAgendas.CAMPO_ID));
        assertEquals("Agenda", MensajesAgendas.etiqueta(ProtocoloAgendas.CAMPO_ID_AGENDA));
        assertEquals("Recurso", MensajesAgendas.etiqueta(ProtocoloAgendas.CAMPO_RECURSO));
        assertEquals("Fecha", MensajesAgendas.etiqueta(ProtocoloAgendas.CAMPO_FECHA));
        assertEquals("Apertura", MensajesAgendas.etiqueta(ProtocoloAgendas.CAMPO_APERTURA));
        assertEquals("Cierre", MensajesAgendas.etiqueta(ProtocoloAgendas.CAMPO_CIERRE));
        assertEquals("Observaciones", MensajesAgendas.etiqueta(ProtocoloAgendas.CAMPO_OBSERVACIONES));
        assertEquals("Franja", MensajesAgendas.etiqueta(ProtocoloAgendas.CAMPO_ID_FRANJA));
        assertEquals("Inicio", MensajesAgendas.etiqueta(ProtocoloAgendas.CAMPO_INICIO));
        assertEquals("Fin", MensajesAgendas.etiqueta(ProtocoloAgendas.CAMPO_FIN));
        assertEquals("Estado", MensajesAgendas.etiqueta(ProtocoloAgendas.CAMPO_ESTADO));
        assertEquals("Motivo de bloqueo", MensajesAgendas.etiqueta(ProtocoloAgendas.CAMPO_MOTIVO));
        assertEquals("Desde", MensajesAgendas.etiqueta(ProtocoloAgendas.CAMPO_DESDE));
        assertEquals("Hasta", MensajesAgendas.etiqueta(ProtocoloAgendas.CAMPO_HASTA));
        assertEquals("otro", MensajesAgendas.etiqueta("otro"));
    }

    @Test
    void formatosEsperados() {
        assertTrue(MensajesAgendas.formatoEsperado(ProtocoloAgendas.CAMPO_RECURSO).contains("lista"));
        assertTrue(MensajesAgendas.formatoEsperado(ProtocoloAgendas.CAMPO_FECHA).contains("dd/mm/aaaa"));
        assertTrue(MensajesAgendas.formatoEsperado(ProtocoloAgendas.CAMPO_DESDE).contains("dd/mm/aaaa"));
        assertTrue(MensajesAgendas.formatoEsperado(ProtocoloAgendas.CAMPO_HASTA).contains("Desde"));
        assertTrue(MensajesAgendas.formatoEsperado(ProtocoloAgendas.CAMPO_APERTURA).contains("hh:mm"));
        assertTrue(MensajesAgendas.formatoEsperado(ProtocoloAgendas.CAMPO_CIERRE).contains("hh:mm"));
        assertTrue(MensajesAgendas.formatoEsperado(ProtocoloAgendas.CAMPO_INICIO).contains("hh:mm"));
        assertTrue(MensajesAgendas.formatoEsperado(ProtocoloAgendas.CAMPO_FIN).contains("hh:mm"));
        assertTrue(MensajesAgendas.formatoEsperado(ProtocoloAgendas.CAMPO_OBSERVACIONES).contains("500"));
        assertTrue(MensajesAgendas.formatoEsperado(ProtocoloAgendas.CAMPO_MOTIVO).contains("255"));
        assertTrue(MensajesAgendas.formatoEsperado(ProtocoloAgendas.CAMPO_ESTADO).contains("Disponible"));
        assertEquals("un valor válido", MensajesAgendas.formatoEsperado("otro"));
    }

    @Test
    void mensajesDeLosCodigosDeAgendas() {
        assertTrue(MensajesAgendas.mensaje(CodigoError.AGENDA_YA_EXISTE, null).contains("Ya existe"));
        assertTrue(MensajesAgendas.mensaje(CodigoError.AGENDA_NO_ENCONTRADA, null).contains("No existe"));
        assertTrue(MensajesAgendas.mensaje(CodigoError.AGENDA_CERRADA, null).contains("cerrada"));
        assertTrue(MensajesAgendas.mensaje(CodigoError.FRANJA_SOLAPADA, null).contains("solapa"));
        assertTrue(MensajesAgendas.mensaje(CodigoError.FRANJA_NO_ENCONTRADA, null).contains("franja"));
        assertTrue(MensajesAgendas.mensaje(CodigoError.FUERA_DE_AGENDA, null).contains("franja disponible"));
    }

    @Test
    void mensajesDeCampo() {
        assertEquals("Falta un campo obligatorio.",
                MensajesAgendas.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertTrue(MensajesAgendas.mensaje(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_FECHA)
                .contains("«Fecha»"));
        assertEquals("Hay un campo con un formato no válido.",
                MensajesAgendas.mensaje(CodigoError.CAMPO_NO_VALIDO, null));
        assertTrue(MensajesAgendas.mensaje(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_INICIO)
                .contains("«Inicio»"));
    }

    @Test
    void mensajesDelegados() {
        assertTrue(MensajesAgendas.mensaje(CodigoError.SIN_CONEXION, null).contains("conexión"));
        assertTrue(MensajesAgendas.mensaje(CodigoError.ERROR_INTERNO, null).contains("servidor"));
    }

    @Test
    void formatosDeFechasYHoras() {
        assertEquals("", FormatosAgendas.fecha(null));
        assertEquals("", FormatosAgendas.hora(null));
        assertEquals("", FormatosAgendas.intervalo(null, LocalTime.of(9, 0)));
        assertEquals("30/11/2026", FormatosAgendas.fecha(LocalDate.of(2026, 11, 30)));
        assertEquals("08:05", FormatosAgendas.hora(LocalTime.of(8, 5)));
        assertEquals("08:00–09:30", FormatosAgendas.intervalo(LocalTime.of(8, 0), LocalTime.of(9, 30)));
    }

    @Test
    void formatosDeEstadosYFranjas() {
        assertEquals("Abierta", FormatosAgendas.estado(EstadoAgenda.ABIERTA));
        assertEquals("Cerrada", FormatosAgendas.estado(EstadoAgenda.CERRADA));
        assertEquals("Disponible", FormatosAgendas.estado(EstadoFranja.DISPONIBLE));
        assertEquals("Bloqueada", FormatosAgendas.estado(EstadoFranja.BLOQUEADA));

        FranjaAgenda franja = new FranjaAgenda(1, LocalTime.of(8, 0), LocalTime.of(9, 0),
                EstadoFranja.DISPONIBLE, "");
        assertEquals("08:00–09:00", FormatosAgendas.franja(franja));
        assertEquals("—", FormatosAgendas.oGuion(""));
        assertEquals("Reunión", FormatosAgendas.oGuion("Reunión"));
    }

    @Test
    void formatoDeEstadoPorDefecto() {
        assertFalse(FormatosAgendas.estado(EstadoAgenda.ABIERTA).isBlank());
    }
}

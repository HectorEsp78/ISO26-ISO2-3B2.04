package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de los textos y conversiones de la pantalla del historial. */
class MensajesYFormatosHistorialTest {

    @Test
    @DisplayName("Etiquetas y formatos de cada campo")
    void etiquetas() {
        assertEquals("DNI/NIE", MensajesHistorial.etiqueta(ProtocoloHistorial.CAMPO_DNI));
        assertEquals("Desde", MensajesHistorial.etiqueta(ProtocoloHistorial.CAMPO_DESDE));
        assertEquals("Hasta", MensajesHistorial.etiqueta(ProtocoloHistorial.CAMPO_HASTA));
        assertEquals("Prueba", MensajesHistorial.etiqueta(ProtocoloHistorial.CAMPO_ID_PRUEBA));
        assertEquals("", MensajesHistorial.etiqueta(null));
        assertEquals("un número", MensajesHistorial.formatoEsperado(ProtocoloHistorial.CAMPO_ID_PRUEBA));
        assertEquals("un valor válido", MensajesHistorial.formatoEsperado("otro"));
        assertEquals("un valor válido", MensajesHistorial.formatoEsperado(null));
    }

    @Test
    @DisplayName("Mensajes de error con y sin campo")
    void mensajes() {
        assertEquals("Falta un campo obligatorio.", MensajesHistorial.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("Hay un campo con un formato no válido.", MensajesHistorial.mensaje(CodigoError.CAMPO_NO_VALIDO, "x"));
        assertTrue(MensajesHistorial.mensaje(CodigoError.CAMPO_NO_VALIDO, ProtocoloHistorial.CAMPO_ID_PRUEBA)
                .contains("«Prueba»"));
        assertEquals("Esa prueba no está en tu historial.",
                MensajesHistorial.mensaje(CodigoError.PRUEBA_NO_ENCONTRADA, null));
        assertTrue(MensajesHistorial.mensaje(CodigoError.RESPUESTA_NO_VALIDA, null).contains("respuesta no válida"));
    }

    @Test
    @DisplayName("Conversión de fechas y textos de pantalla")
    void formatos() {
        assertEquals(Optional.of(LocalDate.of(2026, 11, 5)), FormatosHistorial.fecha(" 05/11/2026 "));
        assertEquals(Optional.empty(), FormatosHistorial.fecha("31/02/2026"));
        assertEquals(Optional.empty(), FormatosHistorial.fecha(null));
        assertEquals(Optional.empty(), FormatosHistorial.fecha(" "));
        assertEquals("01/10/2026 09:00", FormatosHistorial.aPantalla(LocalDateTime.of(2026, 10, 1, 9, 0)));
        assertEquals("—", FormatosHistorial.aPantalla(null));
        assertEquals("—", FormatosHistorial.textoOGuion(""));
        assertEquals("—", FormatosHistorial.textoOGuion(null));
        assertEquals("Eco", FormatosHistorial.textoOGuion("Eco"));
        assertEquals("Disponible", FormatosHistorial.estadoInforme(new PruebaHistorial(1, "a", null, "m", true)));
        assertEquals("Pendiente", FormatosHistorial.estadoInforme(new PruebaHistorial(1, "a", null, "m", false)));
    }
}

package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Textos de {@link MensajesHistorial} que ve el paciente (CP-CU03-101, 103 y 104 los usan vía el gestor). */
class MensajesYFormatosHistorialPruebasCU03Test {

    @Test
    @DisplayName("CP-CU03-38 (textos): etiquetas y mensajes de error del historial")
    void etiquetasYMensajes() {
        assertEquals("DNI/NIE", MensajesHistorial.etiqueta("dni"));
        assertEquals("Desde", MensajesHistorial.etiqueta("desde"));
        assertEquals("Hasta", MensajesHistorial.etiqueta("hasta"));
        assertEquals("Prueba", MensajesHistorial.etiqueta("idPrueba"));
        assertEquals("", MensajesHistorial.etiqueta(null));
        assertEquals("Falta el campo obligatorio «DNI/NIE».",
                MensajesHistorial.mensaje(CodigoError.CAMPO_OBLIGATORIO, "dni"));
        assertEquals("Falta un campo obligatorio.", MensajesHistorial.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertTrue(MensajesHistorial.mensaje(CodigoError.CAMPO_NO_VALIDO, "desde").contains("dd/mm/aaaa"));
        assertEquals("Hay un campo con un formato no válido.",
                MensajesHistorial.mensaje(CodigoError.CAMPO_NO_VALIDO, null));
    }
}

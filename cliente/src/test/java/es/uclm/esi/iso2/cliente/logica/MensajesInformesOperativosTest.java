package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import org.junit.jupiter.api.*;

/** Pruebas de los mensajes de error de CU16. */
class MensajesInformesOperativosTest {

    @Test
    @DisplayName("CP-CU16-69: un campo no válido se nombra como en la pantalla y se dice qué se espera")
    void campoNoValido() {
        assertEquals("El campo «Desde» no es válido: debe ser una fecha dd/mm/aaaa.",
                MensajesInformesOperativos.mensaje(CodigoError.CAMPO_NO_VALIDO, "desde"));
        assertEquals("El campo «Hasta» no es válido: debe ser una fecha dd/mm/aaaa que no sea anterior a «Desde».",
                MensajesInformesOperativos.mensaje(CodigoError.CAMPO_NO_VALIDO, "hasta"));
        assertEquals("El campo «Recurso» no es válido: debe ser un recurso que exista.",
                MensajesInformesOperativos.mensaje(CodigoError.CAMPO_NO_VALIDO, "idRecurso"));
        assertEquals("El campo «Tipo de prueba» no es válido: debe ser un tipo de prueba que exista.",
                MensajesInformesOperativos.mensaje(CodigoError.CAMPO_NO_VALIDO, "idTipoPrueba"));
    }

    @Test
    @DisplayName("CP-CU16-70: error de campo sin campo o con uno desconocido → mensaje general")
    void sinCampoConocido() {
        assertEquals("Falta un campo obligatorio.",
                MensajesInformesOperativos.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("Hay un campo con un formato no válido.",
                MensajesInformesOperativos.mensaje(CodigoError.CAMPO_NO_VALIDO, "otro"));
        assertEquals("un valor válido", MensajesInformesOperativos.formatoEsperado(null));
    }

    @Test
    @DisplayName("CP-CU16-71: los demás códigos usan los mensajes comunes del cliente")
    void otrosCodigos() {
        assertEquals("El servidor ha enviado una respuesta no válida. Avisa al administrador del sistema.",
                MensajesInformesOperativos.mensaje(CodigoError.RESPUESTA_NO_VALIDA, null));
    }
}

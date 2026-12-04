package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;

import org.junit.jupiter.api.Test;

class MensajesSolicitudesTest {

    @Test
    void etiquetasDeLosCampos() {
        assertEquals("DNI/NIE", MensajesSolicitudes.etiqueta(ProtocoloSolicitudes.CAMPO_DNI));
        assertEquals("Médico", MensajesSolicitudes.etiqueta(ProtocoloSolicitudes.CAMPO_MEDICO));
        assertEquals("Tipo de prueba",
                MensajesSolicitudes.etiqueta(ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA));
        assertEquals("Indicación clínica",
                MensajesSolicitudes.etiqueta(ProtocoloSolicitudes.CAMPO_INDICACION));
        assertEquals("Justificación",
                MensajesSolicitudes.etiqueta(ProtocoloSolicitudes.CAMPO_JUSTIFICACION));
        assertEquals("Prioridad", MensajesSolicitudes.etiqueta(ProtocoloSolicitudes.CAMPO_PRIORIDAD));
        assertEquals("Desde", MensajesSolicitudes.etiqueta(ProtocoloSolicitudes.CAMPO_DESDE));
        assertEquals("Hasta", MensajesSolicitudes.etiqueta(ProtocoloSolicitudes.CAMPO_HASTA));
        assertEquals("Solicitud", MensajesSolicitudes.etiqueta(ProtocoloSolicitudes.CAMPO_ID));
        assertEquals("", MensajesSolicitudes.etiqueta(null));
        assertEquals("", MensajesSolicitudes.etiqueta("otro"));
    }

    @Test
    void formatosEsperados() {
        assertEquals("un DNI/NIE válido",
                MensajesSolicitudes.formatoEsperado(ProtocoloSolicitudes.CAMPO_DNI));
        assertEquals("de 1 a 20 caracteres",
                MensajesSolicitudes.formatoEsperado(ProtocoloSolicitudes.CAMPO_MEDICO));
        assertEquals("un tipo de prueba del catálogo",
                MensajesSolicitudes.formatoEsperado(ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA));
        assertEquals("de 1 a 500 caracteres",
                MensajesSolicitudes.formatoEsperado(ProtocoloSolicitudes.CAMPO_INDICACION));
        assertEquals("de 1 a 500 caracteres",
                MensajesSolicitudes.formatoEsperado(ProtocoloSolicitudes.CAMPO_JUSTIFICACION));
        assertEquals("URGENTE, PREFERENTE u ORDINARIO",
                MensajesSolicitudes.formatoEsperado(ProtocoloSolicitudes.CAMPO_PRIORIDAD));
        assertEquals("una fecha dd/mm/aaaa, y «Hasta» no puede ser anterior a «Desde»",
                MensajesSolicitudes.formatoEsperado(ProtocoloSolicitudes.CAMPO_DESDE));
        assertEquals("una fecha dd/mm/aaaa, y «Hasta» no puede ser anterior a «Desde»",
                MensajesSolicitudes.formatoEsperado(ProtocoloSolicitudes.CAMPO_HASTA));
        assertEquals("un número", MensajesSolicitudes.formatoEsperado(ProtocoloSolicitudes.CAMPO_ID));
        assertEquals("un valor válido", MensajesSolicitudes.formatoEsperado(null));
        assertEquals("un valor válido", MensajesSolicitudes.formatoEsperado("otro"));
    }

    @Test
    void mensajesDeCampoObligatorio() {
        assertEquals("Falta el campo obligatorio «DNI/NIE».",
                MensajesSolicitudes.mensajeDeCampo(CodigoError.CAMPO_OBLIGATORIO,
                        ProtocoloSolicitudes.CAMPO_DNI));
        assertEquals("Falta un campo obligatorio.",
                MensajesSolicitudes.mensajeDeCampo(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("Falta un campo obligatorio.",
                MensajesSolicitudes.mensajeDeCampo(CodigoError.CAMPO_OBLIGATORIO, "otro"));
    }

    @Test
    void mensajesDeCampoNoValido() {
        assertEquals("El campo «DNI/NIE» no es válido: debe ser un DNI/NIE válido.",
                MensajesSolicitudes.mensajeDeCampo(CodigoError.CAMPO_NO_VALIDO,
                        ProtocoloSolicitudes.CAMPO_DNI));
        assertEquals("El campo «Médico» no es válido: debe ser de 1 a 20 caracteres.",
                MensajesSolicitudes.mensajeDeCampo(CodigoError.CAMPO_NO_VALIDO,
                        ProtocoloSolicitudes.CAMPO_MEDICO));
        assertEquals("Hay un campo con un formato no válido.",
                MensajesSolicitudes.mensajeDeCampo(CodigoError.CAMPO_NO_VALIDO, null));
        assertEquals("Hay un campo con un formato no válido.",
                MensajesSolicitudes.mensajeDeCampo(CodigoError.CAMPO_NO_VALIDO, "otro"));
    }

    @Test
    void mensajesDeOtrosCodigos() {
        assertEquals("No existe esa solicitud de prueba.",
                MensajesSolicitudes.mensajeDeCampo(CodigoError.SOLICITUD_NO_ENCONTRADA,
                        ProtocoloSolicitudes.CAMPO_ID));
        assertEquals("Ese tipo de prueba no está disponible.",
                MensajesSolicitudes.mensaje(CodigoError.TIPO_PRUEBA_INACTIVO));
        assertEquals("La solicitud ya no se puede modificar: no está en un estado que lo permita.",
                MensajesSolicitudes.mensaje(CodigoError.SOLICITUD_NO_MODIFICABLE));
        assertEquals("No hay conexión con el servidor. Comprueba que está en marcha e inténtalo de nuevo.",
                MensajesSolicitudes.mensaje(CodigoError.SIN_CONEXION));
    }
}

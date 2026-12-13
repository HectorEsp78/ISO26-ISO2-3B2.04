package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformesOperativos;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FormatosYMensajesInformesOperativosPruebasCU16Test {

    @Test
    @DisplayName("CP-CU16-134: textos del mockup para ocupación, esperas y prioridad")
    void formatos() {
        assertEquals("Sin agenda", FormatosInformesOperativos.ocupacion(
                new LineaOcupacion(1, "TAC 1", 0, 0, 0, 0)));
        assertEquals("Sin franjas disponibles", FormatosInformesOperativos.ocupacion(
                new LineaOcupacion(1, "TAC 1", 1, 0, 0, 0)));
        assertEquals("75,0 %", FormatosInformesOperativos.ocupacion(
                new LineaOcupacion(1, "TAC 1", 1, 120, 90, 0)));
        assertEquals("3,5 días", FormatosInformesOperativos.esperaMedia(new DatosEspera(2, 7, 5)));
        assertEquals("1 día", FormatosInformesOperativos.esperaMaxima(new DatosEspera(1, 1, 1)));
        assertEquals("—", FormatosInformesOperativos.esperaMaxima(new DatosEspera(0, 0, 0)));
        assertEquals("Urgente", FormatosInformesOperativos.prioridad(Prioridad.URGENTE));
        assertEquals("Preferente", FormatosInformesOperativos.prioridad(Prioridad.PREFERENTE));
        assertEquals("Ordinario", FormatosInformesOperativos.prioridad(Prioridad.ORDINARIO));
    }

    @Test
    @DisplayName("CP-CU16-135 (supuesto: solo comportamiento): campo desconocido y error genérico")
    void mensajes() {
        assertEquals("Desde", MensajesInformesOperativos.etiqueta(ProtocoloInformesOperativos.CAMPO_DESDE));
        assertEquals("", MensajesInformesOperativos.etiqueta("otro"));
        assertEquals("un valor válido", MensajesInformesOperativos.formatoEsperado("otro"));
        assertFalse(MensajesInformesOperativos.mensaje(CodigoError.ERROR_INTERNO, null).isBlank());
    }
}

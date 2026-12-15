package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAuditoria;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MensajesYFormatosAuditoriaTest {

    @Test
    @DisplayName("CP-CU19-59: las etiquetas, los recuentos y los mensajes de error son legibles")
    void mensajes() {
        assertEquals("Desde", MensajesAuditoria.etiqueta(ProtocoloAuditoria.CAMPO_DESDE));
        assertEquals("Hasta", MensajesAuditoria.etiqueta(ProtocoloAuditoria.CAMPO_HASTA));
        assertEquals("Usuario", MensajesAuditoria.etiqueta(ProtocoloAuditoria.CAMPO_USUARIO));
        assertEquals("Paciente", MensajesAuditoria.etiqueta(ProtocoloAuditoria.CAMPO_PACIENTE));
        assertEquals("Resultado", MensajesAuditoria.etiqueta(ProtocoloAuditoria.CAMPO_RESULTADO));
        assertEquals("Página", MensajesAuditoria.etiqueta(ProtocoloAuditoria.CAMPO_PAGINA));
        assertEquals("Evento", MensajesAuditoria.etiqueta(ProtocoloAuditoria.CAMPO_ID_EVENTO));
        assertEquals("", MensajesAuditoria.etiqueta("otro"));
        assertEquals("", MensajesAuditoria.etiqueta(null));

        assertEquals("1 evento.", MensajesAuditoria.recuento(1));
        assertEquals("0 eventos.", MensajesAuditoria.recuento(0));
        assertEquals("25 eventos.", MensajesAuditoria.recuento(25));
        assertEquals(MensajesAuditoria.SIN_EVENTOS, "No hay eventos en el periodo.");

        assertTrue(MensajesAuditoria.mensaje(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAuditoria.CAMPO_DESDE)
                .contains("Desde"));
        assertTrue(MensajesAuditoria.mensaje(CodigoError.CAMPO_NO_VALIDO, ProtocoloAuditoria.CAMPO_DESDE)
                .contains("dd/mm/aaaa"));
        assertTrue(MensajesAuditoria.mensaje(CodigoError.CAMPO_NO_VALIDO, ProtocoloAuditoria.CAMPO_USUARIO)
                .contains("1 a 20"));
        assertTrue(MensajesAuditoria.mensaje(CodigoError.PACIENTE_NO_ENCONTRADO, null).contains("DNI/NIE"));
        assertEquals(MensajesAuditoria.ACCESO_DENEGADO,
                MensajesAuditoria.mensaje(CodigoError.ACCESO_DENEGADO, null));
        assertEquals(MensajesAuditoria.EVENTO_NO_ENCONTRADO,
                MensajesAuditoria.mensaje(CodigoError.EVENTO_NO_ENCONTRADO, null));
        assertFalse(MensajesAuditoria.mensaje(CodigoError.SESION_NO_VALIDA, null).isBlank());
        assertFalse(MensajesAuditoria.mensaje(CodigoError.SIN_CONEXION, null).isBlank());
        assertFalse(MensajesAuditoria.mensaje(CodigoError.CAMPO_OBLIGATORIO, null).isBlank());
        assertFalse(MensajesAuditoria.mensaje(CodigoError.CAMPO_NO_VALIDO, null).isBlank());
        assertTrue(MensajesAuditoria.formatoEsperado("otro").contains("válido"));
    }

    @Test
    @DisplayName("CP-CU19-60: las fechas, los resultados y los módulos se muestran con su formato")
    void formatos() {
        assertEquals("15/12/2026 10:42:07", FormatosAuditoria.fechaHora(
                LocalDateTime.of(2026, 12, 15, 10, 42, 7)));
        assertEquals("\u2014", FormatosAuditoria.fechaHora(null));
        assertEquals("15/12/2026", FormatosAuditoria.fecha(LocalDate.of(2026, 12, 15)));
        assertEquals("", FormatosAuditoria.fecha((LocalDate) null));
        assertEquals(LocalDate.of(2026, 12, 15), FormatosAuditoria.fecha("15/12/2026").orElseThrow());
        assertTrue(FormatosAuditoria.fecha("2026-12-15").isEmpty());
        assertTrue(FormatosAuditoria.fecha(" ").isEmpty());
        assertTrue(FormatosAuditoria.fecha((String) null).isEmpty());

        assertEquals("\u00c9xito", FormatosAuditoria.resultado(ResultadoEvento.EXITO));
        assertEquals("Fallo", FormatosAuditoria.resultado(ResultadoEvento.FALLO));
        assertEquals("Denegado", FormatosAuditoria.resultado(ResultadoEvento.DENEGADO));
        assertEquals("\u2014", FormatosAuditoria.resultado(null));

        assertEquals("CU03 \u00b7 Historial", FormatosAuditoria.modulo("CU03"));
        assertEquals("CU12 \u00b7 Pacientes", FormatosAuditoria.modulo("CU12"));
        assertEquals("CU19 \u00b7 Auditor\u00eda", FormatosAuditoria.modulo("CU19"));
        assertEquals("CU99", FormatosAuditoria.modulo("CU99"));
        assertEquals("\u2014", FormatosAuditoria.modulo(" "));
        assertEquals("\u2014", FormatosAuditoria.modulo(null));

        assertEquals("S\u00ed", FormatosAuditoria.accesoClinico(true));
        assertEquals("No", FormatosAuditoria.accesoClinico(false));
        assertEquals("\u2014", FormatosAuditoria.textoOGuion(null));
        assertEquals("\u2014", FormatosAuditoria.textoOGuion(""));
        assertEquals("detalle", FormatosAuditoria.textoOGuion("detalle"));
    }
}

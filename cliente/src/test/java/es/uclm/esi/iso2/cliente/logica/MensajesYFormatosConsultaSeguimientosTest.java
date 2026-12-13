package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoRevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConsultaSeguimientos;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MensajesYFormatosConsultaSeguimientosTest {

    @Test
    @DisplayName("CP-CU05-59: etiquetas y mensajes de error de cada campo")
    void mensajes() {
        assertEquals("DNI/NIE", MensajesConsultaSeguimientos.etiqueta(ProtocoloConsultaSeguimientos.CAMPO_DNI));
        assertEquals("Seguimiento",
                MensajesConsultaSeguimientos.etiqueta(ProtocoloConsultaSeguimientos.CAMPO_ID_SEGUIMIENTO));
        assertEquals("", MensajesConsultaSeguimientos.etiqueta("otro"));
        assertTrue(MensajesConsultaSeguimientos.mensaje(CodigoError.CAMPO_OBLIGATORIO,
                ProtocoloConsultaSeguimientos.CAMPO_DNI).contains("DNI/NIE"));
        assertTrue(MensajesConsultaSeguimientos.mensaje(CodigoError.CAMPO_NO_VALIDO,
                ProtocoloConsultaSeguimientos.CAMPO_ID_SEGUIMIENTO).contains("número positivo"));
        assertEquals("No hay ningún paciente registrado con ese DNI/NIE.",
                MensajesConsultaSeguimientos.mensaje(CodigoError.PACIENTE_NO_ENCONTRADO, null));
        assertEquals("Ese paciente está dado de baja y no puede consultar sus seguimientos.",
                MensajesConsultaSeguimientos.mensaje(CodigoError.PACIENTE_DE_BAJA, null));
        assertEquals("Ese seguimiento no está entre los tuyos.",
                MensajesConsultaSeguimientos.mensaje(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, null));
    }

    @Test
    @DisplayName("CP-CU05-60: fechas, periodicidad, prioridad y estados")
    void formatos() {
        assertEquals("—", FormatosConsultaSeguimientos.fecha(null));
        assertEquals("13/12/2026", FormatosConsultaSeguimientos.fecha(LocalDate.of(2026, 12, 13)));
        assertEquals("—", FormatosConsultaSeguimientos.fechaHora(null));
        assertEquals("13/12/2026 09:30",
                FormatosConsultaSeguimientos.fechaHora(LocalDateTime.of(2026, 12, 13, 9, 30)));
        assertEquals("Cada 1 mes", FormatosConsultaSeguimientos.periodicidad(1, UnidadPeriodicidad.MESES));
        assertEquals("Cada 6 días", FormatosConsultaSeguimientos.periodicidad(6, UnidadPeriodicidad.DIAS));
        assertEquals("Cada 2 semanas", FormatosConsultaSeguimientos.periodicidad(2, UnidadPeriodicidad.SEMANAS));
        assertEquals("Cada 1 año", FormatosConsultaSeguimientos.periodicidad(1, UnidadPeriodicidad.ANOS));
        assertEquals("—", FormatosConsultaSeguimientos.periodicidad(1, null));

        for (EstadoRevisionSeguimiento estado : EstadoRevisionSeguimiento.values()) {
            assertTrue(!FormatosConsultaSeguimientos.estadoRevision(estado).isBlank());
        }
        for (Prioridad prioridad : Prioridad.values()) {
            assertTrue(!FormatosConsultaSeguimientos.prioridad(prioridad).isBlank());
        }
        assertEquals("Ordinaria", FormatosConsultaSeguimientos.prioridad(null));
        assertEquals("No generada", FormatosConsultaSeguimientos.estadoRevision(null));
        assertEquals("—", FormatosConsultaSeguimientos.textoOGuion(" "));
        assertEquals("Texto", FormatosConsultaSeguimientos.textoOGuion("Texto"));
    }
}

package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU01 sobre los textos de pantalla (FE-01, FE-02 y FE-04). Caso CP-CU01-32. */
class FormatosYMensajesCitasPacientePruebasCU01Test {

    @Test
    @DisplayName("CP-CU01-32: los cinco estados se muestran con su texto en español y null es cadena vacía")
    void textosDeEstado() {
        assertEquals("Pendiente", FormatosCitasPaciente.estado(EstadoCitaPaciente.PENDIENTE));
        assertEquals("Confirmada", FormatosCitasPaciente.estado(EstadoCitaPaciente.CONFIRMADA));
        assertEquals("Cambio solicitado", FormatosCitasPaciente.estado(EstadoCitaPaciente.CAMBIO_SOLICITADO));
        assertEquals("Cancelada", FormatosCitasPaciente.estado(EstadoCitaPaciente.CANCELADA));
        assertEquals("Finalizada", FormatosCitasPaciente.estado(EstadoCitaPaciente.FINALIZADA));
        assertEquals("", FormatosCitasPaciente.estado(null));
    }

    @Test
    @DisplayName("CP-CU01-32: el código de la cita se muestra como C-n y fecha y hora en formato de pantalla")
    void codigoFechaYHora() {
        CitaPacienteDTO cita = new CitaPacienteDTO(1042, "12345678Z", LocalDateTime.of(2026, 12, 17, 9, 30),
                "Radiografía de tórax", "Sala de rayos X 1", EstadoCitaPaciente.PENDIENTE);
        assertEquals("C-1042", FormatosCitasPaciente.codigo(cita));
        assertEquals("", FormatosCitasPaciente.codigo(null));
        assertEquals("17/12/2026", FormatosCitasPaciente.fecha(cita.fechaHora().toLocalDate()));
        assertEquals("09:30", FormatosCitasPaciente.hora(cita.fechaHora().toLocalTime()));
        assertTrue(FormatosCitasPaciente.fechaHora(cita.fechaHora()).contains("17/12/2026"));
    }

    @Test
    @DisplayName("CP-CU01-32: los mensajes de error de FE-01, FE-02 y FE-04 son los de la especificación")
    void mensajesDeError() {
        assertEquals("No es posible realizar acciones sobre una cita cancelada o pasada.",
                MensajesCitasPaciente.mensaje(CodigoError.CITA_NO_MODIFICABLE, null));
        assertEquals("No hay hueco disponible para la especialidad y facultativo en la fecha y hora propuestas.",
                MensajesCitasPaciente.mensaje(CodigoError.SIN_DISPONIBILIDAD, null));
        assertEquals("La nueva fecha y hora propuestas deben ser posteriores al momento actual.",
                MensajesCitasPaciente.mensaje(CodigoError.FECHA_PASADA, null));
        assertEquals("La nueva fecha y hora deben estar dentro del horario de atención (lunes a viernes, de 08:00 a 20:00).",
                MensajesCitasPaciente.mensaje(CodigoError.FUERA_DE_HORARIO, null));
        assertEquals("Falta un campo obligatorio.", MensajesCitasPaciente.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("Hay un campo con un formato no válido.", MensajesCitasPaciente.mensaje(CodigoError.CAMPO_NO_VALIDO, null));
        assertEquals("Falta el campo obligatorio «Motivo».",
                MensajesCitasPaciente.mensaje(CodigoError.CAMPO_OBLIGATORIO, "motivoCambio"));
        assertTrue(MensajesCitasPaciente.mensaje(CodigoError.CAMPO_NO_VALIDO, "nuevaHora").contains("hh:mm"));
        assertEquals("valorRaro", MensajesCitasPaciente.etiqueta("valorRaro"));
        assertEquals("un valor válido", MensajesCitasPaciente.formatoEsperado("valorRaro"));
    }
}

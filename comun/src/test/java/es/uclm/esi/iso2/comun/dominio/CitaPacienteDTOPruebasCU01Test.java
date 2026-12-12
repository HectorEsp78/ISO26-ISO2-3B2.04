package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU01 sobre los tipos de dominio compartidos por cliente y servidor:
 * {@link CitaPacienteDTO}, {@link RespuestaCitaDTO} y {@link EstadoCitaPaciente}. Caso CP-CU01-23.
 */
class CitaPacienteDTOPruebasCU01Test {

    private static CitaPacienteDTO cita(EstadoCitaPaciente estado) {
        return new CitaPacienteDTO(42, "12345678Z", LocalDateTime.of(2026, 12, 15, 9, 30),
                "Ecografía abdominal", "Ecógrafo 1", estado);
    }

    @Test
    @DisplayName("CP-CU01-23: esActiva es verdadero solo en PENDIENTE, CONFIRMADA y CAMBIO_SOLICITADO")
    void soloLosTresEstadosActivosSonActivos() {
        assertTrue(cita(EstadoCitaPaciente.PENDIENTE).esActiva());
        assertTrue(cita(EstadoCitaPaciente.CONFIRMADA).esActiva());
        assertTrue(cita(EstadoCitaPaciente.CAMBIO_SOLICITADO).esActiva());
        assertFalse(cita(EstadoCitaPaciente.CANCELADA).esActiva());
        assertFalse(cita(EstadoCitaPaciente.FINALIZADA).esActiva());
        assertEquals(5, EstadoCitaPaciente.values().length);
    }

    @Test
    @DisplayName("CP-CU01-23: codigo() devuelve C-<id> y conEstado cambia solo el estado")
    void codigoYConEstado() {
        CitaPacienteDTO original = cita(EstadoCitaPaciente.PENDIENTE);

        assertEquals("C-42", original.codigo());
        CitaPacienteDTO confirmada = original.conEstado(EstadoCitaPaciente.CONFIRMADA);
        assertEquals(EstadoCitaPaciente.CONFIRMADA, confirmada.estado());
        assertEquals(original.idCita(), confirmada.idCita());
        assertEquals(original.dniPaciente(), confirmada.dniPaciente());
        assertEquals(original.fechaHora(), confirmada.fechaHora());
        assertEquals(original.especialidad(), confirmada.especialidad());
        assertEquals(original.facultativo(), confirmada.facultativo());
        assertEquals(EstadoCitaPaciente.PENDIENTE, original.estado());
    }

    @Test
    @DisplayName("CP-CU01-23: los campos de texto nulos se guardan como cadena vacía")
    void textosNulosSeConvierten() {
        CitaPacienteDTO sinTextos = new CitaPacienteDTO(1, null, LocalDateTime.of(2026, 12, 15, 9, 30), null, null,
                EstadoCitaPaciente.PENDIENTE);

        assertEquals("", sinTextos.dniPaciente());
        assertEquals("", sinTextos.especialidad());
        assertEquals("", sinTextos.facultativo());
    }

    @Test
    @DisplayName("CP-CU01-23: RespuestaCitaDTO.ok es éxito con cita y sin código; error no lo es")
    void respuestaOkYError() {
        RespuestaCitaDTO ok = RespuestaCitaDTO.ok(cita(EstadoCitaPaciente.CONFIRMADA), "Cita confirmada");
        RespuestaCitaDTO error = RespuestaCitaDTO.error(CodigoError.CITA_NO_MODIFICABLE, null);

        assertTrue(ok.esExito());
        assertNull(ok.codigoError());
        assertEquals("Cita confirmada", ok.mensaje());
        assertFalse(error.esExito());
        assertNull(error.cita());
        assertEquals(CodigoError.CITA_NO_MODIFICABLE, error.codigoError());
        assertEquals("", error.mensaje());
        assertFalse(new RespuestaCitaDTO(null, "", null).esExito());
    }
}

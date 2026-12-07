package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas del modelo de CU02 (DEC-103): notificación nueva y cambios de estado. */
class NotificacionTest {

    private static final LocalDateTime CREADA = LocalDateTime.of(2026, 12, 10, 10, 0);

    @Test
    @DisplayName("CP-CU02-32: Una notificación nueva es PENDIENTE, sin id, sin intentos y sin fechas de envío ni lectura")
    void nueva() {
        Notificacion n = Notificacion.nueva("12345678Z", TipoNotificacion.INFORME_DISPONIBLE, 7, "Asunto", "Mensaje",
                CREADA);

        assertEquals(0, n.id());
        assertEquals(EstadoNotificacion.PENDIENTE, n.estado());
        assertEquals(0, n.intentos());
        assertEquals(CREADA, n.fechaCreacion());
        assertNull(n.fechaEnvio());
        assertNull(n.fechaLectura());
    }

    @Test
    @DisplayName("CP-CU02-33: enviada suma un intento y fija la fecha de envío; leida fija la de lectura; el original no cambia")
    void cambiosDeEstado() {
        Notificacion nueva = Notificacion.nueva("12345678Z", TipoNotificacion.RECORDATORIO_CITA, 5, "A", "B", CREADA);
        LocalDateTime envio = CREADA.plusMinutes(1);
        LocalDateTime lectura = CREADA.plusHours(2);

        Notificacion enviada = nueva.enviada(envio);
        Notificacion leida = enviada.leida(lectura);

        assertEquals(EstadoNotificacion.ENVIADA, enviada.estado());
        assertEquals(1, enviada.intentos());
        assertEquals(envio, enviada.fechaEnvio());
        assertEquals(EstadoNotificacion.LEIDA, leida.estado());
        assertEquals(1, leida.intentos());
        assertEquals(envio, leida.fechaEnvio());
        assertEquals(lectura, leida.fechaLectura());
        assertEquals(EstadoNotificacion.PENDIENTE, nueva.estado());
    }

    @Test
    @DisplayName("CP-CU02-34: Los textos nulos se guardan como cadena vacía")
    void textosNulos() {
        Notificacion n = new Notificacion(1, null, TipoNotificacion.INFORME_DISPONIBLE, 1, null, null,
                EstadoNotificacion.PENDIENTE, 0, CREADA, null, null);

        assertEquals("", n.dniPaciente());
        assertEquals("", n.asunto());
        assertEquals("", n.mensaje());
    }
}

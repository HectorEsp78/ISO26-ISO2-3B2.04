package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de los textos de CU02 en el cliente (CP-CU02-nn). */
class FormatosNotificacionesTest {

    @Test
    @DisplayName("CP-CU02-30: los 3 tipos y los 3 estados tienen texto, distinto cada uno (RN-02)")
    void textosDeTiposYEstados() {
        assertEquals("Informe disponible", FormatosNotificaciones.tipo(TipoNotificacion.INFORME_DISPONIBLE));
        assertEquals("Recordatorio de cita", FormatosNotificaciones.tipo(TipoNotificacion.RECORDATORIO_CITA));
        assertEquals("Preparación de la prueba", FormatosNotificaciones.tipo(TipoNotificacion.PREPARACION_PRUEBA));
        assertEquals("Pendiente de envío", FormatosNotificaciones.estado(EstadoNotificacion.PENDIENTE));
        assertEquals("Sin leer", FormatosNotificaciones.estado(EstadoNotificacion.ENVIADA));
        assertEquals("Leída", FormatosNotificaciones.estado(EstadoNotificacion.LEIDA));
        for (TipoNotificacion t : TipoNotificacion.values()) {
            assertFalse(FormatosNotificaciones.tipo(t).isBlank());
        }
        for (EstadoNotificacion e : EstadoNotificacion.values()) {
            assertFalse(FormatosNotificaciones.estado(e).isBlank());
        }
    }

    @Test
    @DisplayName("CP-CU02-85: solo las leídas dejan de estar «sin leer»")
    void sinLeer() {
        for (EstadoNotificacion e : EstadoNotificacion.values()) {
            Notificacion n = new Notificacion(1, "12345678Z", TipoNotificacion.INFORME_DISPONIBLE, 1, "a", "m", e, 0,
                    LocalDateTime.of(2026, 12, 7, 9, 0), null, null);
            assertEquals(e != EstadoNotificacion.LEIDA, FormatosNotificaciones.sinLeer(n));
        }
    }

    @Test
    @DisplayName("CP-CU02-86: la fecha se escribe dd/mm/aaaa hh:mm y, si falta, «—»")
    void fechas() {
        assertEquals("07/12/2026 09:05", FormatosNotificaciones.fechaHora(LocalDateTime.of(2026, 12, 7, 9, 5)));
        assertEquals("—", FormatosNotificaciones.fechaHora(null));
    }

    @Test
    @DisplayName("CP-CU02-87: mensajes de error: de campo, de notificación no encontrada y los comunes")
    void mensajes() {
        assertEquals("Falta un campo obligatorio.", MensajesNotificaciones.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("Falta el campo obligatorio «DNI/NIE».",
                MensajesNotificaciones.mensaje(CodigoError.CAMPO_OBLIGATORIO, "dni"));
        assertEquals("Hay un campo con un formato no válido.",
                MensajesNotificaciones.mensaje(CodigoError.CAMPO_NO_VALIDO, "otro"));
        assertTrue(MensajesNotificaciones.mensaje(CodigoError.CAMPO_NO_VALIDO, "dni").contains("DNI"));
        assertEquals("Esa notificación no está entre las tuyas.",
                MensajesNotificaciones.mensaje(CodigoError.NOTIFICACION_NO_ENCONTRADA, null));
        assertEquals(MensajesError.mensaje(CodigoError.SIN_CONEXION, null),
                MensajesNotificaciones.mensaje(CodigoError.SIN_CONEXION, null));
        assertNotNull(MensajesNotificaciones.formatoEsperado(null));
    }
}

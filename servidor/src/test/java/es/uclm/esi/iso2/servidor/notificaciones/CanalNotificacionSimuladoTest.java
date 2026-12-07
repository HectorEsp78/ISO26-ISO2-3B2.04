package es.uclm.esi.iso2.servidor.notificaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de {@link CanalNotificacionSimulado}. */
class CanalNotificacionSimuladoTest {

    @Test
    @DisplayName("CP-CU02-03: enviar una notificación con la versión simulada no lanza ninguna excepción")
    void enviarNoLanza() {
        Notificacion n = Notificacion.nueva("12345678Z", TipoNotificacion.INFORME_DISPONIBLE, 1, "Asunto", "Mensaje",
                LocalDateTime.of(2026, 12, 10, 10, 0));
        ICanalNotificacion canal = new CanalNotificacionSimulado();

        canal.enviar(n);
        canal.enviar(n.enviada(LocalDateTime.of(2026, 12, 10, 10, 1)));

        assertEquals("Asunto", n.asunto());
    }
}

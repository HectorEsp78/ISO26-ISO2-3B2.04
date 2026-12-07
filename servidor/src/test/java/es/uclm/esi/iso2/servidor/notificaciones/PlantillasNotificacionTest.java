package es.uclm.esi.iso2.servidor.notificaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de {@link PlantillasNotificacion}: los textos de los tres tipos y qué preparación se avisa. */
class PlantillasNotificacionTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 10, 10, 0);
    private static final Cita CITA = new Cita(5, "12345678Z", 2, 1, LocalDateTime.of(2026, 12, 11, 9, 5), 30,
            EstadoCita.PROGRAMADA, "");

    @Test
    @DisplayName("CP-CU02-02: el aviso de informe no contiene datos clínicos y respeta los límites (RN-08)")
    void informeSinDatosClinicos() {
        Notificacion n = PlantillasNotificacion.informeDisponible("12345678Z", 7, AHORA);

        assertEquals(TipoNotificacion.INFORME_DISPONIBLE, n.tipo());
        assertEquals(7, n.idOrigen());
        assertEquals(EstadoNotificacion.PENDIENTE, n.estado());
        assertEquals(0, n.intentos());
        assertEquals(AHORA, n.fechaCreacion());
        assertFalse(n.asunto().isEmpty());
        assertTrue(n.asunto().length() <= Notificacion.MAX_ASUNTO);
        assertTrue(n.mensaje().length() <= Notificacion.MAX_MENSAJE);
        String texto = (n.asunto() + " " + n.mensaje()).toLowerCase();
        assertFalse(texto.contains("hallazgo"));
        assertFalse(texto.contains("conclusi"));
    }

    @Test
    @DisplayName("CP-CU02-66: El recordatorio incluye tipo de prueba, fecha y hora de la cita")
    void textoDelRecordatorio() {
        Notificacion n = PlantillasNotificacion.recordatorioCita(CITA, "Resonancia magnética", AHORA);

        assertEquals(TipoNotificacion.RECORDATORIO_CITA, n.tipo());
        assertEquals(5, n.idOrigen());
        assertEquals("12345678Z", n.dniPaciente());
        assertTrue(n.mensaje().contains("Resonancia magnética"));
        assertTrue(n.mensaje().contains("11/12/2026"));
        assertTrue(n.mensaje().contains("09:05"));
    }

    @Test
    @DisplayName("CP-CU02-67: La preparación incluye el texto del catálogo; si es muy larga, el mensaje se corta en 500")
    void textoDeLaPreparacion() {
        Notificacion normal = PlantillasNotificacion.preparacionPrueba(CITA, "Resonancia", "  Acudir en ayunas  ", AHORA);
        Notificacion larga = PlantillasNotificacion.preparacionPrueba(CITA, "Resonancia", "x".repeat(900), AHORA);

        assertEquals(TipoNotificacion.PREPARACION_PRUEBA, normal.tipo());
        assertTrue(normal.mensaje().endsWith("Acudir en ayunas"));
        assertEquals(Notificacion.MAX_MENSAJE, larga.mensaje().length());
        assertTrue(larga.asunto().length() <= Notificacion.MAX_ASUNTO);
    }

    @Test
    @DisplayName("CP-CU02-16/17: preparación notificable → no vacía y distinta de «No requiere preparación»")
    void preparacionNotificable() {
        for (String sinAviso : new String[] {null, "", "   ", "No requiere preparación", "no requiere preparación",
                "  NO REQUIERE PREPARACIÓN  "}) {
            assertFalse(PlantillasNotificacion.preparacionNotificable(sinAviso), "«" + sinAviso + "»");
        }
        for (String conAviso : new String[] {"Acudir en ayunas", "No requiere preparación previa salvo ayuno",
                "x"}) {
            assertTrue(PlantillasNotificacion.preparacionNotificable(conAviso), "«" + conAviso + "»");
        }
    }
}

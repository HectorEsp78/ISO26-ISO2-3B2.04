package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.Optional;
import java.util.OptionalDouble;

import org.junit.jupiter.api.*;

/** Pruebas de los textos que ve el médico en CU11. */
class MensajesYFormatosEstadisticasTest {

    @Test
    @DisplayName("CP-CU11-72: mensajes de error de cada campo y de un campo desconocido")
    void mensajes() {
        assertEquals("Falta el campo obligatorio «Desde».", MensajesEstadisticas.mensaje(CodigoError.CAMPO_OBLIGATORIO,
                "desde"));
        assertEquals("El campo «Médico» no es válido: debe ser un identificador de 1 a 20 caracteres.",
                MensajesEstadisticas.mensaje(CodigoError.CAMPO_NO_VALIDO, "idMedico"));
        assertEquals("El campo «Hasta» no es válido: debe ser una fecha dd/mm/aaaa que no sea anterior a «Desde».",
                MensajesEstadisticas.mensaje(CodigoError.CAMPO_NO_VALIDO, "hasta"));
        assertEquals("Falta un campo obligatorio.", MensajesEstadisticas.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("Hay un campo con un formato no válido.",
                MensajesEstadisticas.mensaje(CodigoError.CAMPO_NO_VALIDO, "otro"));
        assertEquals("un valor válido", MensajesEstadisticas.formatoEsperado(null));
        assertEquals("Tipo de prueba", MensajesEstadisticas.etiqueta("idTipoPrueba"));
    }

    @Test
    @DisplayName("CP-CU11-73: fechas dd/mm/aaaa; vacía o mal escrita → vacío")
    void fechas() {
        assertEquals(Optional.of(LocalDate.of(2026, 12, 1)), FormatosEstadisticas.fecha(" 01/12/2026 "));
        assertEquals(Optional.empty(), FormatosEstadisticas.fecha(null));
        assertEquals(Optional.empty(), FormatosEstadisticas.fecha(""));
        assertEquals(Optional.empty(), FormatosEstadisticas.fecha("2026-12-01"));
    }

    @Test
    @DisplayName("CP-CU11-74: porcentajes, esperas, prioridades y duraciones")
    void formatos() {
        assertEquals("75,0 %", FormatosEstadisticas.porcentaje(OptionalDouble.of(75)));
        assertEquals(FormatosEstadisticas.GUION, FormatosEstadisticas.porcentaje(OptionalDouble.empty()));
        assertEquals("3,5 días (2)", FormatosEstadisticas.espera(new DatosEspera(2, 7, 5)));
        assertEquals(FormatosEstadisticas.GUION, FormatosEstadisticas.espera(new DatosEspera(0, 0, 0)));
        assertEquals("5 días", FormatosEstadisticas.esperaMaxima(new DatosEspera(2, 7, 5)));
        assertEquals("1 día", FormatosEstadisticas.esperaMaxima(new DatosEspera(1, 1, 1)));
        assertEquals(FormatosEstadisticas.GUION, FormatosEstadisticas.esperaMaxima(new DatosEspera(0, 0, 0)));
        assertEquals("Urgente", FormatosEstadisticas.prioridad(Prioridad.URGENTE));
        assertEquals("Preferente", FormatosEstadisticas.prioridad(Prioridad.PREFERENTE));
        assertEquals("Ordinario", FormatosEstadisticas.prioridad(Prioridad.ORDINARIO));
        assertEquals("45 min", FormatosEstadisticas.duracion(45));
        assertEquals("2 h", FormatosEstadisticas.duracion(120));
        assertEquals("2 h 15 min", FormatosEstadisticas.duracion(135));
    }

    @Test
    @DisplayName("CP-CU21-56: la ayuda del uso por médico y los mensajes de CU11 no cambian")
    void mensajesDeCu21YCu11() {
        assertEquals("No tienes solicitudes en el periodo.", MensajesEstadisticas.SIN_DATOS);
        assertEquals("Ninguna de tus solicitudes del periodo tiene cita.", MensajesEstadisticas.SIN_CITAS);
        assertEquals("Citas no canceladas de tus solicitudes en cada recurso.", MensajesEstadisticas.USO);
        assertEquals("No hay solicitudes en el periodo.", MensajesEstadisticas.SIN_DATOS_GLOBAL);
        assertEquals("Ninguna solicitud del periodo tiene cita.", MensajesEstadisticas.SIN_CITAS_GLOBAL);
        assertEquals("Citas no canceladas de todas las solicitudes en cada recurso.", MensajesEstadisticas.USO_GLOBAL);
        assertTrue(MensajesEstadisticas.USO_MEDICOS.startsWith("Solicitudes de cada médico por estado."));
        assertTrue(MensajesEstadisticas.ESPERAS_GLOBAL.contains("de todos los médicos"));
    }
}

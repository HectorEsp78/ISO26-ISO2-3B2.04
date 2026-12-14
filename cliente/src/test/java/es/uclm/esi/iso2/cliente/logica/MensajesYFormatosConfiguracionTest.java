package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Textos y formatos de la pantalla de CU17. */
class MensajesYFormatosConfiguracionTest {

    private static final TipoPrueba ACTIVO = new TipoPrueba(1, "Rx", 15, "", true, false, true);
    private static final TipoPrueba INACTIVO = new TipoPrueba(2, "Gammagrafía", 45, "", false, true, false);

    private static TramoHorario t(int h1, int m1, int h2, int m2) {
        return new TramoHorario(LocalTime.of(h1, m1), LocalTime.of(h2, m2));
    }

    @Test
    @DisplayName("Etiquetas y formato esperado de cada campo")
    void etiquetas() {
        String[] campos = {"idTipoPrueba", "nombre", "duracionMinutos", "preparacion", "requiereContraste",
                "requiereConsentimiento", "activo", "dia", "tramos"};
        for (String campo : campos) {
            assertFalse(MensajesConfiguracion.etiqueta(campo).isEmpty(), campo);
        }
        assertEquals("Nombre", MensajesConfiguracion.etiqueta("nombre"));
        assertEquals("Duración", MensajesConfiguracion.etiqueta("duracionMinutos"));
        assertEquals("Horario", MensajesConfiguracion.etiqueta("tramos"));
        assertEquals("", MensajesConfiguracion.etiqueta("otro"));
        assertEquals("", MensajesConfiguracion.etiqueta(null));
        for (String campo : new String[] {"idTipoPrueba", "nombre", "duracionMinutos", "preparacion", "dia", "tramos"}) {
            assertFalse(MensajesConfiguracion.formatoEsperado(campo).equals("un valor válido"), campo);
        }
        assertEquals("un valor válido", MensajesConfiguracion.formatoEsperado(null));
        assertEquals("un valor válido", MensajesConfiguracion.formatoEsperado("activo"));
    }

    @Test
    @DisplayName("Mensajes de error, con y sin campo")
    void mensajes() {
        assertEquals("Falta un campo obligatorio.", MensajesConfiguracion.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("Falta el campo obligatorio «Nombre».",
                MensajesConfiguracion.mensaje(CodigoError.CAMPO_OBLIGATORIO, "nombre"));
        assertEquals("Hay un campo con un formato no válido.", MensajesConfiguracion.mensaje(CodigoError.CAMPO_NO_VALIDO, null));
        assertEquals("El campo «Duración» no es válido: debe ser un número de minutos entre 5 y 480, de 5 en 5.",
                MensajesConfiguracion.mensaje(CodigoError.CAMPO_NO_VALIDO, "duracionMinutos"));
        assertEquals("Ya hay un tipo de prueba con ese nombre.",
                MensajesConfiguracion.mensaje(CodigoError.TIPO_PRUEBA_DUPLICADO, "nombre"));
        assertEquals("Ese tipo de prueba ya no existe. Actualiza la lista.",
                MensajesConfiguracion.mensaje(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, null));
        assertTrue(MensajesConfiguracion.mensaje(CodigoError.HORARIO_SOLAPADO, "tramos").contains("solapan"));
        assertTrue(MensajesConfiguracion.mensaje(CodigoError.SIN_CONEXION, null).contains("conexión"));
        assertTrue(MensajesConfiguracion.mensaje(CodigoError.ERROR_INTERNO, null).contains("servidor"));
    }

    @Test
    @DisplayName("Mensaje al guardar el horario de un día")
    void horarioGuardado() {
        assertEquals("Horario del lunes guardado.", MensajesConfiguracion.horarioGuardado(1, false));
        assertEquals("El domingo queda cerrado.", MensajesConfiguracion.horarioGuardado(7, true));
    }

    @Test
    @DisplayName("Nombre de los días: 1 es lunes y 7 domingo; fuera de rango, vacío")
    void nombreDia() {
        assertEquals("Lunes", FormatosConfiguracion.nombreDia(1));
        assertEquals("Miércoles", FormatosConfiguracion.nombreDia(3));
        assertEquals("Domingo", FormatosConfiguracion.nombreDia(7));
        assertEquals("", FormatosConfiguracion.nombreDia(0));
        assertEquals("", FormatosConfiguracion.nombreDia(8));
    }

    @Test
    @DisplayName("Columnas de la tabla de tipos")
    void tipos() {
        assertEquals("Sí", FormatosConfiguracion.si(true));
        assertEquals("No", FormatosConfiguracion.si(false));
        assertEquals("Activo", FormatosConfiguracion.estado(ACTIVO));
        assertEquals("Inactivo", FormatosConfiguracion.estado(INACTIVO));
        assertEquals("15 min", FormatosConfiguracion.duracion(ACTIVO));
        assertEquals("Desactivar", FormatosConfiguracion.accionEstado(ACTIVO));
        assertEquals("Activar", FormatosConfiguracion.accionEstado(INACTIVO));
    }

    @Test
    @DisplayName("Tramos: se escriben como 08:00-14:00, 16:00-20:00 y un día sin tramos es «Cerrado»")
    void tramosATexto() {
        assertEquals("", FormatosConfiguracion.tramosATexto(List.of()));
        assertEquals("08:00-20:00", FormatosConfiguracion.tramosATexto(List.of(t(8, 0, 20, 0))));
        assertEquals("08:00-14:30, 16:05-20:00",
                FormatosConfiguracion.tramosATexto(List.of(t(8, 0, 14, 30), t(16, 5, 20, 0))));
        List<TramoSemanal> horario = List.of(new TramoSemanal(1, LocalTime.of(8, 0), LocalTime.of(14, 0)),
                new TramoSemanal(1, LocalTime.of(16, 0), LocalTime.of(20, 0)),
                new TramoSemanal(3, LocalTime.of(9, 0), LocalTime.of(10, 0)));
        assertEquals("08:00-14:00, 16:00-20:00", FormatosConfiguracion.horarioDelDia(horario, 1));
        assertEquals("09:00-10:00", FormatosConfiguracion.horarioDelDia(horario, 3));
        assertEquals("Cerrado", FormatosConfiguracion.horarioDelDia(horario, 2));
        assertEquals(List.of(t(9, 0, 10, 0)), FormatosConfiguracion.tramosDelDia(horario, 3));
    }

    @Test
    @DisplayName("Tramos: se leen con comas, punto y coma, guion o raya y espacios; vacío o «cerrado» es sin tramos")
    void textoATramos() {
        assertEquals(List.of(), FormatosConfiguracion.textoATramos(null));
        assertEquals(List.of(), FormatosConfiguracion.textoATramos("   "));
        assertEquals(List.of(), FormatosConfiguracion.textoATramos("Cerrado"));
        assertEquals(List.of(), FormatosConfiguracion.textoATramos(" cerrado "));
        assertEquals(List.of(t(8, 0, 20, 0)), FormatosConfiguracion.textoATramos("08:00-20:00"));
        assertEquals(List.of(t(8, 0, 14, 0), t(16, 0, 20, 0)), FormatosConfiguracion.textoATramos("08:00-14:00, 16:00-20:00"));
        assertEquals(List.of(t(8, 0, 14, 0), t(16, 0, 20, 0)), FormatosConfiguracion.textoATramos("08:00 – 14:00;16:00-20:00"));
    }

    @Test
    @DisplayName("Tramos mal escritos: se rechazan con IllegalArgumentException")
    void textoATramosMalo() {
        for (String malo : new String[] {"8:00-14:00", "08:00", "08:00-14:00-16:00", "08:00-", "-14:00", "08:00-25:00",
                "08:00-14:00,", "08:00-14:00, abc", "ocho-diez", "08:00/14:00"}) {
            assertThrows(IllegalArgumentException.class, () -> FormatosConfiguracion.textoATramos(malo),
                    "Debería rechazarse: «" + malo + "»");
        }
    }
}

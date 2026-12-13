package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;

import java.util.OptionalDouble;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU11 (DEC-052 y DEC-096) sobre {@link FormatosEstadisticas} y
 * {@link MensajesEstadisticas}: cómo ve el médico los porcentajes, las esperas y los tiempos, y los
 * textos de la especificación. Complementan a {@code MensajesYFormatosEstadisticasTest} (CP-CU11-72
 * a 74).
 */
class FormatosYMensajesEstadisticasPruebasCU11Test {

    @Test
    @DisplayName("CP-CU11-133: porcentajes con un decimal y coma: 0, 100, un tercio y dos tercios; sin dato, un guion (FA-06)")
    void cp133Porcentajes() {
        assertEquals("0,0 %", FormatosEstadisticas.porcentaje(OptionalDouble.of(0)));
        assertEquals("100,0 %", FormatosEstadisticas.porcentaje(OptionalDouble.of(100)));
        assertEquals("33,3 %", FormatosEstadisticas.porcentaje(OptionalDouble.of(100.0 / 3)));
        assertEquals("66,7 %", FormatosEstadisticas.porcentaje(OptionalDouble.of(200.0 / 3)));
        assertEquals("—", FormatosEstadisticas.porcentaje(OptionalDouble.empty()));
    }

    @Test
    @DisplayName("CP-CU11-134: espera media con un decimal y el número de solicitudes; sin solicitudes, un guion")
    void cp134EsperaMedia() {
        assertEquals("3,5 días (2)", FormatosEstadisticas.espera(new DatosEspera(2, 7, 5)));
        assertEquals("0,0 días (1)", FormatosEstadisticas.espera(new DatosEspera(1, 0, 0)));
        assertEquals("—", FormatosEstadisticas.espera(new DatosEspera(0, 0, 0)));
    }

    @Test
    @DisplayName("CP-CU11-135: espera máxima en singular o plural; sin solicitudes, un guion")
    void cp135EsperaMaxima() {
        assertEquals("—", FormatosEstadisticas.esperaMaxima(new DatosEspera(0, 0, 0)));
        assertEquals("0 días", FormatosEstadisticas.esperaMaxima(new DatosEspera(1, 0, 0)));
        assertEquals("1 día", FormatosEstadisticas.esperaMaxima(new DatosEspera(1, 1, 1)));
        assertEquals("5 días", FormatosEstadisticas.esperaMaxima(new DatosEspera(2, 10, 5)));
    }

    @Test
    @DisplayName("CP-CU11-136: tiempo reservado en minutos, horas, o horas y minutos")
    void cp136Duracion() {
        assertEquals("0 min", FormatosEstadisticas.duracion(0));
        assertEquals("59 min", FormatosEstadisticas.duracion(59));
        assertEquals("1 h", FormatosEstadisticas.duracion(60));
        assertEquals("1 h 1 min", FormatosEstadisticas.duracion(61));
        assertEquals("2 h 15 min", FormatosEstadisticas.duracion(135));
        assertEquals("24 h", FormatosEstadisticas.duracion(1440));
    }

    @Test
    @DisplayName("CP-CU11-137: etiqueta y formato de cada campo, mensajes de campo y mensajes de FA-04 y FA-05 de la especificación")
    void cp137Mensajes() {
        assertEquals("Médico", MensajesEstadisticas.etiqueta(ProtocoloEstadisticas.CAMPO_MEDICO));
        assertEquals("Desde", MensajesEstadisticas.etiqueta(ProtocoloEstadisticas.CAMPO_DESDE));
        assertEquals("Hasta", MensajesEstadisticas.etiqueta(ProtocoloEstadisticas.CAMPO_HASTA));
        assertEquals("Tipo de prueba", MensajesEstadisticas.etiqueta(ProtocoloEstadisticas.CAMPO_TIPO_PRUEBA));
        assertEquals("", MensajesEstadisticas.etiqueta("otro"));
        assertEquals("", MensajesEstadisticas.etiqueta(null));
        assertEquals("un valor válido", MensajesEstadisticas.formatoEsperado("otro"));

        assertEquals("El campo «Médico» no es válido: debe ser un identificador de 1 a 20 caracteres.",
                MensajesEstadisticas.mensaje(CodigoError.CAMPO_NO_VALIDO, ProtocoloEstadisticas.CAMPO_MEDICO));
        assertEquals("El campo «Tipo de prueba» no es válido: debe ser un tipo de prueba que exista.",
                MensajesEstadisticas.mensaje(CodigoError.CAMPO_NO_VALIDO, ProtocoloEstadisticas.CAMPO_TIPO_PRUEBA));
        assertEquals("Falta el campo obligatorio «Hasta».",
                MensajesEstadisticas.mensaje(CodigoError.CAMPO_OBLIGATORIO, ProtocoloEstadisticas.CAMPO_HASTA));
        assertEquals("Falta un campo obligatorio.", MensajesEstadisticas.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("Hay un campo con un formato no válido.",
                MensajesEstadisticas.mensaje(CodigoError.CAMPO_NO_VALIDO, null));

        assertEquals("No tienes solicitudes en el periodo.", MensajesEstadisticas.SIN_DATOS);
        assertEquals("Ninguna de tus solicitudes del periodo tiene cita.", MensajesEstadisticas.SIN_CITAS);
    }
}

package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU15 sobre los textos que ve el usuario: {@link FormatosListasEspera} y
 * {@link MensajesListasEspera}. Casos CP-CU15-01, 07 y 13..19, 22..24, 36..42 y 44..45.
 */
class FormatosYMensajesListasEsperaPruebasCU15Test {

    @Test
    @DisplayName("CP-CU15-01: prioridades y estados se muestran con su texto en español y vacío si no hay valor")
    void prioridadYEstado() {
        assertEquals("Urgente", FormatosListasEspera.prioridad(Prioridad.URGENTE));
        assertEquals("Preferente", FormatosListasEspera.prioridad(Prioridad.PREFERENTE));
        assertEquals("Ordinario", FormatosListasEspera.prioridad(Prioridad.ORDINARIO));
        assertEquals("", FormatosListasEspera.prioridad(null));
        assertEquals("En espera", FormatosListasEspera.estado(EstadoListaEspera.EN_ESPERA));
        assertEquals("Asignada", FormatosListasEspera.estado(EstadoListaEspera.ASIGNADA));
        assertEquals("Retirada", FormatosListasEspera.estado(EstadoListaEspera.RETIRADA));
        assertEquals("", FormatosListasEspera.estado(null));
    }

    @Test
    @DisplayName("CP-CU15-28: fechas, horas, intervalos, duraciones y códigos de solicitud se muestran con el formato de la pantalla")
    void fechasYCodigos() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 15, 10, 0);
        assertEquals("15/12/2026", FormatosListasEspera.fecha(LocalDate.of(2026, 12, 15)));
        assertEquals("10:00", FormatosListasEspera.hora(LocalTime.of(10, 0)));
        assertEquals("15/12/2026 10:00", FormatosListasEspera.fechaHora(inicio));
        assertEquals("15/12/2026 10:00–10:45", FormatosListasEspera.intervalo(inicio, inicio.plusMinutes(45)));
        assertEquals("", FormatosListasEspera.intervalo(null, inicio));
        assertEquals("", FormatosListasEspera.intervalo(inicio, null));
        assertEquals("45 min", FormatosListasEspera.duracion(45));
        assertEquals("SOL-45", FormatosListasEspera.codigoSolicitud(45));
        assertEquals("—", FormatosListasEspera.oGuion(""));
        assertEquals("—", FormatosListasEspera.oGuion(null));
        assertEquals("texto", FormatosListasEspera.oGuion("texto"));
        assertEquals("", FormatosListasEspera.fecha(null));
    }

    @Test
    @DisplayName("CP-CU15-13/14/19: los errores de campo nombran el campo y, si no es válido, el formato esperado")
    void mensajesDeCampo() {
        assertEquals("Falta el campo obligatorio «ID de solicitud».",
                MensajesListasEspera.mensaje(CodigoError.CAMPO_OBLIGATORIO, "idSolicitud"));
        assertEquals("Falta un campo obligatorio.", MensajesListasEspera.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("El campo «Motivo» no es válido: debe ser un texto de entre 1 y 255 caracteres.",
                MensajesListasEspera.mensaje(CodigoError.CAMPO_NO_VALIDO, "motivo"));
        assertEquals("El campo «Observaciones» no es válido: debe ser un texto de hasta 500 caracteres.",
                MensajesListasEspera.mensaje(CodigoError.CAMPO_NO_VALIDO, "observaciones"));
        assertEquals("Hay un campo con un formato no válido.", MensajesListasEspera.mensaje(CodigoError.CAMPO_NO_VALIDO, null));
        assertTrue(MensajesListasEspera.mensaje(CodigoError.CAMPO_NO_VALIDO, "dniPaciente").contains("DNI"));
        assertTrue(MensajesListasEspera.mensaje(CodigoError.CAMPO_NO_VALIDO, "hasta").contains("no anterior a «Desde»"));
        assertTrue(MensajesListasEspera.mensaje(CodigoError.CAMPO_NO_VALIDO, "duracionMinutos").contains("minutos"));
    }

    @Test
    @DisplayName("CP-CU15-15..18, 24, 26, 27, 45: cada código propio de CU15 y de solicitudes y pacientes tiene un mensaje concreto")
    void mensajesPropios() {
        assertEquals("No existe esa entrada en la lista de espera.",
                MensajesListasEspera.mensaje(CodigoError.ENTRADA_ESPERA_NO_ENCONTRADA, null));
        assertEquals("La solicitud ya tiene una entrada activa (EN_ESPERA) en la lista.",
                MensajesListasEspera.mensaje(CodigoError.ENTRADA_ESPERA_DUPLICADA, "45"));
        assertEquals("La entrada ya está asignada o retirada y es de solo lectura.",
                MensajesListasEspera.mensaje(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE, null));
        assertEquals("La nueva prioridad debe ser distinta a la actual.",
                MensajesListasEspera.mensaje(CodigoError.PRIORIDAD_SIN_CAMBIO, null));
        assertEquals("No existe ninguna solicitud con ese identificador.",
                MensajesListasEspera.mensaje(CodigoError.SOLICITUD_NO_ENCONTRADA, null));
        assertEquals("La solicitud no está en estado PENDIENTE_DE_CITAR.",
                MensajesListasEspera.mensaje(CodigoError.SOLICITUD_NO_MODIFICABLE, null));
        assertTrue(MensajesListasEspera.mensaje(CodigoError.PACIENTE_DE_BAJA, "dniPaciente").contains("dado de baja"));
    }

    @Test
    @DisplayName("CP-CU15-30/37..42: sin huecos, fuera de agenda y solapes tienen mensaje propio; los solapes avisan de que se actualizarán los huecos (FA-07, FA-08)")
    void mensajesDeHuecos() {
        assertEquals("No hay huecos disponibles para el recurso y rango de fechas indicados.",
                MensajesListasEspera.mensaje(CodigoError.SIN_HUECOS_DISPONIBLES, null));
        assertEquals("El hueco seleccionado queda fuera de una franja disponible de la agenda.",
                MensajesListasEspera.mensaje(CodigoError.FUERA_DE_AGENDA, null));
        assertTrue(MensajesListasEspera.mensaje(CodigoError.SOLAPE_RECURSO, "12").contains("Se actualizarán los huecos"));
        assertTrue(MensajesListasEspera.mensaje(CodigoError.SOLAPE_PACIENTE, "12").contains("Se actualizarán los huecos"));
    }

    @Test
    @DisplayName("CP-CU15-48: un código que CU15 no trata usa el mensaje general (por ejemplo, sin conexión)")
    void mensajeGeneral() {
        assertEquals(MensajesError.mensaje(CodigoError.SIN_CONEXION, null),
                MensajesListasEspera.mensaje(CodigoError.SIN_CONEXION, null));
    }

    @Test
    @DisplayName("CP-CU15-13: las etiquetas de todos los campos del formulario tienen texto y un campo desconocido se muestra tal cual")
    void etiquetas() {
        assertEquals("Entrada", MensajesListasEspera.etiqueta("idEntrada"));
        assertEquals("ID de solicitud", MensajesListasEspera.etiqueta("idSolicitud"));
        assertEquals("DNI/NIE del paciente", MensajesListasEspera.etiqueta("dniPaciente"));
        assertEquals("Tipo de prueba", MensajesListasEspera.etiqueta("idTipoPrueba"));
        assertEquals("Prioridad", MensajesListasEspera.etiqueta("prioridad"));
        assertEquals("Estado", MensajesListasEspera.etiqueta("estado"));
        assertEquals("Recurso", MensajesListasEspera.etiqueta("idRecurso"));
        assertEquals("Desde", MensajesListasEspera.etiqueta("desde"));
        assertEquals("Hasta", MensajesListasEspera.etiqueta("hasta"));
        assertEquals("Hueco", MensajesListasEspera.etiqueta("inicio"));
        assertEquals("Duración (min)", MensajesListasEspera.etiqueta("duracionMinutos"));
        assertEquals("otroCampo", MensajesListasEspera.etiqueta("otroCampo"));
        assertEquals("un valor válido", MensajesListasEspera.formatoEsperado("otroCampo"));
        assertEquals("un número entero positivo", MensajesListasEspera.formatoEsperado("idEntrada"));
        assertEquals("Urgente, Preferente u Ordinario", MensajesListasEspera.formatoEsperado("prioridad"));
        assertEquals("uno de los de la lista", MensajesListasEspera.formatoEsperado("idRecurso"));
        assertEquals("una fecha dd/mm/aaaa", MensajesListasEspera.formatoEsperado("desde"));
    }
}

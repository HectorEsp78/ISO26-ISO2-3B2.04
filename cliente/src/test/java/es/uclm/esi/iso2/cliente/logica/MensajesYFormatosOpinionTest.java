package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Textos y formatos de la pantalla de CU04. */
class MensajesYFormatosOpinionTest {

    private static final PruebaValorable PRUEBA = new PruebaValorable(2, "Ecografía abdominal",
            LocalDateTime.of(2026, 11, 5, 9, 5), false);

    @Test
    @DisplayName("Etiquetas y formato esperado de cada campo")
    void etiquetas() {
        assertEquals("DNI/NIE", MensajesOpinion.etiqueta("dni"));
        assertEquals("Categoría", MensajesOpinion.etiqueta("categoria"));
        assertEquals("Prueba", MensajesOpinion.etiqueta("idPrueba"));
        assertEquals("Descripción", MensajesOpinion.etiqueta("descripcion"));
        assertEquals("Trato recibido", MensajesOpinion.etiqueta("trato"));
        assertEquals("Tiempo de espera", MensajesOpinion.etiqueta("espera"));
        assertEquals("Instalaciones", MensajesOpinion.etiqueta("instalaciones"));
        assertEquals("Comentario", MensajesOpinion.etiqueta("comentario"));
        assertEquals("", MensajesOpinion.etiqueta("otro"));
        assertEquals("", MensajesOpinion.etiqueta(null));
        for (String campo : new String[] {"dni", "categoria", "idPrueba", "descripcion", "comentario", "trato", "espera",
                "instalaciones", "otro"}) {
            assertFalse(MensajesOpinion.formatoEsperado(campo).isEmpty());
        }
        assertEquals("un valor válido", MensajesOpinion.formatoEsperado(null));
    }

    @Test
    @DisplayName("Mensajes de error, con y sin campo")
    void mensajes() {
        assertEquals("Falta un campo obligatorio.", MensajesOpinion.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("Falta el campo obligatorio «Categoría».",
                MensajesOpinion.mensaje(CodigoError.CAMPO_OBLIGATORIO, "categoria"));
        assertEquals("Hay un campo con un formato no válido.", MensajesOpinion.mensaje(CodigoError.CAMPO_NO_VALIDO, null));
        assertEquals("El campo «Trato recibido» no es válido: debe ser una valoración de 1 a 5.",
                MensajesOpinion.mensaje(CodigoError.CAMPO_NO_VALIDO, "trato"));
        assertTrue(MensajesOpinion.mensaje(CodigoError.PACIENTE_NO_ENCONTRADO, null).contains("DNI/NIE"));
        assertTrue(MensajesOpinion.mensaje(CodigoError.PACIENTE_DE_BAJA, null).contains("baja"));
        assertTrue(MensajesOpinion.mensaje(CodigoError.PRUEBA_NO_ENCONTRADA, null).contains("pruebas realizadas"));
        assertTrue(MensajesOpinion.mensaje(CodigoError.ENCUESTA_YA_EXISTE, null).contains("una vez"));
        assertFalse(MensajesOpinion.mensaje(CodigoError.SIN_CONEXION, null).isEmpty());
    }

    @Test
    @DisplayName("Fecha, estado de la encuesta, categorías y texto de la prueba")
    void formatos() {
        assertEquals("05/11/2026 09:05", FormatosOpinion.aPantalla(PRUEBA.fechaHoraRealizacion()));
        assertEquals("—", FormatosOpinion.aPantalla(null));
        assertEquals("Pendiente", FormatosOpinion.estadoEncuesta(PRUEBA));
        assertEquals("Enviada", FormatosOpinion.estadoEncuesta(new PruebaValorable(1, "X", PRUEBA.fechaHoraRealizacion(), true)));
        assertEquals("#2 · Ecografía abdominal · 05/11/2026 09:05", FormatosOpinion.prueba(PRUEBA));
        assertEquals("", FormatosOpinion.categoria(null));
        for (CategoriaIncidencia c : CategoriaIncidencia.values()) {
            assertFalse(FormatosOpinion.categoria(c).isEmpty());
        }
        assertEquals("Atención recibida", FormatosOpinion.categoria(CategoriaIncidencia.ATENCION));
    }
}

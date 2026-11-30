package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import org.junit.jupiter.api.Test;

class MensajesErrorInformesTest {

    /** Códigos que puede producir CU09 o cualquier operación (los de CU12 no pasan por aquí). */
    private static final CodigoError[] CODIGOS_DE_CU09 = {
        CodigoError.CAMPO_OBLIGATORIO, CodigoError.CAMPO_NO_VALIDO, CodigoError.PETICION_NO_VALIDA,
        CodigoError.ERROR_INTERNO, CodigoError.SIN_CONEXION, CodigoError.RESPUESTA_NO_VALIDA,
        CodigoError.PRUEBA_NO_ENCONTRADA, CodigoError.PRUEBA_NO_REALIZADA, CodigoError.PRUEBA_NO_PERMITIDA,
        CodigoError.INFORME_YA_EXISTE, CodigoError.INFORME_NO_ENCONTRADO, CodigoError.INFORME_NO_EDITABLE,
        CodigoError.IMAGEN_FORMATO_NO_VALIDO, CodigoError.IMAGEN_DEMASIADO_GRANDE, CodigoError.IMAGEN_NO_DISPONIBLE
    };

    @Test
    void todosLosCodigosDeCu09TienenMensajePropio() {
        for (CodigoError codigo : CODIGOS_DE_CU09) {
            String mensaje = MensajesErrorInformes.mensaje(codigo, null);
            assertFalse(mensaje.isBlank(), codigo.name());
            assertFalse(mensaje.contains("inesperado"), "Sin mensaje propio: " + codigo.name());
        }
    }

    @Test
    void etiquetasDeLosCampos() {
        assertEquals("Hallazgos", MensajesErrorInformes.etiqueta("hallazgos"));
        assertEquals("Conclusión", MensajesErrorInformes.etiqueta("conclusion"));
        assertEquals("Nombre del fichero", MensajesErrorInformes.etiqueta("nombre"));
        assertEquals("Contenido de la imagen", MensajesErrorInformes.etiqueta("contenido"));
        assertEquals("Prueba", MensajesErrorInformes.etiqueta("idPrueba"));
        assertEquals("DNI/NIE", MensajesErrorInformes.etiqueta("dni"));
        assertEquals("Fecha desde", MensajesErrorInformes.etiqueta("desde"));
        assertEquals("Fecha hasta", MensajesErrorInformes.etiqueta("hasta"));
        assertEquals("otro", MensajesErrorInformes.etiqueta("otro"));
        assertEquals("", MensajesErrorInformes.etiqueta(null));
    }

    @Test
    void formatosEsperados() {
        for (String campo : new String[] {"hallazgos", "conclusion", "nombre", "idPrueba", "dni", "hasta", "otro", null}) {
            assertFalse(MensajesErrorInformes.formatoEsperado(campo).isBlank());
        }
        assertTrue(MensajesErrorInformes.formatoEsperado("hallazgos").contains("4000"));
        assertTrue(MensajesErrorInformes.formatoEsperado("conclusion").contains("1000"));
    }

    @Test
    void mensajesConYSinDetalle() {
        assertEquals("Falta un campo obligatorio.", MensajesErrorInformes.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("Hay un campo con un formato no válido.",
                MensajesErrorInformes.mensaje(CodigoError.CAMPO_NO_VALIDO, null));
        assertEquals("Ya existe un informe para esa prueba.",
                MensajesErrorInformes.mensaje(CodigoError.INFORME_YA_EXISTE, null));
        assertTrue(MensajesErrorInformes.mensaje(CodigoError.CAMPO_NO_VALIDO, "nombre").contains("«Nombre del fichero»"));
    }

    @Test
    void codigosDeOtrosCasosDeUsoTienenMensajeGenerico() {
        assertTrue(MensajesErrorInformes.mensaje(CodigoError.DNI_DUPLICADO, null).contains("DNI_DUPLICADO"));
        assertTrue(MensajesError.mensaje(CodigoError.INFORME_NO_EDITABLE, null).contains("INFORME_NO_EDITABLE"));
    }
}

package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.Optional;

import org.junit.jupiter.api.Test;

/** Clases de equivalencia y valores límite de las validaciones de CU09 (DEC-068). */
class ValidadorInformeTest {

    private final ValidadorInforme validador = new ValidadorInforme();

    private static String texto(int longitud) {
        return "a".repeat(longitud);
    }

    private static void esperar(Optional<ErrorInforme> error, CodigoError codigo, String campo) {
        assertEquals(Optional.of(new ErrorInforme(codigo, campo)), error);
    }

    @Test
    void normalizarQuitaEspaciosYConvierteNullEnVacio() {
        assertEquals("texto", validador.normalizar("  texto \n"));
        assertEquals("", validador.normalizar(null));
        assertEquals("", validador.normalizar("   "));
    }

    @Test
    void textosValidos() {
        assertTrue(validador.validarTextos("h", "c").isEmpty());
        assertTrue(validador.validarTextos(texto(4000), texto(1000)).isEmpty());
    }

    @Test
    void hallazgosObligatorios() {
        esperar(validador.validarTextos("", "c"), CodigoError.CAMPO_OBLIGATORIO, "hallazgos");
        esperar(validador.validarTextos(null, "c"), CodigoError.CAMPO_OBLIGATORIO, "hallazgos");
    }

    @Test
    void hallazgosDemasiadoLargos() {
        esperar(validador.validarTextos(texto(4001), "c"), CodigoError.CAMPO_NO_VALIDO, "hallazgos");
    }

    @Test
    void conclusionObligatoria() {
        esperar(validador.validarTextos("h", ""), CodigoError.CAMPO_OBLIGATORIO, "conclusion");
        esperar(validador.validarTextos("h", null), CodigoError.CAMPO_OBLIGATORIO, "conclusion");
    }

    @Test
    void conclusionDemasiadoLarga() {
        esperar(validador.validarTextos("h", texto(1001)), CodigoError.CAMPO_NO_VALIDO, "conclusion");
    }

    @Test
    void siFallanLosDosSeIndicaElPrimero() {
        esperar(validador.validarTextos("", ""), CodigoError.CAMPO_OBLIGATORIO, "hallazgos");
    }

    @Test
    void imagenValida() {
        assertTrue(validador.validarImagen("rx.png", FormatoImagen.PNG, 1).isEmpty());
        assertTrue(validador.validarImagen(texto(100), FormatoImagen.JPG, ValidadorInforme.TAMANO_MAXIMO).isEmpty());
    }

    @Test
    void nombreDeImagenObligatorio() {
        esperar(validador.validarImagen("", FormatoImagen.PNG, 10), CodigoError.CAMPO_OBLIGATORIO, "nombre");
        esperar(validador.validarImagen(null, FormatoImagen.PNG, 10), CodigoError.CAMPO_OBLIGATORIO, "nombre");
    }

    @Test
    void nombreDeImagenNoValido() {
        esperar(validador.validarImagen(texto(101), FormatoImagen.PNG, 10), CodigoError.CAMPO_NO_VALIDO, "nombre");
        esperar(validador.validarImagen("a/b.png", FormatoImagen.PNG, 10), CodigoError.CAMPO_NO_VALIDO, "nombre");
        esperar(validador.validarImagen("a\\b.png", FormatoImagen.PNG, 10), CodigoError.CAMPO_NO_VALIDO, "nombre");
    }

    @Test
    void formatoDeImagenNoValido() {
        esperar(validador.validarImagen("rx.gif", null, 10), CodigoError.IMAGEN_FORMATO_NO_VALIDO, null);
    }

    @Test
    void imagenVaciaYDemasiadoGrande() {
        esperar(validador.validarImagen("rx.png", FormatoImagen.PNG, 0), CodigoError.CAMPO_OBLIGATORIO, "contenido");
        esperar(validador.validarImagen("rx.png", FormatoImagen.PNG, ValidadorInforme.TAMANO_MAXIMO + 1),
                CodigoError.IMAGEN_DEMASIADO_GRANDE, null);
    }

    @Test
    void formatoSegunLaExtension() {
        assertEquals(Optional.of(FormatoImagen.JPG), FormatoImagen.desdeNombreFichero("a.JPG"));
        assertEquals(Optional.of(FormatoImagen.JPG), FormatoImagen.desdeNombreFichero("a.jpeg"));
        assertEquals(Optional.of(FormatoImagen.PNG), FormatoImagen.desdeNombreFichero("a.png"));
        assertEquals(Optional.empty(), FormatoImagen.desdeNombreFichero("a.dcm"));
        assertEquals(Optional.empty(), FormatoImagen.desdeNombreFichero(null));
    }
}

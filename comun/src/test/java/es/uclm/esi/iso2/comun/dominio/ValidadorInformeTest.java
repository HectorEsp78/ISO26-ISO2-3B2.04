package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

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

    @Nested
    @DisplayName("CU09 — Casos de prueba Each Use y Valores Límite (ValidadorInforme)")
    class CasosEachUseCu09 {

        @Test
        @DisplayName("CP-CU09-01: Textos nominales válidos tras normalización (CEV-1, CEV-2)")
        void cpCu0901TextosNominalesValidos() {
            String h = validador.normalizar("  Hallazgo; con\nsalto  ");
            String c = validador.normalizar(" Normal ");
            assertEquals("Hallazgo; con\nsalto", h);
            assertEquals("Normal", c);
            assertTrue(validador.validarTextos(h, c).isEmpty());
        }

        @Test
        @DisplayName("CP-CU09-02: Textos en límite inferior válido de 1 carácter (AVL-V1, AVL-V3)")
        void cpCu0902TextosLimiteInferior() {
            assertTrue(validador.validarTextos("a", "b").isEmpty());
        }

        @Test
        @DisplayName("CP-CU09-03: Textos en límite superior válido 4000/1000 caracteres (AVL-V2, AVL-V4)")
        void cpCu0903TextosLimiteSuperior() {
            assertTrue(validador.validarTextos(texto(ValidadorInforme.MAX_HALLAZGOS),
                    texto(ValidadorInforme.MAX_CONCLUSION)).isEmpty());
        }

        @Test
        @DisplayName("CP-CU09-04: Imagen JPG nominal válida con extensiones .JPG y .jpeg (CEV-3, CEV-4, CEV-6)")
        void cpCu0904ImagenJpgNominalValida() {
            assertEquals(Optional.of(FormatoImagen.JPG), FormatoImagen.desdeNombreFichero("torax.JPG"));
            assertEquals(Optional.of(FormatoImagen.JPG), FormatoImagen.desdeNombreFichero("rx.jpeg"));
            assertTrue(validador.validarImagen("torax.JPG", FormatoImagen.JPG, 1024).isEmpty());
        }

        @Test
        @DisplayName("CP-CU09-05: Imagen PNG en límites inferiores de nombre y tamaño (AVL-V5, CEV-5, AVL-V7)")
        void cpCu0905ImagenPngLimitesInferiores() {
            assertEquals(Optional.of(FormatoImagen.PNG), FormatoImagen.desdeNombreFichero("a.png"));
            assertTrue(validador.validarImagen("x", FormatoImagen.PNG, 1).isEmpty());
        }

        @Test
        @DisplayName("CP-CU09-06: Imagen JPG en límites superiores de 100 car. y 5 MB (AVL-V6, CEV-4, AVL-V8)")
        void cpCu0906ImagenJpgLimitesSuperiores() {
            assertTrue(validador.validarImagen(texto(ValidadorInforme.MAX_NOMBRE), FormatoImagen.JPG,
                    ValidadorInforme.TAMANO_MAXIMO).isEmpty());
        }

        static Stream<Arguments> casosTextosInvalidos() {
            return Stream.of(
                    Arguments.of("CP-CU09-21", "Hallazgos null (CEI-1)", null, "Normal",
                            CodigoError.CAMPO_OBLIGATORIO, ValidadorInforme.CAMPO_HALLAZGOS),
                    Arguments.of("CP-CU09-21", "Hallazgos vacío tras normalizar (CEI-1)",
                            validadorEstatico().normalizar("   "), "Normal",
                            CodigoError.CAMPO_OBLIGATORIO, ValidadorInforme.CAMPO_HALLAZGOS),
                    Arguments.of("CP-CU09-22", "Hallazgos 4001 car. (AVL-I1)",
                            texto(ValidadorInforme.MAX_HALLAZGOS + 1), "Normal",
                            CodigoError.CAMPO_NO_VALIDO, ValidadorInforme.CAMPO_HALLAZGOS),
                    Arguments.of("CP-CU09-23", "Conclusión null (CEI-2)", "Normal", null,
                            CodigoError.CAMPO_OBLIGATORIO, ValidadorInforme.CAMPO_CONCLUSION),
                    Arguments.of("CP-CU09-23", "Conclusión vacía tras normalizar (CEI-2)", "Normal",
                            validadorEstatico().normalizar("  "),
                            CodigoError.CAMPO_OBLIGATORIO, ValidadorInforme.CAMPO_CONCLUSION),
                    Arguments.of("CP-CU09-24", "Conclusión 1001 car. (AVL-I2)", "Normal",
                            texto(ValidadorInforme.MAX_CONCLUSION + 1),
                            CodigoError.CAMPO_NO_VALIDO, ValidadorInforme.CAMPO_CONCLUSION));
        }

        private static ValidadorInforme validadorEstatico() {
            return new ValidadorInforme();
        }

        @ParameterizedTest(name = "{0}: {1}")
        @MethodSource("casosTextosInvalidos")
        @DisplayName("CP-CU09-21..24: Validación de hallazgos y conclusión inválidos (aislados)")
        void cpCu0921A24TextosInvalidos(String idCaso, String descripcion, String hallazgos, String conclusion,
                CodigoError codigoEsperado, String campoEsperado) {
            esperar(validador.validarTextos(hallazgos, conclusion), codigoEsperado, campoEsperado);
        }

        static Stream<Arguments> casosImagenInvalidos() {
            return Stream.of(
                    Arguments.of("CP-CU09-25", "Nombre null (CEI-3)", null, FormatoImagen.PNG, 10,
                            CodigoError.CAMPO_OBLIGATORIO, ValidadorInforme.CAMPO_NOMBRE),
                    Arguments.of("CP-CU09-25", "Nombre vacío (CEI-3)", "", FormatoImagen.PNG, 10,
                            CodigoError.CAMPO_OBLIGATORIO, ValidadorInforme.CAMPO_NOMBRE),
                    Arguments.of("CP-CU09-26", "Nombre con barra '/' (CEI-4)", "../rx.png", FormatoImagen.PNG, 10,
                            CodigoError.CAMPO_NO_VALIDO, ValidadorInforme.CAMPO_NOMBRE),
                    Arguments.of("CP-CU09-26", "Nombre con barra invertida '\\' (CEI-4)", "dir\\rx.png",
                            FormatoImagen.PNG, 10, CodigoError.CAMPO_NO_VALIDO, ValidadorInforme.CAMPO_NOMBRE),
                    Arguments.of("CP-CU09-27", "Nombre de 101 caracteres (AVL-I3)",
                            texto(ValidadorInforme.MAX_NOMBRE + 1), FormatoImagen.PNG, 10,
                            CodigoError.CAMPO_NO_VALIDO, ValidadorInforme.CAMPO_NOMBRE),
                    Arguments.of("CP-CU09-28", "Formato nulo / no permitido (CEI-5)", "rx.gif", null, 10,
                            CodigoError.IMAGEN_FORMATO_NO_VALIDO, null),
                    Arguments.of("CP-CU09-30", "Tamaño 0 bytes (AVL-I4)", "rx.png", FormatoImagen.PNG, 0,
                            CodigoError.CAMPO_OBLIGATORIO, ValidadorInforme.CAMPO_CONTENIDO),
                    Arguments.of("CP-CU09-30", "Tamaño negativo -1 bytes (AVL-I4)", "rx.png", FormatoImagen.PNG, -1,
                            CodigoError.CAMPO_OBLIGATORIO, ValidadorInforme.CAMPO_CONTENIDO),
                    Arguments.of("CP-CU09-31", "Tamaño 5 MB + 1 byte (AVL-I5)", "rx.png", FormatoImagen.PNG,
                            ValidadorInforme.TAMANO_MAXIMO + 1, CodigoError.IMAGEN_DEMASIADO_GRANDE, null));
        }

        @ParameterizedTest(name = "{0}: {1}")
        @MethodSource("casosImagenInvalidos")
        @DisplayName("CP-CU09-25..31: Validación de imágenes inválidas (aisladas)")
        void cpCu0925A31ImagenInvalida(String idCaso, String descripcion, String nombre, FormatoImagen formato,
                int tamano, CodigoError codigoEsperado, String campoEsperado) {
            esperar(validador.validarImagen(nombre, formato, tamano), codigoEsperado, campoEsperado);
        }

        @Test
        @DisplayName("CP-CU09-28: Extensiones de fichero no permitidas devuelven Optional.empty (CEI-5)")
        void cpCu0928ExtensionesNoPermitidas() {
            assertEquals(Optional.empty(), FormatoImagen.desdeNombreFichero("rx.gif"));
            assertEquals(Optional.empty(), FormatoImagen.desdeNombreFichero("rx.dcm"));
            assertEquals(Optional.empty(), FormatoImagen.desdeNombreFichero("sinextension"));
        }
    }
}

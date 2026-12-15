package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas cruzadas de caja negra (CE + AVL + Each Use) para {@link ValidadorAcceso} y {@link DatosAcceso} (CU23).
 */
class ValidadorAccesoPruebasCU23Test {

    private final ValidadorAcceso validador = new ValidadorAcceso();

    @Test
    @DisplayName("CP-CU23-01: Credenciales nominales válidas y toString oculta la contraseña")
    void credencialesNominalesValidas() {
        DatosAcceso datos = new DatosAcceso("admin1", "Radio2026!");
        assertTrue(validador.validar(datos).isEmpty());
        assertFalse(datos.toString().contains("Radio2026!"));
        assertTrue(datos.toString().contains("admin1"));
    }

    @Test
    @DisplayName("CP-CU23-02: Límites mínimos válidos (identificador 1 carácter, contraseña espacio de 1 carácter)")
    void limitesMinimosValidos() {
        assertTrue(validador.validar(new DatosAcceso("a", " ")).isEmpty());
    }

    @Test
    @DisplayName("CP-CU23-03: Límites máximos válidos (identificador 20 caracteres, contraseña 128 caracteres)")
    void limitesMaximosValidos() {
        String idMax = "a".repeat(ValidadorAcceso.MAX_IDENTIFICADOR);
        String passMax = "x".repeat(ValidadorAcceso.MAX_CONTRASENA);
        assertTrue(validador.validar(new DatosAcceso(idMax, passMax)).isEmpty());
    }

    @Test
    @DisplayName("CP-CU23-17: DatosAcceso nulo devuelve ambos campos como obligatorios en orden")
    void datosNuloDevuelveDosErrores() {
        List<ErrorCampo> errores = validador.validar(null);
        assertEquals(2, errores.size());
        assertEquals(new ErrorCampo(ProtocoloAcceso.CAMPO_IDENTIFICADOR, CodigoError.CAMPO_OBLIGATORIO), errores.get(0));
        assertEquals(new ErrorCampo(ProtocoloAcceso.CAMPO_CONTRASENA, CodigoError.CAMPO_OBLIGATORIO), errores.get(1));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("casosIdentificadorObligatorio")
    @DisplayName("CP-CU23-18: Identificador nulo, vacío o solo espacios es obligatorio")
    void identificadorObligatorio(String idCaso, String descripcion, String identificador) {
        List<ErrorCampo> errores = validador.validar(new DatosAcceso(identificador, "Radio2026!"));
        assertEquals(List.of(new ErrorCampo(ProtocoloAcceso.CAMPO_IDENTIFICADOR, CodigoError.CAMPO_OBLIGATORIO)),
                errores);
    }

    private static Stream<Arguments> casosIdentificadorObligatorio() {
        return Stream.of(
                Arguments.of("CP-CU23-18a", "identificador nulo", null),
                Arguments.of("CP-CU23-18b", "identificador vacío", ""),
                Arguments.of("CP-CU23-18c", "identificador solo espacios", "   "));
    }

    @Test
    @DisplayName("CP-CU23-19: Identificador de 21 caracteres (máx+1) devuelve CAMPO_NO_VALIDO")
    void identificadorExcedeMaximo() {
        String idLargo = "a".repeat(ValidadorAcceso.MAX_IDENTIFICADOR + 1);
        List<ErrorCampo> errores = validador.validar(new DatosAcceso(idLargo, "Radio2026!"));
        assertEquals(List.of(new ErrorCampo(ProtocoloAcceso.CAMPO_IDENTIFICADOR, CodigoError.CAMPO_NO_VALIDO)),
                errores);
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("casosContrasenaObligatoria")
    @DisplayName("CP-CU23-20: Contraseña nula o vacía es obligatoria")
    void contrasenaObligatoria(String idCaso, String descripcion, String contrasena) {
        List<ErrorCampo> errores = validador.validar(new DatosAcceso("admin1", contrasena));
        assertEquals(List.of(new ErrorCampo(ProtocoloAcceso.CAMPO_CONTRASENA, CodigoError.CAMPO_OBLIGATORIO)),
                errores);
    }

    private static Stream<Arguments> casosContrasenaObligatoria() {
        return Stream.of(
                Arguments.of("CP-CU23-20a", "contraseña nula", null),
                Arguments.of("CP-CU23-20b", "contraseña vacía", ""));
    }

    @Test
    @DisplayName("CP-CU23-21: Contraseña de 129 caracteres (máx+1) devuelve CAMPO_NO_VALIDO")
    void contrasenaExcedeMaximo() {
        String passLarga = "x".repeat(ValidadorAcceso.MAX_CONTRASENA + 1);
        List<ErrorCampo> errores = validador.validar(new DatosAcceso("admin1", passLarga));
        assertEquals(List.of(new ErrorCampo(ProtocoloAcceso.CAMPO_CONTRASENA, CodigoError.CAMPO_NO_VALIDO)),
                errores);
    }
}

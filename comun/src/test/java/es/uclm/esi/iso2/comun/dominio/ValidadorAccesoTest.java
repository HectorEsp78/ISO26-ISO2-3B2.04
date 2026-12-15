package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Validación de los datos de acceso de CU23 (DEC-160). */
class ValidadorAccesoTest {

    private final ValidadorAcceso validador = new ValidadorAcceso();

    @Test
    @DisplayName("Datos válidos, también en los límites (20 y 128 caracteres): sin errores")
    void validos() {
        assertTrue(validador.validar(new DatosAcceso("a", "b")).isEmpty());
        assertTrue(validador.validar(new DatosAcceso("a".repeat(20), "b".repeat(128))).isEmpty());
    }

    @Test
    @DisplayName("Identificador nulo, vacío o solo espacios: CAMPO_OBLIGATORIO")
    void identificadorObligatorio() {
        for (String id : new String[] {null, "", "   "}) {
            List<ErrorCampo> errores = validador.validar(new DatosAcceso(id, "clave"));
            assertEquals(List.of(new ErrorCampo("identificador", CodigoError.CAMPO_OBLIGATORIO)), errores);
        }
    }

    @Test
    @DisplayName("Contraseña nula o vacía: CAMPO_OBLIGATORIO; solo espacios es una contraseña válida")
    void contrasenaObligatoria() {
        for (String c : new String[] {null, ""}) {
            assertEquals(List.of(new ErrorCampo("contrasena", CodigoError.CAMPO_OBLIGATORIO)),
                    validador.validar(new DatosAcceso("u", c)));
        }
        assertTrue(validador.validar(new DatosAcceso("u", "   ")).isEmpty());
    }

    @Test
    @DisplayName("Identificador de 21 y contraseña de 129 caracteres: CAMPO_NO_VALIDO en los dos, en ese orden")
    void demasiadoLargos() {
        assertEquals(List.of(new ErrorCampo("identificador", CodigoError.CAMPO_NO_VALIDO),
                new ErrorCampo("contrasena", CodigoError.CAMPO_NO_VALIDO)),
                validador.validar(new DatosAcceso("a".repeat(21), "b".repeat(129))));
    }

    @Test
    @DisplayName("Datos nulos: faltan los dos campos")
    void datosNulos() {
        assertEquals(2, validador.validar(null).size());
    }

    @Test
    @DisplayName("toString no muestra la contraseña")
    void toStringSinContrasena() {
        String texto = new DatosAcceso("u1", "secreto").toString();
        assertTrue(texto.contains("u1"));
        assertFalse(texto.contains("secreto"));
    }
}

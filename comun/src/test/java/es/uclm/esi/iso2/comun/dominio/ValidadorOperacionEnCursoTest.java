package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de las validaciones de forma de CU22 (DEC-110, DEC-111 y DEC-113). */
class ValidadorOperacionEnCursoTest {

    private static void espera(String campo, CodigoError codigo, Optional<ErrorCampo> resultado) {
        assertEquals(Optional.of(new ErrorCampo(campo, codigo)), resultado);
    }

    @Test
    @DisplayName("CP-CU22-51 El usuario es obligatorio y de hasta 20 caracteres")
    void usuario() {
        assertTrue(ValidadorOperacionEnCurso.validarUsuario("recepcion1").isEmpty());
        assertTrue(ValidadorOperacionEnCurso.validarUsuario("u".repeat(20)).isEmpty());
        assertTrue(ValidadorOperacionEnCurso.validarUsuario("  " + "u".repeat(20) + "  ").isEmpty());
        espera("idUsuario", CodigoError.CAMPO_OBLIGATORIO, ValidadorOperacionEnCurso.validarUsuario(null));
        espera("idUsuario", CodigoError.CAMPO_OBLIGATORIO, ValidadorOperacionEnCurso.validarUsuario("   "));
        espera("idUsuario", CodigoError.CAMPO_NO_VALIDO, ValidadorOperacionEnCurso.validarUsuario("u".repeat(21)));
    }

    @Test
    @DisplayName("CP-CU22-52 El tipo es obligatorio y uno de los definidos")
    void tipo() {
        assertTrue(ValidadorOperacionEnCurso.validarTipo("PROGRAMAR_CITA").isEmpty());
        assertTrue(ValidadorOperacionEnCurso.validarTipo(" ALTA_PACIENTE ").isEmpty());
        espera("tipo", CodigoError.CAMPO_OBLIGATORIO, ValidadorOperacionEnCurso.validarTipo(null));
        espera("tipo", CodigoError.CAMPO_OBLIGATORIO, ValidadorOperacionEnCurso.validarTipo(""));
        espera("tipo", CodigoError.CAMPO_NO_VALIDO, ValidadorOperacionEnCurso.validarTipo("alta_paciente"));
        espera("tipo", CodigoError.CAMPO_NO_VALIDO, ValidadorOperacionEnCurso.validarTipo("OTRA"));
        assertEquals(Optional.of(TipoOperacion.REPROGRAMAR_CITAS),
                ValidadorOperacionEnCurso.tipoDesde("REPROGRAMAR_CITAS"));
        assertTrue(ValidadorOperacionEnCurso.tipoDesde(null).isEmpty());
    }

    @Test
    @DisplayName("CP-CU22-53 Los datos válidos, aunque estén incompletos, se aceptan")
    void datosValidos() {
        assertTrue(ValidadorOperacionEnCurso.validarDatos(TipoOperacion.ALTA_PACIENTE, Map.of("dni", "1")).isEmpty());
        assertTrue(ValidadorOperacionEnCurso.validarDatos(TipoOperacion.ALTA_PACIENTE,
                Map.of("dni", "esto no es un DNI", "telefono", "abc")).isEmpty());
        assertTrue(ValidadorOperacionEnCurso.validarDatos(TipoOperacion.ALTA_PACIENTE,
                Map.of("dni", "1", "nombre", "")).isEmpty());
    }

    @Test
    @DisplayName("CP-CU22-54 Sin datos, o todos vacíos, no hay nada que guardar")
    void sinDatos() {
        espera("datos", CodigoError.CAMPO_OBLIGATORIO,
                ValidadorOperacionEnCurso.validarDatos(TipoOperacion.ALTA_PACIENTE, null));
        espera("datos", CodigoError.CAMPO_OBLIGATORIO,
                ValidadorOperacionEnCurso.validarDatos(TipoOperacion.ALTA_PACIENTE, Map.of()));
        espera("datos", CodigoError.CAMPO_OBLIGATORIO, ValidadorOperacionEnCurso.validarDatos(
                TipoOperacion.ALTA_PACIENTE, Map.of("dni", "  ", "nombre", "")));
    }

    @Test
    @DisplayName("CP-CU22-55 Un dato que no es del tipo se rechaza con su nombre")
    void datoAjeno() {
        espera("inicio", CodigoError.CAMPO_NO_VALIDO, ValidadorOperacionEnCurso.validarDatos(
                TipoOperacion.ALTA_PACIENTE, Map.of("dni", "1", "inicio", "x")));
        Map<String, String> conNulo = new LinkedHashMap<>();
        conNulo.put(null, "x");
        espera("datos", CodigoError.CAMPO_NO_VALIDO,
                ValidadorOperacionEnCurso.validarDatos(TipoOperacion.ALTA_PACIENTE, conNulo));
    }

    @Test
    @DisplayName("CP-CU22-56 Valores límite: 2000 caracteres por dato, 4000 en total y 20 datos")
    void limites() {
        assertTrue(ValidadorOperacionEnCurso.validarDatos(TipoOperacion.ALTA_PACIENTE,
                Map.of("direccion", "x".repeat(2000))).isEmpty());
        espera("direccion", CodigoError.CAMPO_NO_VALIDO, ValidadorOperacionEnCurso.validarDatos(
                TipoOperacion.ALTA_PACIENTE, Map.of("direccion", "x".repeat(2001))));
        // 3 datos de 1500 = 4500 > 4000
        espera("datos", CodigoError.CAMPO_NO_VALIDO, ValidadorOperacionEnCurso.validarDatos(
                TipoOperacion.ALTA_PACIENTE,
                Map.of("direccion", "x".repeat(1500), "nombre", "y".repeat(1500), "apellidos", "z".repeat(1500))));
        // 2 datos de 2000 = 4000 justo
        assertTrue(ValidadorOperacionEnCurso.validarDatos(TipoOperacion.ALTA_PACIENTE,
                Map.of("direccion", "x".repeat(2000), "nombre", "y".repeat(2000))).isEmpty());
    }

    @Test
    @DisplayName("CP-CU22-57 Más de 20 datos distintos se rechazan")
    void demasiadosDatos() {
        Map<String, String> muchos = new LinkedHashMap<>();
        for (int i = 0; i <= ValidadorOperacionEnCurso.MAX_CAMPOS; i++) {
            muchos.put("c" + i, "x");
        }

        espera("datos", CodigoError.CAMPO_NO_VALIDO,
                ValidadorOperacionEnCurso.validarDatos(TipoOperacion.ALTA_PACIENTE, muchos));
    }

    @Test
    @DisplayName("CP-CU22-58 Normalizar quita espacios y datos vacíos y conserva el orden")
    void normalizar() {
        Map<String, String> sucios = new LinkedHashMap<>();
        sucios.put("nombre", "  Ana ");
        sucios.put("dni", " ");
        sucios.put("apellidos", null);
        sucios.put("telefono", "600123456");

        Map<String, String> limpios = ValidadorOperacionEnCurso.normalizar(sucios);

        assertEquals("[nombre, telefono]", limpios.keySet().toString());
        assertEquals("Ana", limpios.get("nombre"));
        assertFalse(limpios.containsKey("dni"));
        assertTrue(ValidadorOperacionEnCurso.normalizar(null).isEmpty());
    }
}

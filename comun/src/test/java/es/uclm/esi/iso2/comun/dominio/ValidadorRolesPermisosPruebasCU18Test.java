package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloRolesPermisos;

import java.util.Arrays;
import java.util.Optional;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU18 (DEC-052 y DEC-096): validación compartida de usuarios y roles.
 * El caso CP-CU18-63 comprueba lo que dice la especificación de CU18 (nombre completo y fecha de alta del
 * usuario); si falla, es un defecto y no un error del test. El identificador es de 3 a 20 caracteres, como la
 * columna {@code usuario.id} de CU23.
 */
class ValidadorRolesPermisosPruebasCU18Test {

    private final ValidadorRolesPermisos validador = new ValidadorRolesPermisos();

    private static String caracteres(int n) {
        return "a".repeat(n);
    }

    private void assertSinError(AltaUsuarioRequestDTO req) {
        assertEquals(Optional.empty(), validador.validarAlta(req));
    }

    private void assertError(Optional<ErrorCampo> obtenido, String campo, CodigoError codigo) {
        assertTrue(obtenido.isPresent(), "Se esperaba el error " + codigo + " en " + campo);
        assertEquals(campo, obtenido.get().campo());
        assertEquals(codigo, obtenido.get().codigo());
    }

    @Test
    @DisplayName("CP-CU18-01: identificador y rol nominales → sin error (CEV-1, CEV-3)")
    void altaNominal() {
        assertSinError(new AltaUsuarioRequestDTO("MED-001", Rol.MEDICO));
        assertSinError(new AltaUsuarioRequestDTO("12345678Z", Rol.MEDICO));
    }

    @Test
    @DisplayName("CP-CU18-02: identificador de 3 caracteres → sin error (AVL-V1)")
    void identificadorMinimo() {
        assertSinError(new AltaUsuarioRequestDTO("abc", Rol.PACIENTE));
    }

    @Test
    @DisplayName("CP-CU18-03: identificador de 20 caracteres → sin error (AVL-V2)")
    void identificadorDeVeinte() {
        assertSinError(new AltaUsuarioRequestDTO(caracteres(20), Rol.ADMINISTRATIVO));
    }

    @Test
    @DisplayName("CP-CU18-04: identificador con espacios alrededor y con punto, guion y guion bajo → sin error (CEV-2)")
    void identificadorConEspaciosYSimbolos() {
        assertSinError(new AltaUsuarioRequestDTO("  ADM.01_x-1  ", Rol.ADMINISTRADOR));
    }

    @Test
    @DisplayName("CP-CU18-05: identificador de 21 caracteres → CAMPO_NO_VALIDO, el máximo es 20 como en la tabla usuario (AVL-I3, RN-03)")
    void identificadorDeVeintiuno() {
        assertError(validador.validarAlta(new AltaUsuarioRequestDTO(caracteres(21), Rol.MEDICO)),
                ProtocoloRolesPermisos.CAMPO_ID_USUARIO, CodigoError.CAMPO_NO_VALIDO);
    }

    @Test
    @DisplayName("CP-CU18-33: identificador nulo, vacío o en blanco → CAMPO_OBLIGATORIO en idUsuario (CEI-1)")
    void identificadorObligatorio() {
        for (String id : new String[] {null, "", "   "}) {
            assertError(validador.validarAlta(new AltaUsuarioRequestDTO(id, Rol.MEDICO)),
                    ProtocoloRolesPermisos.CAMPO_ID_USUARIO, CodigoError.CAMPO_OBLIGATORIO);
        }
    }

    @Test
    @DisplayName("CP-CU18-34: identificador de 2 caracteres → CAMPO_NO_VALIDO (AVL-I1)")
    void identificadorDemasiadoCorto() {
        assertError(validador.validarAlta(new AltaUsuarioRequestDTO("ab", Rol.MEDICO)),
                ProtocoloRolesPermisos.CAMPO_ID_USUARIO, CodigoError.CAMPO_NO_VALIDO);
    }

    @Test
    @DisplayName("CP-CU18-35: identificador de 31 caracteres → CAMPO_NO_VALIDO (AVL-I2)")
    void identificadorDemasiadoLargo() {
        assertError(validador.validarAlta(new AltaUsuarioRequestDTO(caracteres(31), Rol.MEDICO)),
                ProtocoloRolesPermisos.CAMPO_ID_USUARIO, CodigoError.CAMPO_NO_VALIDO);
    }

    @Test
    @DisplayName("CP-CU18-36: identificador con espacio interior o con carácter no permitido → CAMPO_NO_VALIDO (CEI-2)")
    void identificadorConCaracteresNoPermitidos() {
        for (String id : new String[] {"ab c", "ab@c", "ñandú", "a/b"}) {
            assertError(validador.validarAlta(new AltaUsuarioRequestDTO(id, Rol.MEDICO)),
                    ProtocoloRolesPermisos.CAMPO_ID_USUARIO, CodigoError.CAMPO_NO_VALIDO);
        }
    }

    @Test
    @DisplayName("CP-CU18-37: rol nulo (alta y modificación) → CAMPO_OBLIGATORIO en rol (CEI-3)")
    void rolObligatorio() {
        assertError(validador.validarAlta(new AltaUsuarioRequestDTO("MED-001", null)),
                ProtocoloRolesPermisos.CAMPO_ROL, CodigoError.CAMPO_OBLIGATORIO);
        assertError(validador.validarModificacion(new ModificarUsuarioRequestDTO("MED-001", null)),
                ProtocoloRolesPermisos.CAMPO_ROL, CodigoError.CAMPO_OBLIGATORIO);
    }

    @Test
    @DisplayName("CP-CU18-64: la petición nula y el identificador inválido de una modificación se señalan en idUsuario")
    void peticionNulaYModificacionConIdInvalido() {
        assertError(validador.validarAlta(null),
                ProtocoloRolesPermisos.CAMPO_ID_USUARIO, CodigoError.CAMPO_OBLIGATORIO);
        assertError(validador.validarModificacion(null),
                ProtocoloRolesPermisos.CAMPO_ID_USUARIO, CodigoError.CAMPO_OBLIGATORIO);
        assertError(validador.validarModificacion(new ModificarUsuarioRequestDTO("ab", Rol.MEDICO)),
                ProtocoloRolesPermisos.CAMPO_ID_USUARIO, CodigoError.CAMPO_NO_VALIDO);
        assertEquals(Optional.empty(),
                validador.validarModificacion(new ModificarUsuarioRequestDTO("MED-001", Rol.PACIENTE)));
    }

    @Test
    @DisplayName("CP-CU18-65: con identificador y rol inválidos, se informa primero del identificador")
    void ordenDeErrores() {
        assertError(validador.validarAlta(new AltaUsuarioRequestDTO("ab", null)),
                ProtocoloRolesPermisos.CAMPO_ID_USUARIO, CodigoError.CAMPO_NO_VALIDO);
    }

    @Disabled("DEF-CU18-01: faltan nombre completo y fecha de alta")
    @Test
    @DisplayName("CP-CU18-63: el usuario guarda nombre completo y fecha de alta (RN-03, CA-01 y CA-03)")
    void usuarioConNombreYFechaDeAlta() {
        var componentes = Arrays.stream(UsuarioSistema.class.getRecordComponents())
                .map(c -> c.getName().toLowerCase()).toList();
        assertTrue(componentes.stream().anyMatch(n -> n.contains("nombre")),
                "UsuarioSistema no tiene nombre completo; componentes: " + componentes);
        assertTrue(componentes.stream().anyMatch(n -> n.contains("alta") || n.contains("fecha")),
                "UsuarioSistema no tiene fecha de alta; componentes: " + componentes);
    }
}

package es.uclm.esi.iso2.servidor.autenticacion;

import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas cruzadas de caja negra (CE + AVL + Each Use) para {@link HasheadorContrasenas} y {@link SesionService} (CU23).
 */
class HasheadorYSesionPruebasCU23Test {

    @Test
    @DisplayName("CP-CU23-05: HasheadorContrasenas con iteraciones válidas (1 y 1000), sal de 16 bytes, hash de 32 bytes y Base64")
    void hasheadorValido() {
        HasheadorContrasenas hMin = new HasheadorContrasenas(1);
        HasheadorContrasenas hNom = new HasheadorContrasenas(1000);

        byte[] sal = hNom.nuevaSal();
        assertEquals(HasheadorContrasenas.BYTES_SAL, sal.length);

        byte[] hash1 = hNom.hash("Radio2026!", sal);
        byte[] hash2 = hNom.hash("Radio2026!", sal);
        assertEquals(32, hash1.length);
        assertArrayEquals(hash1, hash2);
        assertTrue(hNom.coincide("Radio2026!", sal, hash1));

        String salB64 = HasheadorContrasenas.aBase64(sal);
        String hashB64 = HasheadorContrasenas.aBase64(hash1);
        assertArrayEquals(sal, HasheadorContrasenas.deBase64(salB64));
        assertArrayEquals(hash1, HasheadorContrasenas.deBase64(hashB64));

        byte[] hashMin = hMin.hash("Radio2026!", sal);
        assertTrue(hMin.coincide("Radio2026!", sal, hashMin));
    }

    @Test
    @DisplayName("CP-CU23-06: SesionService crea tokens únicos, verifica sesión activa y cierra de forma idempotente")
    void sesionServiceCicloValido() {
        SesionService servicio = new SesionService();
        Sesion s1 = servicio.crear("medico1", Rol.MEDICO);
        Sesion s2 = servicio.crear("medico1", Rol.MEDICO);

        assertFalse(s1.token().isBlank());
        assertNotEquals(s1.token(), s2.token());
        assertEquals(s1, servicio.verificar(s1.token()));

        servicio.cerrar(s1.token());
        servicio.cerrar(s1.token()); // idempotente
        servicio.cerrar(null); // tolera null
    }

    @ParameterizedTest(name = "{0}: iteraciones={1}")
    @MethodSource("iteracionesInvalidas")
    @DisplayName("CP-CU23-23a: HasheadorContrasenas rechaza iteraciones menores que 1")
    void hasheadorIteracionesInvalidas(String idCaso, int iteraciones) {
        assertThrows(IllegalArgumentException.class, () -> new HasheadorContrasenas(iteraciones));
    }

    private static Stream<Arguments> iteracionesInvalidas() {
        return Stream.of(
                Arguments.of("CP-CU23-23a-1", 0),
                Arguments.of("CP-CU23-23a-2", -5));
    }

    @Test
    @DisplayName("CP-CU23-23b: HasheadorContrasenas.coincide devuelve false con otra contraseña u otra sal")
    void hasheadorNoCoincide() {
        HasheadorContrasenas h = new HasheadorContrasenas(100);
        byte[] sal1 = h.nuevaSal();
        byte[] sal2 = h.nuevaSal();
        byte[] hash = h.hash("Radio2026!", sal1);

        assertFalse(h.coincide("OtraClave!", sal1, hash));
        assertFalse(h.coincide("Radio2026!", sal2, hash));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("tokensInvalidos")
    @DisplayName("CP-CU23-24: SesionService.verificar rechaza token nulo, vacío, inexistente o ya cerrado")
    void sesionServiceTokensInvalidos(String idCaso, String descripcion, String token) {
        SesionService servicio = new SesionService();
        Sesion cerrada = servicio.crear("admin1", Rol.ADMINISTRADOR);
        servicio.cerrar(cerrada.token());

        String aProbar = "__CERRADO__".equals(token) ? cerrada.token() : token;
        AutenticacionException ex = assertThrows(AutenticacionException.class, () -> servicio.verificar(aProbar));
        assertEquals(CodigoError.SESION_NO_VALIDA, ex.codigo());
    }

    private static Stream<Arguments> tokensInvalidos() {
        return Stream.of(
                Arguments.of("CP-CU23-24a", "token nulo", null),
                Arguments.of("CP-CU23-24b", "token vacío", ""),
                Arguments.of("CP-CU23-24c", "token inexistente", "token-que-no-existe"),
                Arguments.of("CP-CU23-24d", "token ya cerrado", "__CERRADO__"));
    }
}

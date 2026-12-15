package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas cruzadas de caja negra (CE + AVL + Each Use) para {@link ProtocoloAcceso} (CU23).
 */
class ProtocoloAccesoPruebasCU23Test {

    @Test
    @DisplayName("CP-CU23-04: Ida y vuelta de peticiones, sobre SESION y respuestaSesion para los 4 roles")
    void idaYVueltaProtocoloAcceso() {
        String petIniciar = ProtocoloAcceso.peticionIniciar(new DatosAcceso("u;1", "p\\;1"));
        List<String> camposIniciar = Protocolo.descomponer(petIniciar);
        assertEquals(List.of(ProtocoloAcceso.INICIAR_SESION, "u;1", "p\\;1"), camposIniciar);

        String petCerrar = ProtocoloAcceso.peticionCerrar("tok;1");
        assertEquals(List.of(ProtocoloAcceso.CERRAR_SESION, "tok;1"), Protocolo.descomponer(petCerrar));

        String envuelta = ProtocoloAcceso.envolver("tok1", Protocolo.componer("OP_DEMO", "a;b"));
        assertEquals(List.of(ProtocoloAcceso.SESION, "tok1", "OP_DEMO", "a;b"), Protocolo.descomponer(envuelta));

        for (Rol rol : Rol.values()) {
            Sesion original = new Sesion("tok-" + rol.name(), "user1", rol);
            Respuesta resp = Respuesta.leer(ProtocoloAcceso.respuestaSesion(original));
            assertTrue(resp.correcta());
            assertEquals(original, ProtocoloAcceso.sesionDesdeCampos(resp.datos()));
        }
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("casosSesionCamposInvalidos")
    @DisplayName("CP-CU23-22: sesionDesdeCampos rechaza cardinalidad inválida o rol desconocido")
    void sesionDesdeCamposInvalido(String idCaso, String descripcion, List<String> campos) {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloAcceso.sesionDesdeCampos(campos));
    }

    private static Stream<Arguments> casosSesionCamposInvalidos() {
        return Stream.of(
                Arguments.of("CP-CU23-22a", "2 campos (límite 3-1)", List.of("tok", "admin1")),
                Arguments.of("CP-CU23-22b", "4 campos (límite 3+1)", List.of("tok", "admin1", "MEDICO", "extra")),
                Arguments.of("CP-CU23-22c", "rol desconocido", List.of("tok", "admin1", "SUPERADMIN")));
    }
}

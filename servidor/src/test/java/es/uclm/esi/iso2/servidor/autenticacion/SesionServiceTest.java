package es.uclm.esi.iso2.servidor.autenticacion;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Sesiones en memoria de CU23 (DEC-162). */
class SesionServiceTest {

    private final SesionService sesiones = new SesionService();

    @Test
    @DisplayName("Crear: token de 22 caracteres Base64URL (128 bits) y se puede verificar")
    void crearYVerificar() {
        Sesion sesion = sesiones.crear("medico1", Rol.MEDICO);
        assertEquals(22, sesion.token().length());
        assertEquals("medico1", sesion.idUsuario());
        assertEquals(Rol.MEDICO, sesion.rol());
        assertEquals(sesion, sesiones.verificar(sesion.token()));
    }

    @Test
    @DisplayName("Dos sesiones del mismo usuario tienen tokens distintos y las dos valen")
    void variasSesiones() {
        Sesion a = sesiones.crear("u", Rol.MEDICO);
        Sesion b = sesiones.crear("u", Rol.MEDICO);
        assertNotEquals(a.token(), b.token());
        sesiones.cerrar(a.token());
        assertEquals(b, sesiones.verificar(b.token()));
    }

    @Test
    @DisplayName("Cerrar invalida el token; cerrar otra vez o con null no falla")
    void cerrar() {
        Sesion sesion = sesiones.crear("u", Rol.PACIENTE);
        sesiones.cerrar(sesion.token());
        assertEquals(CodigoError.SESION_NO_VALIDA,
                assertThrows(AutenticacionException.class, () -> sesiones.verificar(sesion.token())).codigo());
        assertDoesNotThrow(() -> sesiones.cerrar(sesion.token()));
        assertDoesNotThrow(() -> sesiones.cerrar(null));
    }

    @Test
    @DisplayName("Un token nulo, vacío o inventado es SESION_NO_VALIDA")
    void tokenNoValido() {
        for (String token : new String[] {null, "", "inventado"}) {
            assertEquals(CodigoError.SESION_NO_VALIDA,
                    assertThrows(AutenticacionException.class, () -> sesiones.verificar(token)).codigo());
        }
    }
}

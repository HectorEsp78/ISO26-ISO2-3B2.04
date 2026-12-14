package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import org.junit.jupiter.api.*;

/** Pruebas de los mensajes de CU23 para el usuario. */
class MensajesAccesoTest {

    @Test
    @DisplayName("CP-CU23-C36: etiquetas y formato esperado de cada campo")
    void camposConocidos() {
        assertEquals("Identificador", MensajesAcceso.etiqueta("identificador"));
        assertEquals("Contraseña", MensajesAcceso.etiqueta("contrasena"));
        assertEquals("", MensajesAcceso.etiqueta("otro"));
        assertEquals("", MensajesAcceso.etiqueta(null));
        assertTrue(MensajesAcceso.formatoEsperado("identificador").contains("1 a 20"));
        assertTrue(MensajesAcceso.formatoEsperado("contrasena").contains("1 a 128"));
        assertEquals("un valor válido", MensajesAcceso.formatoEsperado(null));
    }

    @Test
    @DisplayName("CP-CU23-C37: errores de campo, con y sin campo conocido")
    void erroresDeCampo() {
        assertEquals("Falta el campo obligatorio «Contraseña».",
                MensajesAcceso.mensaje(CodigoError.CAMPO_OBLIGATORIO, "contrasena"));
        assertEquals("Falta un campo obligatorio.", MensajesAcceso.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertTrue(MensajesAcceso.mensaje(CodigoError.CAMPO_NO_VALIDO, "identificador")
                .startsWith("El campo «Identificador» no es válido"));
        assertEquals("Hay un campo con un formato no válido.",
                MensajesAcceso.mensaje(CodigoError.CAMPO_NO_VALIDO, null));
    }

    @Test
    @DisplayName("CP-CU23-C38: el bloqueo habla de 1 minuto, de varios o de «más tarde» si no hay dato")
    void bloqueo() {
        assertTrue(MensajesAcceso.mensaje(CodigoError.CUENTA_BLOQUEADA, "1").endsWith("en 1 minuto."));
        assertTrue(MensajesAcceso.mensaje(CodigoError.CUENTA_BLOQUEADA, "15").endsWith("en 15 minutos."));
        assertTrue(MensajesAcceso.mensaje(CodigoError.CUENTA_BLOQUEADA, null).endsWith("más tarde."));
        assertTrue(MensajesAcceso.mensaje(CodigoError.CUENTA_BLOQUEADA, " ").endsWith("más tarde."));
    }

    @Test
    @DisplayName("CP-CU23-C39: sesión no válida y los demás códigos usan su mensaje")
    void otrosCodigos() {
        assertTrue(MensajesAcceso.mensaje(CodigoError.SESION_NO_VALIDA, null).contains("Vuelve a iniciar sesión"));
        assertFalse(MensajesAcceso.mensaje(CodigoError.SIN_CONEXION, null).isBlank());
    }

    @Test
    @DisplayName("CP-CU23-C40: nombre de cada rol para la barra de la ventana")
    void roles() {
        assertEquals("Paciente", MensajesAcceso.rol(Rol.PACIENTE));
        assertEquals("Médico", MensajesAcceso.rol(Rol.MEDICO));
        assertEquals("Personal administrativo", MensajesAcceso.rol(Rol.ADMINISTRATIVO));
        assertEquals("Administrador del sistema", MensajesAcceso.rol(Rol.ADMINISTRADOR));
    }
}

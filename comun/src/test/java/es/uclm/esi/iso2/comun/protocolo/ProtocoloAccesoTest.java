package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Mensajes de CU23 (DEC-162). */
class ProtocoloAccesoTest {

    @Test
    @DisplayName("Las peticiones llevan los campos en orden y escapan el «;» de la contraseña")
    void peticiones() {
        assertEquals("INICIAR_SESION;u1;clave", ProtocoloAcceso.peticionIniciar(new DatosAcceso("u1", "clave")));
        List<String> campos = Protocolo.descomponer(ProtocoloAcceso.peticionIniciar(new DatosAcceso("u1", "a;b")));
        assertEquals(List.of("INICIAR_SESION", "u1", "a;b"), campos);
        assertEquals("CERRAR_SESION;t", ProtocoloAcceso.peticionCerrar("t"));
    }

    @Test
    @DisplayName("El sobre añade SESION;token delante y el servidor lo puede descomponer")
    void sobre() {
        String envuelta = ProtocoloAcceso.envolver("tok", ProtocoloAcceso.peticionCerrar("x"));
        assertEquals("SESION;tok;CERRAR_SESION;x", envuelta);
        assertEquals(List.of("SESION", "tok", "CERRAR_SESION", "x"), Protocolo.descomponer(envuelta));
    }

    @Test
    @DisplayName("La respuesta de sesión se escribe y se lee sin perder datos")
    void respuestaSesion() {
        Sesion sesion = new Sesion("tok", "medico1", Rol.MEDICO);
        String linea = ProtocoloAcceso.respuestaSesion(sesion);
        assertEquals("OK;tok;medico1;MEDICO", linea);
        assertEquals(sesion, ProtocoloAcceso.sesionDesdeCampos(Protocolo.descomponer(linea).subList(1, 4)));
    }

    @Test
    @DisplayName("Una respuesta con campos de más o de menos, o con un rol desconocido, no es válida")
    void respuestaNoValida() {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloAcceso.sesionDesdeCampos(List.of("t", "u")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloAcceso.sesionDesdeCampos(List.of("t", "u", "INVENTADO")));
    }
}

package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import es.uclm.esi.iso2.comun.protocolo.Respuesta;
import es.uclm.esi.iso2.servidor.autenticacion.AutenticacionException;
import es.uclm.esi.iso2.servidor.autenticacion.IAutenticacionService;
import es.uclm.esi.iso2.servidor.autenticacion.SesionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas cruzadas de caja negra para {@link OperacionesAcceso} y {@link ManejadorPeticiones#exigirSesion} (CU23).
 */
class OperacionesAccesoPruebasCU23Test {

    private static ManejadorPeticiones crearManejador(SesionService sesiones) {
        ManejadorPeticiones manejador = new ManejadorPeticiones();
        IAutenticacionService authStub = datos -> {
            if ("admin1".equals(datos.identificador()) && "Radio2026!".equals(datos.contrasena())) {
                return sesiones.crear("admin1", Rol.ADMINISTRADOR);
            }
            throw new AutenticacionException(CodigoError.CREDENCIALES_INCORRECTAS);
        };
        OperacionesAcceso.registrar(manejador, authStub, sesiones);
        manejador.registrar("OP_DEMO", args -> Protocolo.componer(Protocolo.OK, "ECO:" + args.get(0)));
        manejador.exigirSesion(sesiones, Set.of(
                Protocolo.PING, ProtocoloAcceso.INICIAR_SESION, ProtocoloAcceso.CERRAR_SESION));
        return manejador;
    }

    @Test
    @DisplayName("CP-CU23-11: Operaciones públicas sin sobre, protegida con sobre válido y cierre de sesión")
    void flujoValidoOperacionesAccesoYManejador() {
        SesionService sesiones = new SesionService();
        ManejadorPeticiones manejador = crearManejador(sesiones);

        // PING pública sin sesión
        assertTrue(Respuesta.leer(manejador.atender(Protocolo.PING)).correcta());

        // INICIAR_SESION pública sin sesión
        Respuesta login = Respuesta.leer(manejador.atender(
                ProtocoloAcceso.peticionIniciar(new DatosAcceso("admin1", "Radio2026!"))));
        assertTrue(login.correcta());
        Sesion sesion = ProtocoloAcceso.sesionDesdeCampos(login.datos());
        assertEquals("admin1", sesion.idUsuario());

        // OP_DEMO protegida dentro del sobre SESION
        Respuesta protegida = Respuesta.leer(manejador.atender(
                ProtocoloAcceso.envolver(sesion.token(), Protocolo.componer("OP_DEMO", "hola"))));
        assertTrue(protegida.correcta());
        assertEquals("ECO:hola", protegida.datos().get(0));

        // CERRAR_SESION invalida el token
        Respuesta cierre = Respuesta.leer(manejador.atender(ProtocoloAcceso.peticionCerrar(sesion.token())));
        assertTrue(cierre.correcta());

        Respuesta trasCierre = Respuesta.leer(manejador.atender(
                ProtocoloAcceso.envolver(sesion.token(), Protocolo.componer("OP_DEMO", "hola"))));
        assertFalse(trasCierre.correcta());
        assertEquals(CodigoError.SESION_NO_VALIDA, trasCierre.codigo());
    }

    @Test
    @DisplayName("CP-CU23-31: Protegida sin sobre, token inválido, sobre truncado y argumentos incorrectos")
    void casosInvalidosOperacionesAccesoYManejador() {
        SesionService sesiones = new SesionService();
        ManejadorPeticiones manejador = crearManejador(sesiones);

        // Operación protegida sin sobre SESION
        Respuesta sinSobre = Respuesta.leer(manejador.atender(Protocolo.componer("OP_DEMO", "x")));
        assertFalse(sinSobre.correcta());
        assertEquals(CodigoError.SESION_NO_VALIDA, sinSobre.codigo());

        // Sobre con token inexistente
        Respuesta tokenMalo = Respuesta.leer(manejador.atender(
                ProtocoloAcceso.envolver("tok-invalido", Protocolo.componer("OP_DEMO", "x"))));
        assertFalse(tokenMalo.correcta());
        assertEquals(CodigoError.SESION_NO_VALIDA, tokenMalo.codigo());

        // Sobre truncado sin operación
        Respuesta truncado = Respuesta.leer(manejador.atender(Protocolo.componer(ProtocoloAcceso.SESION, "tok")));
        assertFalse(truncado.correcta());
        assertEquals(CodigoError.PETICION_NO_VALIDA, truncado.codigo());

        // INICIAR_SESION con 1 argumento en vez de 2
        Respuesta argsMalos = Respuesta.leer(manejador.atender(
                Protocolo.componer(ProtocoloAcceso.INICIAR_SESION, "solo1")));
        assertFalse(argsMalos.correcta());
        assertEquals(CodigoError.PETICION_NO_VALIDA, argsMalos.codigo());
    }
}

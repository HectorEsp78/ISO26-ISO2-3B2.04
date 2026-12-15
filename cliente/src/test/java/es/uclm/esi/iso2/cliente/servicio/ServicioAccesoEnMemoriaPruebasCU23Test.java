package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Pruebas cruzadas de caja negra para {@link ServicioAccesoEnMemoria} (CU23).
 */
class ServicioAccesoEnMemoriaPruebasCU23Test {

    @Test
    @DisplayName("CP-CU23-16: ServicioAccesoEnMemoria autentica las 3 cuentas activas de ejemplo con su rol")
    void autenticaCuentasDeEjemplo() {
        ServicioAccesoEnMemoria servicio = ServicioAccesoEnMemoria.conDatosDeEjemplo();

        Sesion admin = servicio.iniciarSesion(new DatosAcceso("admin1", ServicioAccesoEnMemoria.CONTRASENA_DE_EJEMPLO));
        Sesion recep = servicio.iniciarSesion(new DatosAcceso("recepcion1", ServicioAccesoEnMemoria.CONTRASENA_DE_EJEMPLO));
        Sesion med = servicio.iniciarSesion(new DatosAcceso("medico1", ServicioAccesoEnMemoria.CONTRASENA_DE_EJEMPLO));

        assertEquals(Rol.ADMINISTRADOR, admin.rol());
        assertEquals(Rol.ADMINISTRATIVO, recep.rol());
        assertEquals(Rol.MEDICO, med.rol());
        servicio.cerrarSesion(admin.token());
    }

    @Test
    @DisplayName("CP-CU23-36: ServicioAccesoEnMemoria bloquea 15 min al 5.º fallo y rechaza cuenta desactivada")
    void bloqueoTrasCincoFallosYCuentaDesactivada() {
        Instant t0 = Instant.parse("2026-12-15T10:00:00Z");
        ServicioAccesoEnMemoria servicio = new ServicioAccesoEnMemoria(Clock.fixed(t0, ZoneOffset.UTC));
        servicio.anadir("medico1", "Radio2026!", Rol.MEDICO, true);
        servicio.anadir("baja1", "Radio2026!", Rol.ADMINISTRATIVO, false);

        for (int i = 0; i < 5; i++) {
            ExcepcionServicioAcceso ex = assertThrows(ExcepcionServicioAcceso.class,
                    () -> servicio.iniciarSesion(new DatosAcceso("medico1", "Incorrecta!")));
            assertEquals(CodigoError.CREDENCIALES_INCORRECTAS, ex.codigo());
        }

        ExcepcionServicioAcceso bloqueado = assertThrows(ExcepcionServicioAcceso.class,
                () -> servicio.iniciarSesion(new DatosAcceso("medico1", "Radio2026!")));
        assertEquals(CodigoError.CUENTA_BLOQUEADA, bloqueado.codigo());
        assertEquals("15", bloqueado.detalle());

        ExcepcionServicioAcceso baja = assertThrows(ExcepcionServicioAcceso.class,
                () -> servicio.iniciarSesion(new DatosAcceso("baja1", "Radio2026!")));
        assertEquals(CodigoError.CUENTA_DESACTIVADA, baja.codigo());
    }
}

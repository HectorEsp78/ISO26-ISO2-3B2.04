package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU18 (DEC-052 y DEC-096) de los mensajes para el usuario. */
class MensajesRolesPermisosPruebasCU18Test {

    @Test
    @DisplayName("CP-CU18-103: la fecha de alta se muestra como dd/MM/yyyy HH:mm y vacía si no se conoce")
    void formatoFechaDeAlta() {
        assertEquals("01/12/2026 09:05", MensajesRolesPermisos.fechaAlta(LocalDateTime.of(2026, 12, 1, 9, 5)));
        assertEquals("", MensajesRolesPermisos.fechaAlta(null));
    }

    @Test
    @DisplayName("CP-CU18-60: cada código de error de CU18 tiene un mensaje propio y no vacío")
    void cadaCodigoTieneMensaje() {
        for (CodigoError codigo : new CodigoError[] {CodigoError.CAMPO_OBLIGATORIO, CodigoError.CAMPO_NO_VALIDO,
                CodigoError.USUARIO_DUPLICADO, CodigoError.USUARIO_NO_ENCONTRADO, CodigoError.ROL_NO_ENCONTRADO,
                CodigoError.PERMISO_NO_ENCONTRADO, CodigoError.ULTIMO_ADMINISTRADOR, CodigoError.PERMISO_PROTEGIDO,
                CodigoError.ACCESO_DENEGADO}) {
            assertFalse(MensajesRolesPermisos.mensaje(codigo, "x").isBlank(), codigo.name());
        }
    }

    @Test
    @DisplayName("CP-CU18-89: errores de campo con y sin campo conocido")
    void erroresDeCampo() {
        assertEquals("El identificador de usuario es obligatorio.",
                MensajesRolesPermisos.mensaje(CodigoError.CAMPO_OBLIGATORIO, "idUsuario"));
        assertEquals("Debe seleccionar un rol.", MensajesRolesPermisos.mensaje(CodigoError.CAMPO_OBLIGATORIO, "rol"));
        assertEquals("Complete todos los campos obligatorios.",
                MensajesRolesPermisos.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("Alguno de los datos introducidos no es válido.",
                MensajesRolesPermisos.mensaje(CodigoError.CAMPO_NO_VALIDO, "rol"));
    }

    @Test
    @DisplayName("CP-CU18-90: los códigos de sesión y de red se delegan en los mensajes de acceso de CU23")
    void delegaEnAcceso() {
        assertEquals(MensajesAcceso.mensaje(CodigoError.SESION_NO_VALIDA, null),
                MensajesRolesPermisos.mensaje(CodigoError.SESION_NO_VALIDA, null));
        assertEquals(MensajesAcceso.mensaje(CodigoError.SIN_CONEXION, null),
                MensajesRolesPermisos.mensaje(CodigoError.SIN_CONEXION, null));
    }

    @Test
    @DisplayName("CP-CU18-91: recuento de usuarios, rol y estado")
    void recuentoRolYEstado() {
        assertEquals("No se han encontrado usuarios con los criterios indicados.", MensajesRolesPermisos.recuentoUsuarios(0));
        assertEquals("1 usuario encontrado.", MensajesRolesPermisos.recuentoUsuarios(1));
        assertEquals("3 usuarios encontrados.", MensajesRolesPermisos.recuentoUsuarios(3));
        assertEquals("Todos", MensajesRolesPermisos.rol(null));
        assertEquals("Médico", MensajesRolesPermisos.rol(Rol.MEDICO));
        assertEquals("ACTIVO", MensajesRolesPermisos.estado(true));
        assertEquals("INACTIVO", MensajesRolesPermisos.estado(false));
        assertEquals("Usuario 'a1b' activado.", MensajesRolesPermisos.estadoCambiado(new UsuarioSistema("a1b", "Ana", Rol.MEDICO, true, LocalDateTime.of(2026, 12, 1, 9, 0))));
    }
}

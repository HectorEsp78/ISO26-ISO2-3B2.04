package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.ActualizarPermisosRolRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AltaUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.ModificarUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PermisoSistema;
import es.uclm.esi.iso2.comun.dominio.PermisosRolDTO;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU18 (DEC-052 y DEC-096): mensajes del protocolo de roles y permisos. */
class ProtocoloRolesPermisosPruebasCU18Test {

    @Test
    @DisplayName("CP-CU18-66: las peticiones se componen con los campos en su orden")
    void peticiones() {
        assertEquals("BUSCAR_USUARIOS;adm;MEDICO;true", ProtocoloRolesPermisos.peticionBuscarUsuarios(
                new FiltroUsuariosDTO("adm", Rol.MEDICO, true)));
        assertEquals("BUSCAR_USUARIOS;;;", ProtocoloRolesPermisos.peticionBuscarUsuarios(null));
        assertEquals("REGISTRAR_USUARIO;MED-001;Nombre de prueba;MEDICO", ProtocoloRolesPermisos.peticionRegistrarUsuario(
                new AltaUsuarioRequestDTO("MED-001", "Nombre de prueba", Rol.MEDICO)));
        assertEquals("MODIFICAR_USUARIO;MED-001;Nombre de prueba;PACIENTE", ProtocoloRolesPermisos.peticionModificarUsuario(
                new ModificarUsuarioRequestDTO("MED-001", "Nombre de prueba", Rol.PACIENTE)));
        assertEquals("CAMBIAR_ESTADO_USUARIO;MED-001;false",
                ProtocoloRolesPermisos.peticionCambiarEstado("MED-001", false));
        assertEquals("OBTENER_PERMISOS_ROL;PACIENTE", ProtocoloRolesPermisos.peticionObtenerPermisosRol(Rol.PACIENTE));
        assertEquals("ACTUALIZAR_PERMISOS_ROL;MEDICO;2;A;B", ProtocoloRolesPermisos.peticionActualizarPermisosRol(
                new ActualizarPermisosRolRequestDTO(Rol.MEDICO, List.of("A", "B"))));
        assertEquals("COMPROBAR_PERMISO;admin1;GESTIONAR_PACIENTES",
                ProtocoloRolesPermisos.peticionComprobarPermiso("admin1", "GESTIONAR_PACIENTES"));
    }

    @Test
    @DisplayName("CP-CU18-67: usuarios, catálogo y permisos de un rol viajan y se leen sin pérdida")
    void respuestasDeIdaYVuelta() {
        List<UsuarioSistema> usuarios = List.of(new UsuarioSistema("admin1", "Nombre de prueba", Rol.ADMINISTRADOR, true, LocalDateTime.of(2026, 12, 15, 10, 0)),
                new UsuarioSistema("baja1", "Nombre de prueba", Rol.ADMINISTRATIVO, false, LocalDateTime.of(2026, 12, 15, 10, 0)));
        List<String> campos = Protocolo.descomponer(ProtocoloRolesPermisos.respuestaUsuarios(usuarios));
        assertEquals(usuarios, ProtocoloRolesPermisos.usuariosDesdeCampos(campos.subList(1, campos.size())));

        List<String> unico = Protocolo.descomponer(ProtocoloRolesPermisos.respuestaUsuario(usuarios.get(1)));
        assertEquals(usuarios.get(1), ProtocoloRolesPermisos.usuarioUnicoDesdeCampos(unico.subList(1, unico.size())));

        List<PermisoSistema> catalogo = List.of(new PermisoSistema("GESTIONAR_PACIENTES", "Pacientes", "CU12"));
        List<String> camposCatalogo = Protocolo.descomponer(ProtocoloRolesPermisos.respuestaCatalogo(catalogo));
        assertEquals(catalogo,
                ProtocoloRolesPermisos.catalogoDesdeCampos(camposCatalogo.subList(1, camposCatalogo.size())));

        PermisosRolDTO permisos = new PermisosRolDTO(Rol.MEDICO, List.of("A", "B"));
        List<String> camposPermisos = Protocolo.descomponer(ProtocoloRolesPermisos.respuestaPermisosRol(permisos));
        assertEquals(permisos,
                ProtocoloRolesPermisos.permisosRolDesdeCampos(camposPermisos.subList(1, camposPermisos.size())));
    }

    @Test
    @DisplayName("CP-CU18-68: listas vacías y respuesta de autorización")
    void listasVacias() {
        assertEquals("OK;0", ProtocoloRolesPermisos.respuestaUsuarios(List.of()));
        assertEquals(List.of(), ProtocoloRolesPermisos.usuariosDesdeCampos(List.of("0")));
        assertEquals("OK;AUTORIZADO", ProtocoloRolesPermisos.respuestaAutorizado());
    }

    @Test
    @DisplayName("CP-CU18-69: respuestas mal formadas → IllegalArgumentException")
    void respuestasMalFormadas() {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloRolesPermisos.usuariosDesdeCampos(List.of()));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloRolesPermisos.usuariosDesdeCampos(List.of("x")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloRolesPermisos.usuariosDesdeCampos(List.of("2", "a", "Nombre", "MEDICO", "true", "2026-12-15T10:00")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloRolesPermisos.usuariosDesdeCampos(List.of("1", "a", "Nombre", "JEFE", "true", "2026-12-15T10:00")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloRolesPermisos.usuariosDesdeCampos(
                        List.of("1", "a", "Nombre", "MEDICO", "quizá", "2026-12-15T10:00")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloRolesPermisos.usuariosDesdeCampos(
                        List.of("1", "a", "Nombre", "MEDICO", "true", "ayer")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloRolesPermisos.usuarioUnicoDesdeCampos(List.of("a")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloRolesPermisos.permisosRolDesdeCampos(List.of("MEDICO")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloRolesPermisos.permisosRolDesdeCampos(List.of("MEDICO", "3", "A")));
    }

    @Test
    @DisplayName("CP-CU18-70: el error lleva el detalle solo si lo hay")
    void errores() {
        assertEquals("ERROR;ACCESO_DENEGADO;GESTIONAR_PACIENTES",
                ProtocoloRolesPermisos.respuestaError(CodigoError.ACCESO_DENEGADO, "GESTIONAR_PACIENTES"));
        assertEquals("ERROR;ULTIMO_ADMINISTRADOR",
                ProtocoloRolesPermisos.respuestaError(CodigoError.ULTIMO_ADMINISTRADOR, null));
        assertEquals("ERROR;ULTIMO_ADMINISTRADOR",
                ProtocoloRolesPermisos.respuestaError(CodigoError.ULTIMO_ADMINISTRADOR, ""));
    }
}

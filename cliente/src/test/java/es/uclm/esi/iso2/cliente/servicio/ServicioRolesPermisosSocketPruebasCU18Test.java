package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.AltaUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU18 (DEC-052 y DEC-096) del servicio por sockets, con un servidor simulado. */
class ServicioRolesPermisosSocketPruebasCU18Test {

    @AfterEach
    void limpiarSesion() {
        SesionCliente.cerrar();
    }

    private static ServicioRolesPermisosSocket servicio(ServidorSimuladoEstadisticas servidor) {
        return new ServicioRolesPermisosSocket("localhost", servidor.servicio().puerto(), 2000);
    }

    @Test
    @DisplayName("CP-CU18-30: buscar usuarios envía BUSCAR_USUARIOS con los tres filtros y lee la lista de la respuesta")
    void buscarUsuarios() throws Exception {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;2;admin1;Administrador;ADMINISTRADOR;true;2026-12-01T09:00;baja1;Baja;ADMINISTRATIVO;false;2026-12-01T09:00")) {
            List<UsuarioSistema> usuarios = servicio(servidor).buscarUsuarios(new FiltroUsuariosDTO("a", null, null));

            assertEquals(List.of(new UsuarioSistema("admin1", "Administrador", Rol.ADMINISTRADOR, true, LocalDateTime.of(2026, 12, 1, 9, 0)),
                    new UsuarioSistema("baja1", "Baja", Rol.ADMINISTRATIVO, false, LocalDateTime.of(2026, 12, 1, 9, 0))), usuarios);
            assertTrue(servidor.peticion().startsWith("BUSCAR_USUARIOS;"), servidor.peticion());
        }
    }

    @Test
    @DisplayName("CP-CU18-62: errores del servidor, línea corrupta y servidor caído → excepción con el código de CU18")
    void errores() throws Exception {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("ERROR;USUARIO_DUPLICADO;MED-001")) {
            ExcepcionServicioRolesPermisos e = assertThrows(ExcepcionServicioRolesPermisos.class,
                    () -> servicio(servidor).registrarUsuario(new AltaUsuarioRequestDTO("MED-001", "Ana", Rol.MEDICO)));
            assertEquals(CodigoError.USUARIO_DUPLICADO, e.codigo());
            assertEquals("MED-001", e.detalle());
        }
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;3;solo-uno")) {
            assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioRolesPermisos.class,
                    () -> servicio(servidor).buscarUsuarios(null)).codigo());
        }
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas(null)) {
            assertEquals(CodigoError.SIN_CONEXION, assertThrows(ExcepcionServicioRolesPermisos.class,
                    () -> servicio(servidor).listarCatalogoPermisos()).codigo());
        }
        ServicioRolesPermisosSocket sinServidor = new ServicioRolesPermisosSocket("localhost",
                ServidorSimuladoEstadisticas.servicioSinServidor().puerto(), 500);
        assertEquals(CodigoError.SIN_CONEXION, assertThrows(ExcepcionServicioRolesPermisos.class,
                () -> sinServidor.cambiarEstadoUsuario("admin1", true)).codigo());
    }

    @Test
    @DisplayName("CP-CU18-96: comprobar permiso → true si el servidor responde OK, false si ACCESO_DENEGADO y error en otro caso")
    void comprobarPermiso() throws Exception {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK")) {
            assertTrue(servicio(servidor).comprobarPermiso("medico1", "SOLICITAR_PRUEBAS"));
            assertTrue(servidor.peticion().startsWith("COMPROBAR_PERMISO;medico1;SOLICITAR_PRUEBAS"), servidor.peticion());
        }
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("ERROR;ACCESO_DENEGADO;SOLICITAR_PRUEBAS")) {
            assertFalse(servicio(servidor).comprobarPermiso("recepcion1", "SOLICITAR_PRUEBAS"));
        }
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("ERROR;USUARIO_NO_ENCONTRADO;x")) {
            assertEquals(CodigoError.USUARIO_NO_ENCONTRADO, assertThrows(ExcepcionServicioRolesPermisos.class,
                    () -> servicio(servidor).comprobarPermiso("x", "SOLICITAR_PRUEBAS")).codigo());
        }
    }
}

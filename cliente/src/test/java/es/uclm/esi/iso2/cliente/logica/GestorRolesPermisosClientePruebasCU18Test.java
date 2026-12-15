package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioRolesPermisos;
import es.uclm.esi.iso2.cliente.servicio.IServicioRolesPermisos;
import es.uclm.esi.iso2.comun.dominio.ActualizarPermisosRolRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AltaUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.ModificarUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PermisoSistema;
import es.uclm.esi.iso2.comun.dominio.PermisosRolDTO;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.ArrayList;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU18 (DEC-052 y DEC-096) de la clase de control del cliente, con un servicio falso. */
class GestorRolesPermisosClientePruebasCU18Test {

    /** Servicio falso: devuelve lo configurado o lanza el error indicado, y apunta cada llamada. */
    private static class ServicioFalso implements IServicioRolesPermisos {
        ExcepcionServicioRolesPermisos error;
        final List<String> llamadas = new ArrayList<>();
        AltaUsuarioRequestDTO ultimaAlta;
        ModificarUsuarioRequestDTO ultimaModificacion;
        String ultimoIdEstado;
        ActualizarPermisosRolRequestDTO ultimaActualizacion;

        private void comprobar(String llamada) {
            llamadas.add(llamada);
            if (error != null) {
                throw error;
            }
        }

        @Override
        public List<UsuarioSistema> buscarUsuarios(FiltroUsuariosDTO filtro) {
            comprobar("buscar");
            return List.of(new UsuarioSistema("admin1", "Administrador", Rol.ADMINISTRADOR, true, LocalDateTime.of(2026, 12, 1, 9, 0)));
        }

        @Override
        public UsuarioSistema registrarUsuario(AltaUsuarioRequestDTO req) {
            comprobar("registrar");
            ultimaAlta = req;
            return new UsuarioSistema(req.idUsuario(), req.nombreCompleto(), req.rol(), true, LocalDateTime.of(2026, 12, 1, 9, 0));
        }

        @Override
        public UsuarioSistema modificarUsuario(ModificarUsuarioRequestDTO req) {
            comprobar("modificar");
            ultimaModificacion = req;
            return new UsuarioSistema(req.idUsuario(), req.nombreCompleto(), req.rol(), true, LocalDateTime.of(2026, 12, 1, 9, 0));
        }

        @Override
        public UsuarioSistema cambiarEstadoUsuario(String idUsuario, boolean activo) {
            comprobar("estado");
            ultimoIdEstado = idUsuario;
            return new UsuarioSistema(idUsuario, "Nombre", Rol.MEDICO, activo, LocalDateTime.of(2026, 12, 1, 9, 0));
        }

        @Override
        public List<PermisoSistema> listarCatalogoPermisos() {
            comprobar("catalogo");
            return List.of(new PermisoSistema("GESTIONAR_CITAS", "Citas", "CU13"));
        }

        @Override
        public PermisosRolDTO obtenerPermisosRol(Rol rol) {
            comprobar("permisos");
            return new PermisosRolDTO(rol, List.of("GESTIONAR_CITAS"));
        }

        @Override
        public PermisosRolDTO actualizarPermisosRol(ActualizarPermisosRolRequestDTO req) {
            comprobar("actualizar");
            ultimaActualizacion = req;
            return new PermisosRolDTO(req.rol(), req.codigosPermiso());
        }

        @Override
        public boolean comprobarPermiso(String idUsuario, String codigoPermiso) {
            comprobar("comprobar");
            return true;
        }
    }

    private ServicioFalso servicio;
    private GestorRolesPermisosCliente gestor;

    @BeforeEach
    void preparar() {
        servicio = new ServicioFalso();
        gestor = new GestorRolesPermisosCliente(servicio);
    }

    @Test
    @DisplayName("CP-CU18-27: registrar con el identificador con espacios → se envía recortado y el mensaje confirma el alta")
    void registrarRecortaElIdentificador() {
        ResultadoRolesPermisos<UsuarioSistema> r = gestor.registrarUsuario("  MED-001 ", "  Ana Gómez ", Rol.MEDICO);

        assertTrue(r.exito());
        assertEquals(new AltaUsuarioRequestDTO("MED-001", "Ana Gómez", Rol.MEDICO), servicio.ultimaAlta);
        assertEquals("Usuario 'MED-001' registrado con el rol Médico.", r.mensaje());
        assertNull(r.campoConError());
    }

    @Test
    @DisplayName("CP-CU18-28: modificar, cambiar estado, buscar, catálogo, permisos de un rol y guardarlos → éxito con su mensaje")
    void operacionesNominales() {
        ResultadoRolesPermisos<UsuarioSistema> modificado = gestor.modificarUsuario(" MED-001", " Ana Gómez Ruiz ", Rol.PACIENTE);
        assertTrue(modificado.exito());
        assertEquals("MED-001", servicio.ultimaModificacion.idUsuario());
        assertEquals("Ana Gómez Ruiz", servicio.ultimaModificacion.nombreCompleto());
        assertEquals("Usuario 'MED-001' actualizado: Ana Gómez Ruiz, Paciente.", modificado.mensaje());

        ResultadoRolesPermisos<UsuarioSistema> estado = gestor.cambiarEstado(" MED-001 ", false);
        assertTrue(estado.exito());
        assertEquals("MED-001", servicio.ultimoIdEstado);
        assertEquals("Usuario 'MED-001' desactivado.", estado.mensaje());
        assertEquals("Usuario 'MED-001' activado.", gestor.cambiarEstado("MED-001", true).mensaje());

        ResultadoRolesPermisos<List<UsuarioSistema>> usuarios = gestor.buscarUsuarios(FiltroUsuariosDTO.SIN_FILTROS);
        assertTrue(usuarios.exito());
        assertEquals("1 usuario encontrado.", usuarios.mensaje());

        assertEquals("1 permisos en el catálogo.", gestor.cargarCatalogoPermisos().mensaje());
        assertEquals("Permisos cargados para Médico.", gestor.obtenerPermisosRol(Rol.MEDICO).mensaje());

        ResultadoRolesPermisos<PermisosRolDTO> guardado = gestor.guardarPermisosRol(Rol.MEDICO, List.of("GESTIONAR_CITAS"));
        assertTrue(guardado.exito());
        assertEquals("Permisos de Médico actualizados (1 concedidos).", guardado.mensaje());
    }

    @Test
    @DisplayName("CP-CU18-56: identificador inválido o rol nulo → error del campo y no se llama al servicio")
    void validacionesPrevias() {
        assertEquals("idUsuario", gestor.registrarUsuario("ab", "Ana", Rol.MEDICO).campoConError());
        assertEquals("idUsuario", gestor.registrarUsuario(null, "Ana", Rol.MEDICO).campoConError());
        assertEquals("nombreCompleto", gestor.registrarUsuario("MED-001", " ", Rol.MEDICO).campoConError());
        assertEquals("nombreCompleto", gestor.modificarUsuario("MED-001", null, Rol.MEDICO).campoConError());
        assertEquals("El nombre completo es obligatorio.",
                gestor.registrarUsuario("MED-001", "", Rol.MEDICO).mensaje());
        assertEquals("rol", gestor.registrarUsuario("MED-001", "Ana", null).campoConError());
        assertEquals("idUsuario", gestor.modificarUsuario("a b", "Ana", Rol.MEDICO).campoConError());
        assertEquals("rol", gestor.modificarUsuario("MED-001", "Ana", null).campoConError());
        assertEquals("idUsuario", gestor.cambiarEstado("  ", true).campoConError());
        assertEquals("rol", gestor.obtenerPermisosRol(null).campoConError());
        assertEquals("rol", gestor.guardarPermisosRol(null, List.of()).campoConError());
        assertFalse(gestor.registrarUsuario("ab", "Ana", Rol.MEDICO).exito());
        assertEquals("El identificador debe tener entre 3 y 20 caracteres (letras, dígitos, ., _ o -).",
                gestor.registrarUsuario("ab", "Ana", Rol.MEDICO).mensaje());
        assertEquals("Debe seleccionar un rol.", gestor.registrarUsuario("MED-001", "Ana", null).mensaje());
        assertEquals(List.of(), servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU18-57: guardar los permisos de ADMINISTRADOR sin GESTIONAR_ROLES_PERMISOS → PERMISO_PROTEGIDO sin llamar al servidor (RN-08)")
    void permisoProtegidoNoSeEnvia() {
        ResultadoRolesPermisos<PermisosRolDTO> sinPermiso = gestor.guardarPermisosRol(Rol.ADMINISTRADOR, List.of("GESTIONAR_CITAS"));
        ResultadoRolesPermisos<PermisosRolDTO> listaNula = gestor.guardarPermisosRol(Rol.ADMINISTRADOR, null);

        for (ResultadoRolesPermisos<PermisosRolDTO> r : List.of(sinPermiso, listaNula)) {
            assertFalse(r.exito());
            assertEquals("No se puede revocar el permiso GESTIONAR_ROLES_PERMISOS del rol Administrador.", r.mensaje());
        }
        assertEquals(List.of(), servicio.llamadas);

        assertTrue(gestor.guardarPermisosRol(Rol.ADMINISTRADOR, List.of("GESTIONAR_ROLES_PERMISOS")).exito());
        assertTrue(gestor.guardarPermisosRol(Rol.MEDICO, null).exito());
        assertEquals(List.of(), servicio.ultimaActualizacion.codigosPermiso());
    }

    @Test
    @DisplayName("CP-CU18-58: errores del servicio → su mensaje, y se señala idUsuario solo en duplicado y no encontrado")
    void erroresDelServicio() {
        servicio.error = new ExcepcionServicioRolesPermisos(CodigoError.USUARIO_DUPLICADO, "MED-001");
        ResultadoRolesPermisos<UsuarioSistema> duplicado = gestor.registrarUsuario("MED-001", "Ana", Rol.MEDICO);
        assertEquals("idUsuario", duplicado.campoConError());
        assertEquals("Ya existe un usuario con el identificador 'MED-001'.", duplicado.mensaje());

        servicio.error = new ExcepcionServicioRolesPermisos(CodigoError.USUARIO_NO_ENCONTRADO, "MED-001");
        ResultadoRolesPermisos<UsuarioSistema> noExiste = gestor.modificarUsuario("MED-001", "Ana", Rol.MEDICO);
        assertEquals("idUsuario", noExiste.campoConError());
        assertEquals("No se ha encontrado el usuario 'MED-001'.", noExiste.mensaje());

        servicio.error = new ExcepcionServicioRolesPermisos(CodigoError.ULTIMO_ADMINISTRADOR, "admin1");
        ResultadoRolesPermisos<UsuarioSistema> ultimo = gestor.cambiarEstado("admin1", false);
        assertNull(ultimo.campoConError());
        assertEquals("No se puede desactivar ni cambiar de rol al último administrador activo.", ultimo.mensaje());

        servicio.error = new ExcepcionServicioRolesPermisos(CodigoError.PERMISO_NO_ENCONTRADO, "INVENTADO");
        assertEquals("El permiso 'INVENTADO' no existe en el catálogo.",
                gestor.guardarPermisosRol(Rol.MEDICO, List.of("INVENTADO")).mensaje());

        servicio.error = new ExcepcionServicioRolesPermisos(CodigoError.ACCESO_DENEGADO, "GESTIONAR_ROLES_PERMISOS");
        assertTrue(gestor.buscarUsuarios(null).mensaje().startsWith("Acceso denegado"));

        servicio.error = new ExcepcionServicioRolesPermisos(CodigoError.SIN_CONEXION, null);
        ResultadoRolesPermisos<List<PermisoSistema>> sinConexion = gestor.cargarCatalogoPermisos();
        assertFalse(sinConexion.exito());
        assertTrue(sinConexion.mensaje().contains("conexión"), sinConexion.mensaje());
    }

    @Test
    @DisplayName("CP-CU18-59: buscar sin resultados → mensaje «No se han encontrado usuarios…» (FA-07)")
    void sinResultados() {
        GestorRolesPermisosCliente sinUsuarios = new GestorRolesPermisosCliente(new ServicioFalso() {
            @Override
            public List<UsuarioSistema> buscarUsuarios(FiltroUsuariosDTO filtro) {
                return List.of();
            }
        });

        ResultadoRolesPermisos<List<UsuarioSistema>> r = sinUsuarios.buscarUsuarios(new FiltroUsuariosDTO("zzz", null, null));

        assertTrue(r.exito());
        assertEquals(List.of(), r.valor());
        assertEquals("No se han encontrado usuarios con los criterios indicados.", r.mensaje());
    }
}

package es.uclm.esi.iso2.servidor.roles;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.ActualizarPermisosRolRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AltaUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.ModificarUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PermisosRolDTO;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;
import es.uclm.esi.iso2.comun.dominio.ValidadorRolesPermisos;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloRolesPermisos;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * Pruebas cruzadas de CU18 (DEC-052 y DEC-096) de {@link RolesPermisosService} con un DAO en memoria.
 * CP-CU18-49 comprueba RN-10 tal como la escribe la especificación (sin permisos cargados, se rechaza).
 */
class RolesPermisosServicePruebasCU18Test {

    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-15T10:00:30Z"), ZoneId.of("UTC"));
    private static final LocalDateTime FECHA_FIJA = LocalDateTime.of(2026, 12, 15, 10, 0, 30);

    private static final String PROTEGIDO = "GESTIONAR_ROLES_PERMISOS";

    private DaoRolesPermisosFalso dao;
    private RolesPermisosService servicio;

    @BeforeEach
    void preparar() {
        dao = new DaoRolesPermisosFalso()
                .usuario("admin1", Rol.ADMINISTRADOR, true)
                .usuario("medico1", Rol.MEDICO, true)
                .usuario("baja1", Rol.ADMINISTRATIVO, false)
                .permiso(PROTEGIDO).permiso("GESTIONAR_PACIENTES").permiso("GESTIONAR_CITAS")
                .permiso("SOLICITAR_PRUEBAS")
                .concede(Rol.ADMINISTRADOR, PROTEGIDO)
                .concede(Rol.ADMINISTRATIVO, "GESTIONAR_PACIENTES", "GESTIONAR_CITAS")
                .concede(Rol.MEDICO, "SOLICITAR_PRUEBAS");
        servicio = new RolesPermisosService(dao, new ValidadorRolesPermisos(), RELOJ);
    }

    private static void esperaError(CodigoError codigo, String detalle, Executable accion) {
        RolesPermisosException e = assertThrows(RolesPermisosException.class, accion);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    private static Sesion sesion(String id, Rol rol) {
        return new Sesion("token", id, rol);
    }

    // ---------------------------------------------------------------- Altas

    @Test
    @DisplayName("CP-CU18-06: alta con identificador nuevo y rol MEDICO → usuario ACTIVO con ese rol")
    void altaNominal() {
        UsuarioSistema creado = servicio.registrarUsuario(new AltaUsuarioRequestDTO("  MED-002 ", "Nombre de prueba", Rol.MEDICO));

        assertEquals(new UsuarioSistema("MED-002", "Nombre de prueba", Rol.MEDICO, true, FECHA_FIJA), creado);
        assertEquals(creado, dao.buscarUsuarioPorId("MED-002").orElseThrow());
    }

    @Test
    @DisplayName("CP-CU18-100: el alta guarda el nombre completo sin espacios sobrantes y la fecha de alta la pone el servidor (RN-03)")
    void altaGuardaNombreYFecha() {
        UsuarioSistema creado = servicio.registrarUsuario(
                new AltaUsuarioRequestDTO("MED-003", "  Ana Gómez Ruiz  ", Rol.MEDICO));

        assertEquals("Ana Gómez Ruiz", creado.nombreCompleto());
        assertEquals(LocalDateTime.of(2026, 12, 15, 10, 0, 30), creado.fechaAlta());
        assertEquals(creado, dao.buscarUsuarioPorId("MED-003").orElseThrow());
    }

    @Test
    @DisplayName("CP-CU18-101: alta sin nombre completo → CAMPO_OBLIGATORIO en nombreCompleto y no se crea el usuario")
    void altaSinNombre() {
        esperaError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloRolesPermisos.CAMPO_NOMBRE,
                () -> servicio.registrarUsuario(new AltaUsuarioRequestDTO("MED-004", " ", Rol.MEDICO)));
        assertTrue(dao.buscarUsuarioPorId("MED-004").isEmpty());
    }

    @Test
    @DisplayName("CP-CU18-102: modificar cambia nombre y rol pero conserva la fecha de alta y el estado")
    void modificarConservaFechaDeAlta() {
        UsuarioSistema modificado = servicio.modificarUsuario(
                new ModificarUsuarioRequestDTO("medico1", "Nuevo Nombre", Rol.PACIENTE));

        assertEquals("Nuevo Nombre", modificado.nombreCompleto());
        assertEquals(Rol.PACIENTE, modificado.rol());
        assertEquals(DaoRolesPermisosFalso.FECHA_ALTA, modificado.fechaAlta());
        assertTrue(modificado.activo());
    }

    @Test
    @DisplayName("CP-CU18-38: alta con un identificador ya existente, también con otras mayúsculas → USUARIO_DUPLICADO")
    void altaDuplicada() {
        esperaError(CodigoError.USUARIO_DUPLICADO, ProtocoloRolesPermisos.CAMPO_ID_USUARIO,
                () -> servicio.registrarUsuario(new AltaUsuarioRequestDTO("medico1", "Nombre de prueba", Rol.PACIENTE)));
        esperaError(CodigoError.USUARIO_DUPLICADO, ProtocoloRolesPermisos.CAMPO_ID_USUARIO,
                () -> servicio.registrarUsuario(new AltaUsuarioRequestDTO("MEDICO1", "Nombre de prueba", Rol.PACIENTE)));

        assertEquals(Rol.MEDICO, dao.buscarUsuarioPorId("medico1").orElseThrow().rol());
        assertEquals(3, dao.buscarUsuarios(null).size());
    }

    @Test
    @DisplayName("CP-CU18-33: un alta con datos inválidos no guarda nada y señala el campo (FA-01)")
    void altaInvalidaNoGuarda() {
        esperaError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloRolesPermisos.CAMPO_ID_USUARIO,
                () -> servicio.registrarUsuario(new AltaUsuarioRequestDTO(" ", "Nombre de prueba", Rol.MEDICO)));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloRolesPermisos.CAMPO_ROL,
                () -> servicio.registrarUsuario(new AltaUsuarioRequestDTO("nuevo1", "Nombre de prueba", null)));

        assertEquals(3, dao.buscarUsuarios(null).size());
    }

    // ------------------------------------------------------- Modificaciones

    @Test
    @DisplayName("CP-CU18-07: cambio de rol de un usuario activo con dos administradores → rol cambiado y estado igual")
    void cambioDeRol() {
        dao.usuario("admin2", Rol.ADMINISTRADOR, true);

        UsuarioSistema modificado = servicio.modificarUsuario(new ModificarUsuarioRequestDTO("admin1", "Nombre de prueba", Rol.MEDICO));

        assertEquals(new UsuarioSistema("admin1", "Nombre de prueba", Rol.MEDICO, true, DaoRolesPermisosFalso.FECHA_ALTA), modificado);
        assertEquals(Rol.MEDICO, dao.buscarUsuarioPorId("admin1").orElseThrow().rol());
    }

    @Test
    @DisplayName("CP-CU18-08: el único administrador conserva su rol → OK y sin cambios")
    void mismoRolDelUnicoAdministrador() {
        UsuarioSistema modificado = servicio.modificarUsuario(
                new ModificarUsuarioRequestDTO("admin1", "Nombre de prueba", Rol.ADMINISTRADOR));

        assertEquals(new UsuarioSistema("admin1", "Nombre de prueba", Rol.ADMINISTRADOR, true, DaoRolesPermisosFalso.FECHA_ALTA), modificado);
    }

    @Test
    @DisplayName("CP-CU18-39: modificar o cambiar el estado de un usuario inexistente → USUARIO_NO_ENCONTRADO (FA-03)")
    void usuarioInexistente() {
        esperaError(CodigoError.USUARIO_NO_ENCONTRADO, ProtocoloRolesPermisos.CAMPO_ID_USUARIO,
                () -> servicio.modificarUsuario(new ModificarUsuarioRequestDTO("fantasma", "Nombre de prueba", Rol.MEDICO)));
        esperaError(CodigoError.USUARIO_NO_ENCONTRADO, ProtocoloRolesPermisos.CAMPO_ID_USUARIO,
                () -> servicio.cambiarEstadoUsuario("fantasma", false));
    }

    @Test
    @DisplayName("CP-CU18-40: cambiar de rol al único administrador activo → ULTIMO_ADMINISTRADOR y su rol no cambia")
    void ultimoAdministradorNoCambiaDeRol() {
        esperaError(CodigoError.ULTIMO_ADMINISTRADOR, ProtocoloRolesPermisos.CAMPO_ROL,
                () -> servicio.modificarUsuario(new ModificarUsuarioRequestDTO("admin1", "Nombre de prueba", Rol.MEDICO)));

        assertEquals(Rol.ADMINISTRADOR, dao.buscarUsuarioPorId("admin1").orElseThrow().rol());
    }

    @Test
    @DisplayName("CP-CU18-72: un administrador inactivo no cuenta; el único activo sigue protegido")
    void administradorInactivoNoCuenta() {
        dao.usuario("admin2", Rol.ADMINISTRADOR, false);

        esperaError(CodigoError.ULTIMO_ADMINISTRADOR, ProtocoloRolesPermisos.CAMPO_ROL,
                () -> servicio.modificarUsuario(new ModificarUsuarioRequestDTO("admin1", "Nombre de prueba", Rol.PACIENTE)));
        assertEquals(Rol.MEDICO, servicio.modificarUsuario(new ModificarUsuarioRequestDTO("admin2", "Nombre de prueba", Rol.MEDICO)).rol());
    }

    // ------------------------------------------------------- Cambios de estado

    @Test
    @DisplayName("CP-CU18-09: desactivar a un usuario activo que no es administrador → INACTIVO sin borrarlo (baja lógica)")
    void bajaLogica() {
        UsuarioSistema inactivo = servicio.cambiarEstadoUsuario("medico1", false);

        assertEquals(new UsuarioSistema("medico1", "Nombre de medico1", Rol.MEDICO, false, DaoRolesPermisosFalso.FECHA_ALTA), inactivo);
        assertFalse(dao.buscarUsuarioPorId("medico1").orElseThrow().activo());
        assertEquals(3, dao.buscarUsuarios(null).size());
    }

    @Test
    @DisplayName("CP-CU18-10: reactivar a un usuario inactivo → ACTIVO")
    void reactivar() {
        assertTrue(servicio.cambiarEstadoUsuario("baja1", true).activo());
    }

    @Test
    @DisplayName("CP-CU18-11: desactivar a un administrador cuando hay otro activo → INACTIVO")
    void desactivarAdministradorConOtroActivo() {
        dao.usuario("admin2", Rol.ADMINISTRADOR, true);

        assertFalse(servicio.cambiarEstadoUsuario("admin1", false).activo());
    }

    @Test
    @DisplayName("CP-CU18-41: desactivar al único administrador activo → ULTIMO_ADMINISTRADOR y sigue activo")
    void ultimoAdministradorNoSeDesactiva() {
        esperaError(CodigoError.ULTIMO_ADMINISTRADOR, ProtocoloRolesPermisos.CAMPO_ACTIVO,
                () -> servicio.cambiarEstadoUsuario("admin1", false));

        assertTrue(dao.buscarUsuarioPorId("admin1").orElseThrow().activo());
    }

    @Test
    @DisplayName("CP-CU18-73: cambiar el estado con un identificador no válido → error del campo idUsuario")
    void estadoConIdentificadorNoValido() {
        esperaError(CodigoError.CAMPO_NO_VALIDO, ProtocoloRolesPermisos.CAMPO_ID_USUARIO,
                () -> servicio.cambiarEstadoUsuario("ab", false));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloRolesPermisos.CAMPO_ID_USUARIO,
                () -> servicio.cambiarEstadoUsuario(null, false));
    }

    // ------------------------------------------------------------- Consultas

    @Test
    @DisplayName("CP-CU18-20: buscar sin filtros → todos los usuarios ordenados por identificador")
    void buscarSinFiltros() {
        List<String> ids = servicio.buscarUsuarios(FiltroUsuariosDTO.SIN_FILTROS).stream()
                .map(UsuarioSistema::idUsuario).toList();

        assertEquals(List.of("admin1", "baja1", "medico1"), ids);
    }

    // --------------------------------------------------------------- Permisos

    @Test
    @DisplayName("CP-CU18-12: actualizar los permisos de MEDICO con un subconjunto del catálogo → persistido y ordenado")
    void actualizarPermisosNominal() {
        PermisosRolDTO resultado = servicio.actualizarPermisosRol(
                new ActualizarPermisosRolRequestDTO(Rol.MEDICO, List.of("SOLICITAR_PRUEBAS", "GESTIONAR_CITAS")));

        assertEquals(List.of("GESTIONAR_CITAS", "SOLICITAR_PRUEBAS"), resultado.permisosConcedidos());
        assertEquals(resultado, servicio.obtenerPermisosRol(Rol.MEDICO));
    }

    @Test
    @DisplayName("CP-CU18-13: lista vacía para un rol que no es ADMINISTRADOR → OK, sin permisos")
    void actualizarConListaVacia() {
        PermisosRolDTO resultado = servicio.actualizarPermisosRol(
                new ActualizarPermisosRolRequestDTO(Rol.ADMINISTRATIVO, List.of()));

        assertEquals(List.of(), resultado.permisosConcedidos());
        assertEquals(List.of(), servicio.obtenerPermisosRol(Rol.ADMINISTRATIVO).permisosConcedidos());
    }

    @Test
    @DisplayName("CP-CU18-14: permisos duplicados y con espacios se guardan normalizados")
    void actualizarNormaliza() {
        PermisosRolDTO resultado = servicio.actualizarPermisosRol(new ActualizarPermisosRolRequestDTO(Rol.MEDICO,
                List.of(" SOLICITAR_PRUEBAS", "SOLICITAR_PRUEBAS ", "GESTIONAR_CITAS")));

        assertEquals(List.of("GESTIONAR_CITAS", "SOLICITAR_PRUEBAS"), resultado.permisosConcedidos());
    }

    @Test
    @DisplayName("CP-CU18-15: ADMINISTRADOR con el permiso protegido y otros → OK")
    void administradorConPermisoProtegido() {
        PermisosRolDTO resultado = servicio.actualizarPermisosRol(
                new ActualizarPermisosRolRequestDTO(Rol.ADMINISTRADOR, List.of(PROTEGIDO, "GESTIONAR_CITAS")));

        assertEquals(List.of("GESTIONAR_CITAS", PROTEGIDO), resultado.permisosConcedidos());
    }

    @Test
    @DisplayName("CP-CU18-42: un permiso fuera del catálogo → PERMISO_NO_ENCONTRADO y la matriz no cambia")
    void permisoFueraDelCatalogo() {
        esperaError(CodigoError.PERMISO_NO_ENCONTRADO, "INVENTADO", () -> servicio.actualizarPermisosRol(
                new ActualizarPermisosRolRequestDTO(Rol.MEDICO, List.of("SOLICITAR_PRUEBAS", "INVENTADO"))));

        assertEquals(List.of("SOLICITAR_PRUEBAS"), servicio.obtenerPermisosRol(Rol.MEDICO).permisosConcedidos());
        assertEquals(0, dao.reemplazos());
    }

    @Test
    @DisplayName("CP-CU18-43: ADMINISTRADOR sin GESTIONAR_ROLES_PERMISOS → PERMISO_PROTEGIDO y la matriz sigue intacta")
    void permisoProtegido() {
        esperaError(CodigoError.PERMISO_PROTEGIDO, PROTEGIDO, () -> servicio.actualizarPermisosRol(
                new ActualizarPermisosRolRequestDTO(Rol.ADMINISTRADOR, List.of("GESTIONAR_CITAS"))));
        esperaError(CodigoError.PERMISO_PROTEGIDO, PROTEGIDO, () -> servicio.actualizarPermisosRol(
                new ActualizarPermisosRolRequestDTO(Rol.ADMINISTRADOR, List.of())));

        assertEquals(List.of(PROTEGIDO), servicio.obtenerPermisosRol(Rol.ADMINISTRADOR).permisosConcedidos());
        assertEquals(0, dao.reemplazos());
    }

    @Test
    @DisplayName("CP-CU18-44: rol nulo al consultar o actualizar permisos → CAMPO_OBLIGATORIO en rol")
    void rolNulo() {
        esperaError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloRolesPermisos.CAMPO_ROL,
                () -> servicio.obtenerPermisosRol(null));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloRolesPermisos.CAMPO_ROL,
                () -> servicio.actualizarPermisosRol(new ActualizarPermisosRolRequestDTO(null, List.of())));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloRolesPermisos.CAMPO_ROL,
                () -> servicio.actualizarPermisosRol(null));
    }

    @Test
    @DisplayName("CP-CU18-74: el catálogo se devuelve tal como lo da el DAO")
    void catalogo() {
        assertEquals(4, servicio.listarCatalogoPermisos().size());
    }

    // ------------------------------------------------------- Comprobaciones

    @Test
    @DisplayName("CP-CU18-17: usuario activo cuyo rol tiene el permiso → sin excepción (CA-10)")
    void permisoConcedido() {
        assertDoesNotThrow(() -> servicio.comprobarPermiso("medico1", "SOLICITAR_PRUEBAS"));
        assertTrue(servicio.tienePermiso(" medico1 ", " SOLICITAR_PRUEBAS "));
    }

    @Test
    @DisplayName("CP-CU18-45: usuario inexistente, inactivo o con un rol sin el permiso → ACCESO_DENEGADO con el permiso")
    void accesoDenegado() {
        esperaError(CodigoError.ACCESO_DENEGADO, "GESTIONAR_PACIENTES",
                () -> servicio.comprobarPermiso("fantasma", "GESTIONAR_PACIENTES"));
        esperaError(CodigoError.ACCESO_DENEGADO, "GESTIONAR_PACIENTES",
                () -> servicio.comprobarPermiso("baja1", "GESTIONAR_PACIENTES"));
        esperaError(CodigoError.ACCESO_DENEGADO, "GESTIONAR_PACIENTES",
                () -> servicio.comprobarPermiso("medico1", "GESTIONAR_PACIENTES"));
    }

    @Test
    @DisplayName("CP-CU18-46: permiso nulo o en blanco → CAMPO_OBLIGATORIO en codigoPermiso")
    void permisoObligatorio() {
        esperaError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloRolesPermisos.CAMPO_PERMISO,
                () -> servicio.comprobarPermiso("medico1", null));
        esperaError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloRolesPermisos.CAMPO_PERMISO,
                () -> servicio.comprobarPermiso("medico1", "  "));
        assertFalse(servicio.tienePermiso(null, "SOLICITAR_PRUEBAS"));
        assertFalse(servicio.tienePermiso(" ", "SOLICITAR_PRUEBAS"));
    }

    @Test
    @DisplayName("CP-CU18-18: operación con permiso mapeado y usuario cuyo rol lo tiene → sin excepción")
    void operacionPermitida() {
        dao.usuario("recepcion1", Rol.ADMINISTRATIVO, true);

        assertDoesNotThrow(() -> servicio.comprobarOperacion(sesion("recepcion1", Rol.ADMINISTRATIVO), Protocolo.ALTA_PACIENTE));
    }

    @Test
    @DisplayName("CP-CU18-19: operación sin permiso asignado (catálogo público) → sin excepción")
    void operacionSinPermisoMapeado() {
        assertDoesNotThrow(() -> servicio.comprobarOperacion(sesion("medico1", Rol.MEDICO), "LISTAR_TIPOS_PRUEBA_ACTIVOS"));
        assertDoesNotThrow(() -> servicio.comprobarOperacion(sesion("medico1", Rol.MEDICO), null));
    }

    @Test
    @DisplayName("CP-CU18-47: sesión nula → ACCESO_DENEGADO con la operación")
    void sesionNula() {
        esperaError(CodigoError.ACCESO_DENEGADO, Protocolo.ALTA_PACIENTE,
                () -> servicio.comprobarOperacion(null, Protocolo.ALTA_PACIENTE));
    }

    @Test
    @DisplayName("CP-CU18-71: operación mapeada y rol sin el permiso, o usuario desactivado → ACCESO_DENEGADO (RN-09 y RN-10)")
    void operacionDenegada() {
        esperaError(CodigoError.ACCESO_DENEGADO, "GESTIONAR_PACIENTES",
                () -> servicio.comprobarOperacion(sesion("medico1", Rol.MEDICO), Protocolo.ALTA_PACIENTE));
        dao.usuario("recepcion1", Rol.ADMINISTRATIVO, false);
        esperaError(CodigoError.ACCESO_DENEGADO, "GESTIONAR_PACIENTES",
                () -> servicio.comprobarOperacion(sesion("recepcion1", Rol.ADMINISTRATIVO), Protocolo.ALTA_PACIENTE));
    }

    @Test
    @DisplayName("CP-CU18-49: sin permisos cargados en el catálogo, una operación protegida se rechaza (RN-10)")
    void catalogoVacio() {
        DaoRolesPermisosFalso sinCatalogo = new DaoRolesPermisosFalso().usuario("medico1", Rol.MEDICO, true);
        RolesPermisosService sinPermisos = new RolesPermisosService(sinCatalogo);

        RolesPermisosException e = assertThrows(RolesPermisosException.class,
                () -> sinPermisos.comprobarOperacion(sesion("medico1", Rol.MEDICO), Protocolo.ALTA_PACIENTE));
        assertEquals(CodigoError.ACCESO_DENEGADO, e.codigo());
    }

    @Test
    @DisplayName("CP-CU18-52 (servicio): revocar un permiso a un rol tiene efecto inmediato en las comprobaciones (CA-08)")
    void efectoInmediato() {
        dao.usuario("recepcion1", Rol.ADMINISTRATIVO, true);
        assertDoesNotThrow(() -> servicio.comprobarPermiso("recepcion1", "GESTIONAR_PACIENTES"));

        servicio.actualizarPermisosRol(new ActualizarPermisosRolRequestDTO(Rol.ADMINISTRATIVO, List.of("GESTIONAR_CITAS")));

        esperaError(CodigoError.ACCESO_DENEGADO, "GESTIONAR_PACIENTES",
                () -> servicio.comprobarPermiso("recepcion1", "GESTIONAR_PACIENTES"));
        assertDoesNotThrow(() -> servicio.comprobarPermiso("recepcion1", "GESTIONAR_CITAS"));
    }
}

package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.ActualizarPermisosRolRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AltaUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.ModificarUsuarioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PermisoSistema;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * Pruebas cruzadas de CU18 (DEC-052 y DEC-096) del servicio en memoria. El modo {@code memoria} simula al servidor,
 * así que CP-CU18-29 y CP-CU18-88 comparan sus datos y reglas con los de {@code 02_datos.sql} y del servicio real.
 */
class ServicioRolesPermisosEnMemoriaPruebasCU18Test {

    /** Catálogo de {@code 02_datos.sql} del servidor. */
    private static final Set<String> CATALOGO_DEL_SERVIDOR = Set.of("GESTIONAR_MIS_CITAS", "CONSULTAR_NOTIFICACIONES",
            "CONSULTAR_HISTORIAL", "REGISTRAR_OPINION", "CONSULTAR_MIS_SEGUIMIENTOS", "SOLICITAR_PRUEBAS",
            "PRESCRIBIR_SEGUIMIENTOS", "GESTIONAR_SOLICITUDES", "GESTIONAR_INFORMES", "REGISTRAR_PRUEBAS",
            "CONSULTAR_ESTADISTICAS", "GESTIONAR_PACIENTES", "GESTIONAR_CITAS", "ADMINISTRAR_AGENDAS",
            "ADMINISTRAR_LISTAS_ESPERA", "GENERAR_INFORMES_OPERATIVOS", "GUARDAR_OPERACIONES_EN_CURSO",
            "CONFIGURAR_PARAMETROS", "GESTIONAR_ROLES_PERMISOS", "AUDITAR_ACTIVIDADES", "INTEGRAR_SISTEMAS",
            "GENERAR_ESTADISTICAS_GLOBALES", "CREAR_COPIA_SEGURIDAD");

    private ServicioRolesPermisosEnMemoria servicio;

    @BeforeEach
    void preparar() {
        servicio = ServicioRolesPermisosEnMemoria.conDatosDeEjemplo();
    }

    private static void esperaError(CodigoError codigo, Executable accion) {
        assertEquals(codigo, assertThrows(ExcepcionServicioRolesPermisos.class, accion).codigo());
    }

    private static Set<String> codigos(List<String> lista) {
        return new TreeSet<>(lista);
    }

    @Test
    @DisplayName("CP-CU18-29: los usuarios de ejemplo son los de 02_datos.sql")
    void usuariosDeEjemplo() {
        assertEquals(List.of(
                new UsuarioSistema("12345678Z", "Lucía García Martín", Rol.PACIENTE, true, LocalDateTime.of(2026, 12, 1, 9, 0)),
                new UsuarioSistema("admin1", "Administrador del sistema", Rol.ADMINISTRADOR, true, LocalDateTime.of(2026, 12, 1, 9, 0)),
                new UsuarioSistema("baja1", "Usuario dado de baja", Rol.ADMINISTRATIVO, false, LocalDateTime.of(2026, 12, 1, 9, 0)),
                new UsuarioSistema("medico1", "Médico de ejemplo", Rol.MEDICO, true, LocalDateTime.of(2026, 12, 1, 9, 0)),
                new UsuarioSistema("recepcion1", "Personal de recepción", Rol.ADMINISTRATIVO, true, LocalDateTime.of(2026, 12, 1, 9, 0))),
                servicio.buscarUsuarios(null));
    }

    @Test
    @DisplayName("CP-CU18-92: el catálogo de ejemplo tiene los 23 códigos de permiso del servidor")
    void catalogoIgualAlDelServidor() {
        Set<String> codigosMemoria = new TreeSet<>();
        for (PermisoSistema p : servicio.listarCatalogoPermisos()) {
            codigosMemoria.add(p.codigo());
        }

        assertEquals(new TreeSet<>(CATALOGO_DEL_SERVIDOR), codigosMemoria);
    }

    @Test
    @DisplayName("CP-CU18-93: la matriz inicial de cada rol es la de 02_datos.sql")
    void matrizIgualALaDelServidor() {
        assertEquals(new TreeSet<>(Set.of("GESTIONAR_MIS_CITAS", "CONSULTAR_NOTIFICACIONES", "CONSULTAR_HISTORIAL",
                "REGISTRAR_OPINION", "CONSULTAR_MIS_SEGUIMIENTOS")),
                codigos(servicio.obtenerPermisosRol(Rol.PACIENTE).permisosConcedidos()));
        assertEquals(new TreeSet<>(Set.of("SOLICITAR_PRUEBAS", "PRESCRIBIR_SEGUIMIENTOS", "GESTIONAR_SOLICITUDES",
                "GESTIONAR_INFORMES", "REGISTRAR_PRUEBAS", "CONSULTAR_ESTADISTICAS", "ADMINISTRAR_AGENDAS")),
                codigos(servicio.obtenerPermisosRol(Rol.MEDICO).permisosConcedidos()));
        assertEquals(new TreeSet<>(Set.of("GESTIONAR_PACIENTES", "GESTIONAR_CITAS", "ADMINISTRAR_AGENDAS",
                "ADMINISTRAR_LISTAS_ESPERA", "GENERAR_INFORMES_OPERATIVOS", "GUARDAR_OPERACIONES_EN_CURSO")),
                codigos(servicio.obtenerPermisosRol(Rol.ADMINISTRATIVO).permisosConcedidos()));
        assertEquals(new TreeSet<>(Set.of("CONFIGURAR_PARAMETROS", "GESTIONAR_ROLES_PERMISOS", "AUDITAR_ACTIVIDADES",
                "INTEGRAR_SISTEMAS", "GENERAR_ESTADISTICAS_GLOBALES", "CREAR_COPIA_SEGURIDAD")),
                codigos(servicio.obtenerPermisosRol(Rol.ADMINISTRADOR).permisosConcedidos()));
    }

    @Test
    @DisplayName("CP-CU18-61: reglas RN-06, RN-08, usuario o permiso inexistente y duplicado exacto, como el servidor")
    void reglasDeNegocio() {
        esperaError(CodigoError.ULTIMO_ADMINISTRADOR,
                () -> servicio.modificarUsuario(new ModificarUsuarioRequestDTO("admin1", "Nombre de prueba", Rol.MEDICO)));
        esperaError(CodigoError.ULTIMO_ADMINISTRADOR, () -> servicio.cambiarEstadoUsuario("admin1", false));
        esperaError(CodigoError.PERMISO_PROTEGIDO, () -> servicio.actualizarPermisosRol(
                new ActualizarPermisosRolRequestDTO(Rol.ADMINISTRADOR, List.of("CONFIGURAR_PARAMETROS"))));
        esperaError(CodigoError.PERMISO_NO_ENCONTRADO, () -> servicio.actualizarPermisosRol(
                new ActualizarPermisosRolRequestDTO(Rol.MEDICO, List.of("INVENTADO"))));
        esperaError(CodigoError.USUARIO_NO_ENCONTRADO, () -> servicio.cambiarEstadoUsuario("fantasma", true));
        esperaError(CodigoError.USUARIO_NO_ENCONTRADO,
                () -> servicio.modificarUsuario(new ModificarUsuarioRequestDTO("fantasma", "Nombre de prueba", Rol.MEDICO)));
        esperaError(CodigoError.USUARIO_DUPLICADO,
                () -> servicio.registrarUsuario(new AltaUsuarioRequestDTO("medico1", "Nombre de prueba", Rol.PACIENTE)));
        assertEquals(Rol.ADMINISTRADOR, servicio.buscarUsuarios(new FiltroUsuariosDTO("admin", null, null)).get(0).rol());
    }

    @Test
    @DisplayName("CP-CU18-88: un alta con el mismo identificador en otras mayúsculas es duplicado, como en el servidor (RN-04)")
    void duplicadoSinDistinguirMayusculas() {
        esperaError(CodigoError.USUARIO_DUPLICADO,
                () -> servicio.registrarUsuario(new AltaUsuarioRequestDTO("MEDICO1", "Nombre de prueba", Rol.PACIENTE)));
    }

    @Test
    @DisplayName("CP-CU18-104: el alta guarda nombre y fecha de alta; modificar cambia el nombre y conserva la fecha; se busca por nombre")
    void nombreYFechaDeAlta() {
        UsuarioSistema creado = servicio.registrarUsuario(new AltaUsuarioRequestDTO("med2", "  Lucía Pérez  ", Rol.MEDICO));

        assertEquals("Lucía Pérez", creado.nombreCompleto());
        assertNotNull(creado.fechaAlta());
        UsuarioSistema modificado = servicio.modificarUsuario(new ModificarUsuarioRequestDTO("MED2", "Lucía Pérez Gil", Rol.MEDICO));
        assertEquals("Lucía Pérez Gil", modificado.nombreCompleto());
        assertEquals(creado.fechaAlta(), modificado.fechaAlta());
        assertEquals(List.of("med2"), servicio.buscarUsuarios(new FiltroUsuariosDTO("pérez gil", null, null)).stream()
                .map(UsuarioSistema::idUsuario).toList());
    }

    @Test
    @DisplayName("CP-CU18-94: con dos administradores se puede desactivar o cambiar de rol a uno; sus cambios se ven en la búsqueda")
    void operacionesConDosAdministradores() {
        servicio.registrarUsuario(new AltaUsuarioRequestDTO("admin2", "Nombre de prueba", Rol.ADMINISTRADOR));

        assertFalse(servicio.cambiarEstadoUsuario("admin1", false).activo());
        assertEquals(Rol.PACIENTE, servicio.modificarUsuario(new ModificarUsuarioRequestDTO("baja1", "Nombre de prueba", Rol.PACIENTE)).rol());
        assertEquals(List.of("admin1", "baja1"),
                servicio.buscarUsuarios(new FiltroUsuariosDTO(null, null, false)).stream()
                        .map(UsuarioSistema::idUsuario).toList());
    }

    @Test
    @DisplayName("CP-CU18-95: comprobar permiso → true solo para usuario activo cuyo rol tiene el permiso")
    void comprobarPermiso() {
        assertTrue(servicio.comprobarPermiso("medico1", "SOLICITAR_PRUEBAS"));
        assertFalse(servicio.comprobarPermiso("medico1", "GESTIONAR_PACIENTES"));
        assertFalse(servicio.comprobarPermiso("baja1", "GESTIONAR_PACIENTES"));
        assertFalse(servicio.comprobarPermiso("fantasma", "GESTIONAR_PACIENTES"));
        assertFalse(servicio.comprobarPermiso(null, "GESTIONAR_PACIENTES"));
    }
}

package es.uclm.esi.iso2.servidor.roles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.PermisoSistema;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU18 (DEC-052 y DEC-096) de {@link RolesPermisosDAO} sobre H2 en memoria en modo MySQL
 * (DEC-093), con los scripts reales {@code 01_esquema.sql} y {@code 02_datos.sql}. Los usuarios de ejemplo son
 * {@code admin1} (administrador), {@code recepcion1} (administrativo), {@code medico1} y {@code baja1}
 * (administrativo desactivado).
 */
class RolesPermisosDAOPruebasCU18Test {

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    private FabricaConexiones conexiones;
    private RolesPermisosDAO dao;

    @BeforeEach
    void preparar() {
        conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:rolespermisoscu18" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        dao = new RolesPermisosDAO(conexiones);
    }

    private static List<String> ids(List<UsuarioSistema> usuarios) {
        return usuarios.stream().map(UsuarioSistema::idUsuario).toList();
    }

    @Test
    @DisplayName("CP-CU18-20: buscar sin filtros → todos los usuarios ordenados por identificador ascendente")
    void buscarSinFiltros() {
        assertEquals(List.of("12345678Z", "admin1", "baja1", "medico1", "recepcion1"), ids(dao.buscarUsuarios(null)));
        assertEquals(List.of("12345678Z", "admin1", "baja1", "medico1", "recepcion1"),
                ids(dao.buscarUsuarios(FiltroUsuariosDTO.SIN_FILTROS)));
    }

    @Test
    @DisplayName("CP-CU18-21: filtros por texto (sin distinguir mayúsculas), rol y estado, solos y combinados")
    void buscarConFiltros() {
        assertEquals(List.of("medico1"), ids(dao.buscarUsuarios(new FiltroUsuariosDTO("MED", null, null))));
        assertEquals(List.of("baja1", "recepcion1"),
                ids(dao.buscarUsuarios(new FiltroUsuariosDTO(null, Rol.ADMINISTRATIVO, null))));
        assertEquals(List.of("baja1"), ids(dao.buscarUsuarios(new FiltroUsuariosDTO(null, null, false))));
        assertEquals(List.of("recepcion1"),
                ids(dao.buscarUsuarios(new FiltroUsuariosDTO("recep", Rol.ADMINISTRATIVO, true))));
        assertEquals(List.of(), dao.buscarUsuarios(new FiltroUsuariosDTO("zzz", null, null)));
        assertEquals(List.of("admin1"), ids(dao.buscarUsuarios(new FiltroUsuariosDTO("Administrador del", null, null))));
        assertEquals(5, dao.buscarUsuarios(new FiltroUsuariosDTO("   ", null, null)).size());
    }

    @Test
    @DisplayName("CP-CU18-22: crear un usuario y buscarlo con otras mayúsculas; cambiar rol y estado sin distinguirlas")
    void crearYBuscarSinDistinguirMayusculas() {
        LocalDateTime alta = LocalDateTime.of(2026, 12, 15, 10, 0, 30);
        dao.crearUsuario(new UsuarioSistema("MED-777", "Ana Gómez", Rol.MEDICO, true, alta));

        UsuarioSistema encontrado = dao.buscarUsuarioPorId("med-777").orElseThrow();
        assertEquals(new UsuarioSistema("MED-777", "Ana Gómez", Rol.MEDICO, true, alta), encontrado);
        assertTrue(dao.actualizarUsuario("MED-777", "Ana Gómez Ruiz", Rol.PACIENTE));
        assertTrue(dao.actualizarEstadoUsuario("med-777", false));
        assertEquals(new UsuarioSistema("MED-777", "Ana Gómez Ruiz", Rol.PACIENTE, false, alta),
                dao.buscarUsuarioPorId("MED-777").orElseThrow());
        assertTrue(dao.buscarUsuarioPorId("no-existe").isEmpty());
    }

    @Test
    @DisplayName("CP-CU18-75: actualizar rol o estado de un usuario que no existe → false")
    void actualizarInexistente() {
        assertFalse(dao.actualizarUsuario("no-existe", "Nombre", Rol.MEDICO));
        assertFalse(dao.actualizarEstadoUsuario("no-existe", false));
    }

    @Test
    @DisplayName("CP-CU18-76: contar administradores activos ignora a los inactivos")
    void contarAdministradoresActivos() {
        assertEquals(1, dao.contarAdministradoresActivos());

        dao.crearUsuario(new UsuarioSistema("adm-inactivo", "Admin inactivo", Rol.ADMINISTRADOR, false, LocalDateTime.of(2026, 12, 15, 10, 0)));
        assertEquals(1, dao.contarAdministradoresActivos());

        dao.crearUsuario(new UsuarioSistema("adm-activo", "Admin activo", Rol.ADMINISTRADOR, true, LocalDateTime.of(2026, 12, 15, 10, 0)));
        assertEquals(2, dao.contarAdministradoresActivos());
    }

    @Test
    @DisplayName("CP-CU18-16: catálogo de 23 permisos y matriz inicial de cada rol (CA-07)")
    void catalogoYMatrizInicial() {
        List<PermisoSistema> catalogo = dao.listarCatalogoPermisos();

        assertEquals(23, catalogo.size());
        assertEquals("CU01", catalogo.get(0).moduloCU());
        assertEquals(5, dao.listarCodigosPermisosRol(Rol.PACIENTE).size());
        assertEquals(7, dao.listarCodigosPermisosRol(Rol.MEDICO).size());
        assertEquals(6, dao.listarCodigosPermisosRol(Rol.ADMINISTRATIVO).size());
        assertEquals(6, dao.listarCodigosPermisosRol(Rol.ADMINISTRADOR).size());
        assertTrue(dao.listarCodigosPermisosRol(Rol.ADMINISTRADOR).contains("GESTIONAR_ROLES_PERMISOS"));
        assertTrue(dao.rolTienePermiso(Rol.MEDICO, "SOLICITAR_PRUEBAS"));
        assertFalse(dao.rolTienePermiso(Rol.PACIENTE, "GESTIONAR_PACIENTES"));
    }

    @Test
    @DisplayName("CP-CU18-24: los scripts SQL se pueden volver a ejecutar sin duplicar catálogo ni matriz (CA-11)")
    void scriptsIdempotentes() {
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");

        assertEquals(23, dao.listarCatalogoPermisos().size());
        assertEquals(6, dao.listarCodigosPermisosRol(Rol.ADMINISTRADOR).size());
        assertEquals(5, dao.buscarUsuarios(null).size());
    }

    @Test
    @DisplayName("CP-CU18-23: reemplazar los permisos de un rol deja exactamente la lista nueva")
    void reemplazarPermisos() {
        dao.reemplazarPermisosRol(Rol.MEDICO, List.of("GESTIONAR_CITAS", "CONSULTAR_ESTADISTICAS"));

        assertEquals(List.of("CONSULTAR_ESTADISTICAS", "GESTIONAR_CITAS"), dao.listarCodigosPermisosRol(Rol.MEDICO));
        assertFalse(dao.rolTienePermiso(Rol.MEDICO, "SOLICITAR_PRUEBAS"));
        assertEquals(5, dao.listarCodigosPermisosRol(Rol.PACIENTE).size());

        dao.reemplazarPermisosRol(Rol.MEDICO, List.of());
        assertEquals(List.of(), dao.listarCodigosPermisosRol(Rol.MEDICO));
    }

    @Test
    @DisplayName("CP-CU18-55: reemplazar con un código inexistente falla y la matriz anterior queda intacta (RN-07)")
    void reemplazarEsAtomico() {
        List<String> antes = dao.listarCodigosPermisosRol(Rol.MEDICO);

        assertThrows(ErrorPersistencia.class,
                () -> dao.reemplazarPermisosRol(Rol.MEDICO, List.of("GESTIONAR_CITAS", "NO_EXISTE")));

        assertEquals(antes, dao.listarCodigosPermisosRol(Rol.MEDICO));
    }
}

package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.ValidadorRolesPermisos;
import es.uclm.esi.iso2.servidor.roles.DaoRolesPermisosFalso;
import es.uclm.esi.iso2.servidor.roles.RolesPermisosService;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU18 (DEC-052 y DEC-096) de las operaciones de red, con un DAO en memoria. */
class OperacionesRolesPermisosPruebasCU18Test {

    private ManejadorPeticiones manejador;

    @BeforeEach
    void preparar() {
        DaoRolesPermisosFalso dao = new DaoRolesPermisosFalso()
                .usuario("admin1", Rol.ADMINISTRADOR, true)
                .usuario("medico1", Rol.MEDICO, true)
                .usuario("baja1", Rol.ADMINISTRATIVO, false)
                .permiso("GESTIONAR_ROLES_PERMISOS").permiso("GESTIONAR_CITAS").permiso("SOLICITAR_PRUEBAS")
                .concede(Rol.ADMINISTRADOR, "GESTIONAR_ROLES_PERMISOS")
                .concede(Rol.MEDICO, "SOLICITAR_PRUEBAS");
        manejador = new ManejadorPeticiones();
        OperacionesRolesPermisos.registrar(manejador, new RolesPermisosService(dao, new ValidadorRolesPermisos(),
                Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneId.of("UTC"))));
    }

    @Test
    @DisplayName("CP-CU18-25: las 8 operaciones con argumentos correctos responden OK con el formato del protocolo")
    void operacionesNominales() {
        assertEquals("OK;3;admin1;Nombre de admin1;ADMINISTRADOR;true;2026-12-01T09:00;baja1;Nombre de baja1;ADMINISTRATIVO;false;2026-12-01T09:00;medico1;Nombre de medico1;MEDICO;true;2026-12-01T09:00",
                manejador.atender("BUSCAR_USUARIOS;;;"));
        assertEquals("OK;nuevo1;Nuevo Usuario;PACIENTE;true;2026-12-15T10:00",
                manejador.atender("REGISTRAR_USUARIO;nuevo1;Nuevo Usuario;PACIENTE"));
        assertEquals("OK;medico1;Médico Renombrado;ADMINISTRATIVO;true;2026-12-01T09:00",
                manejador.atender("MODIFICAR_USUARIO;medico1;Médico Renombrado;ADMINISTRATIVO"));
        assertEquals("OK;medico1;Médico Renombrado;ADMINISTRATIVO;false;2026-12-01T09:00", manejador.atender("CAMBIAR_ESTADO_USUARIO;medico1;false"));
        assertTrue(manejador.atender("LISTAR_PERMISOS_CATALOGO").startsWith("OK;3;"));
        assertEquals("OK;MEDICO;1;SOLICITAR_PRUEBAS", manejador.atender("OBTENER_PERMISOS_ROL;MEDICO"));
        assertEquals("OK;MEDICO;1;GESTIONAR_CITAS",
                manejador.atender("ACTUALIZAR_PERMISOS_ROL;MEDICO;1;GESTIONAR_CITAS"));
        assertEquals("OK;AUTORIZADO", manejador.atender("COMPROBAR_PERMISO;admin1;GESTIONAR_ROLES_PERMISOS"));
    }

    @Test
    @DisplayName("CP-CU18-77: buscar con filtros por texto, rol y estado")
    void buscarConFiltros() {
        assertEquals("OK;1;baja1;Nombre de baja1;ADMINISTRATIVO;false;2026-12-01T09:00", manejador.atender("BUSCAR_USUARIOS;;;false"));
        assertEquals("OK;1;medico1;Nombre de medico1;MEDICO;true;2026-12-01T09:00", manejador.atender("BUSCAR_USUARIOS;med;MEDICO;true"));
        assertEquals("OK;0", manejador.atender("BUSCAR_USUARIOS;zzz;;"));
        assertEquals("OK;1;baja1;Nombre de baja1;ADMINISTRATIVO;false;2026-12-01T09:00", manejador.atender("BUSCAR_USUARIOS;Nombre de baja;;"));
    }

    @Test
    @DisplayName("CP-CU18-54: rol desconocido o estado que no es true/false → ROL_NO_ENCONTRADO / CAMPO_NO_VALIDO")
    void valoresNoValidos() {
        assertEquals("ERROR;ROL_NO_ENCONTRADO;JEFE", manejador.atender("OBTENER_PERMISOS_ROL;JEFE"));
        assertEquals("ERROR;ROL_NO_ENCONTRADO;JEFE", manejador.atender("REGISTRAR_USUARIO;nuevo1;Nuevo Usuario;JEFE"));
        assertEquals("ERROR;ROL_NO_ENCONTRADO;JEFE", manejador.atender("BUSCAR_USUARIOS;;JEFE;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;activo", manejador.atender("CAMBIAR_ESTADO_USUARIO;medico1;quizas"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;activo", manejador.atender("BUSCAR_USUARIOS;;;quizas"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;rol", manejador.atender("OBTENER_PERMISOS_ROL;"));
    }

    @Test
    @DisplayName("CP-CU18-78: número de argumentos erróneo, o cantidad de permisos que no coincide → PETICION_NO_VALIDA")
    void argumentosErroneos() {
        for (String peticion : new String[] {"BUSCAR_USUARIOS;a;b", "REGISTRAR_USUARIO;solo1;Nombre", "LISTAR_PERMISOS_CATALOGO;x",
                "ACTUALIZAR_PERMISOS_ROL;MEDICO", "ACTUALIZAR_PERMISOS_ROL;MEDICO;2;GESTIONAR_CITAS",
                "ACTUALIZAR_PERMISOS_ROL;MEDICO;-1", "ACTUALIZAR_PERMISOS_ROL;MEDICO;dos;A;B",
                "ACTUALIZAR_PERMISOS_ROL;MEDICO;0;sobra", "COMPROBAR_PERMISO;admin1"}) {
            assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender(peticion), peticion);
        }
    }

    @Test
    @DisplayName("CP-CU18-79: los errores del servicio llegan con su código y detalle")
    void erroresDelServicio() {
        assertEquals("ERROR;USUARIO_DUPLICADO;idUsuario", manejador.atender("REGISTRAR_USUARIO;medico1;Nombre;MEDICO"));
        assertEquals("ERROR;USUARIO_NO_ENCONTRADO;idUsuario", manejador.atender("MODIFICAR_USUARIO;fantasma;Nombre;MEDICO"));
        assertEquals("ERROR;ULTIMO_ADMINISTRADOR;activo", manejador.atender("CAMBIAR_ESTADO_USUARIO;admin1;false"));
        assertEquals("ERROR;PERMISO_PROTEGIDO;GESTIONAR_ROLES_PERMISOS",
                manejador.atender("ACTUALIZAR_PERMISOS_ROL;ADMINISTRADOR;0"));
        assertEquals("ERROR;PERMISO_NO_ENCONTRADO;INVENTADO",
                manejador.atender("ACTUALIZAR_PERMISOS_ROL;MEDICO;1;INVENTADO"));
        assertEquals("ERROR;ACCESO_DENEGADO;GESTIONAR_CITAS", manejador.atender("COMPROBAR_PERMISO;baja1;GESTIONAR_CITAS"));
    }
}

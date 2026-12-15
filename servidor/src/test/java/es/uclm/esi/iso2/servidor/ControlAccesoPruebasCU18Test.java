package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU18 (DEC-052 y DEC-096) con el servidor completo: sockets, H2 en modo MySQL, los scripts
 * reales y el servidor exigiendo sesión y permisos. Usuarios de {@code 02_datos.sql} (contraseña
 * {@code Radio2026!}): {@code admin1}, {@code recepcion1}, {@code medico1} y {@code baja1}; la prueba añade
 * {@code pac1} (paciente) y {@code admin2} (administrador) con la misma contraseña.
 * CP-CU18-48 comprueba RN-10 tal como la escribe la especificación: si falla, es un defecto de CU18.
 */
class ControlAccesoPruebasCU18Test {

    private static final AtomicInteger CONTADOR = new AtomicInteger();
    private static final String CLAVE = "Radio2026!";
    private static final String DENEGADO = "ERROR;ACCESO_DENEGADO";

    private FabricaConexiones conexiones;
    private Servidor servidor;
    private Socket socket;
    private PrintWriter salida;
    private BufferedReader entrada;

    @BeforeEach
    void arrancar() throws Exception {
        conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:controlaccesocu18" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        copiarUsuario("pac1", "PACIENTE");
        copiarUsuario("admin2", "ADMINISTRADOR");
        servidor = Servidor.crear(0, conexiones, Path.of("imagenes"), true);
        servidor.arrancar();
        socket = new Socket("localhost", servidor.puerto());
        salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
        entrada = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
    }

    @AfterEach
    void parar() throws Exception {
        socket.close();
        servidor.close();
    }

    /** Crea un usuario activo con las mismas credenciales que medico1. */
    private void copiarUsuario(String id, String rol) throws SQLException {
        try (Connection c = conexiones.abrir(); Statement s = c.createStatement()) {
            s.executeUpdate("INSERT INTO usuario (id, rol, activo) VALUES ('" + id + "', '" + rol + "', TRUE)");
            s.executeUpdate("INSERT INTO credencial (id_usuario, hash, sal) "
                    + "SELECT '" + id + "', hash, sal FROM credencial WHERE id_usuario = 'medico1'");
        }
    }

    private String pedir(String linea) throws IOException {
        salida.println(linea);
        return entrada.readLine();
    }

    private String entrar(String id) throws IOException {
        String respuesta = pedir("INICIAR_SESION;" + id + ";" + CLAVE);
        assertTrue(respuesta.startsWith("OK;"), respuesta);
        return Protocolo.descomponer(respuesta).get(1);
    }

    private String pedir(String token, String operacion) throws IOException {
        return pedir(ProtocoloAcceso.envolver(token, operacion));
    }

    private static void assertPermitida(String respuesta) {
        assertFalse(respuesta.startsWith(DENEGADO) || respuesta.startsWith("ERROR;SESION_NO_VALIDA"), respuesta);
    }

    @Test
    @DisplayName("CP-CU18-32: el administrador gestiona usuarios y el administrativo usa sus operaciones")
    void cadaRolUsaSusOperaciones() throws IOException {
        String admin = entrar("admin1");
        String recepcion = entrar("recepcion1");

        assertTrue(pedir(admin, "BUSCAR_USUARIOS;;;").startsWith("OK;"));
        assertPermitida(pedir(recepcion, "BUSCAR_PACIENTE;12345678Z"));
    }

    @Test
    @DisplayName("CP-CU18-50: un rol sin GESTIONAR_ROLES_PERMISOS no puede usar las operaciones de CU18")
    void administrativoNoGestionaRoles() throws IOException {
        String recepcion = entrar("recepcion1");
        String medico = entrar("medico1");

        assertEquals("ERROR;ACCESO_DENEGADO;GESTIONAR_ROLES_PERMISOS", pedir(recepcion, "BUSCAR_USUARIOS;;;"));
        assertEquals("ERROR;ACCESO_DENEGADO;GESTIONAR_ROLES_PERMISOS",
                pedir(medico, "REGISTRAR_USUARIO;nuevo1;Nuevo Usuario;ADMINISTRADOR"));
        assertEquals("ERROR;ACCESO_DENEGADO;GESTIONAR_ROLES_PERMISOS",
                pedir(medico, "ACTUALIZAR_PERMISOS_ROL;MEDICO;1;GESTIONAR_ROLES_PERMISOS"));
    }

    @Test
    @DisplayName("CP-CU18-87: un médico no puede usar operaciones de personal administrativo")
    void medicoNoUsaOperacionesAdministrativas() throws IOException {
        String medico = entrar("medico1");

        assertEquals("ERROR;ACCESO_DENEGADO;GESTIONAR_PACIENTES", pedir(medico, "ALTA_PACIENTE;a;b;c"));
    }

    @Test
    @DisplayName("CP-CU18-48: un paciente no puede usar las operaciones de CU10 que no tienen permiso asignado (RN-10)")
    void pacienteNoUsaOperacionesDeCU10() throws IOException {
        String paciente = entrar("pac1");

        assertTrue(pedir(paciente, "CANCELAR_PRUEBA;1;a;b").startsWith(DENEGADO));
        assertTrue(pedir(paciente, "ANADIR_INCIDENCIA;1;a;b;c").startsWith(DENEGADO));
        assertTrue(pedir(paciente, "LISTAR_SOLICITUDES_PENDIENTES;a;b").startsWith(DENEGADO));
    }

    @Test
    @DisplayName("CP-CU18-51: al desactivar a un usuario con sesión abierta, su siguiente petición se deniega (RN-09)")
    void desactivarConSesionAbierta() throws IOException {
        String admin = entrar("admin1");
        String medico = entrar("medico1");
        assertPermitida(pedir(medico, "BUSCAR_SOLICITUDES;a;b;c;d"));

        assertTrue(pedir(admin, "CAMBIAR_ESTADO_USUARIO;medico1;false").startsWith("OK;medico1;Médico de ejemplo;MEDICO;false;"));

        assertEquals("ERROR;ACCESO_DENEGADO;SOLICITAR_PRUEBAS", pedir(medico, "BUSCAR_SOLICITUDES;a;b;c;d"));
        assertEquals("ERROR;CUENTA_DESACTIVADA", pedir("INICIAR_SESION;medico1;" + CLAVE));
    }

    @Test
    @DisplayName("CP-CU18-52: revocar un permiso a un rol surte efecto de inmediato en las sesiones abiertas (CA-08)")
    void revocarPermisoTieneEfectoInmediato() throws IOException {
        String admin = entrar("admin1");
        String recepcion = entrar("recepcion1");
        assertPermitida(pedir(recepcion, "BUSCAR_PACIENTE;12345678Z"));

        assertTrue(pedir(admin, "ACTUALIZAR_PERMISOS_ROL;ADMINISTRATIVO;1;GESTIONAR_CITAS").startsWith("OK;ADMINISTRATIVO;1;"));

        assertEquals("ERROR;ACCESO_DENEGADO;GESTIONAR_PACIENTES", pedir(recepcion, "BUSCAR_PACIENTE;12345678Z"));
        assertPermitida(pedir(recepcion, "BUSCAR_CITAS;a;b;c;d"));
    }

    @Test
    @DisplayName("CP-CU18-53: no se puede revocar GESTIONAR_ROLES_PERMISOS al ADMINISTRADOR y este sigue gestionando (RN-08)")
    void permisoProtegidoSeConserva() throws IOException {
        String admin = entrar("admin1");

        assertEquals("ERROR;PERMISO_PROTEGIDO;GESTIONAR_ROLES_PERMISOS",
                pedir(admin, "ACTUALIZAR_PERMISOS_ROL;ADMINISTRADOR;1;CONFIGURAR_PARAMETROS"));

        assertTrue(pedir(admin, "BUSCAR_USUARIOS;;;").startsWith("OK;"));
        assertTrue(pedir(admin, "OBTENER_PERMISOS_ROL;ADMINISTRADOR").contains("GESTIONAR_ROLES_PERMISOS"));
    }

    @Test
    @DisplayName("CP-CU18-83: cambiar el rol de un usuario con sesión abierta cambia sus permisos en la siguiente petición")
    void cambioDeRolConSesionAbierta() throws IOException {
        String admin = entrar("admin1");
        String recepcion = entrar("recepcion1");
        assertPermitida(pedir(recepcion, "BUSCAR_PACIENTE;12345678Z"));

        assertTrue(pedir(admin, "MODIFICAR_USUARIO;recepcion1;Personal de recepción;MEDICO")
                .startsWith("OK;recepcion1;Personal de recepción;MEDICO;true;"));

        assertEquals("ERROR;ACCESO_DENEGADO;GESTIONAR_PACIENTES", pedir(recepcion, "BUSCAR_PACIENTE;12345678Z"));
    }

    @Test
    @DisplayName("CP-CU18-84: el último administrador activo no se desactiva y con otro activo sí se puede (RN-06)")
    void ultimoAdministradorConServidorReal() throws IOException {
        String admin = entrar("admin1");

        assertTrue(pedir(admin, "CAMBIAR_ESTADO_USUARIO;admin2;false").startsWith("OK;admin2;;ADMINISTRADOR;false;"));
        assertEquals("ERROR;ULTIMO_ADMINISTRADOR;activo", pedir(admin, "CAMBIAR_ESTADO_USUARIO;admin1;false"));
        assertTrue(pedir(admin, "CAMBIAR_ESTADO_USUARIO;admin2;true").startsWith("OK;admin2;;ADMINISTRADOR;true;"));
        assertTrue(pedir(admin, "CAMBIAR_ESTADO_USUARIO;admin1;false").startsWith("OK;admin1;Administrador del sistema;ADMINISTRADOR;false;"));
        assertEquals("ERROR;ACCESO_DENEGADO;GESTIONAR_ROLES_PERMISOS", pedir(admin, "BUSCAR_USUARIOS;;;"));
    }

    @Test
    @DisplayName("CP-CU18-85: alta y modificación desde CU18 se ven al buscar; un usuario nuevo no tiene credenciales (RN-11)")
    void altaDesdeCU18() throws IOException {
        String admin = entrar("admin1");

        assertTrue(pedir(admin, "REGISTRAR_USUARIO;nuevo1;Nuevo Usuario;MEDICO").startsWith("OK;nuevo1;Nuevo Usuario;MEDICO;true;"));
        assertEquals("ERROR;USUARIO_DUPLICADO;idUsuario", pedir(admin, "REGISTRAR_USUARIO;NUEVO1;Otro Nombre;PACIENTE"));
        assertTrue(pedir(admin, "BUSCAR_USUARIOS;nuevo;;").startsWith("OK;1;nuevo1;Nuevo Usuario;MEDICO;true;"));
        assertEquals("ERROR;CREDENCIALES_INCORRECTAS", pedir("INICIAR_SESION;nuevo1;" + CLAVE));
    }

    @Test
    @DisplayName("CP-CU18-86: sin sesión no se puede llamar a las operaciones de CU18")
    void sinSesion() throws IOException {
        assertEquals("ERROR;SESION_NO_VALIDA", pedir("BUSCAR_USUARIOS;;;"));
        assertEquals("ERROR;SESION_NO_VALIDA", pedir("ACTUALIZAR_PERMISOS_ROL;MEDICO;0"));
    }
}

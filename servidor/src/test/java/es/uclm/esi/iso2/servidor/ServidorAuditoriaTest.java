package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaDAO;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class ServidorAuditoriaTest {

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    private static FabricaConexiones baseDeDatos() throws Exception {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:servidorauditoria" + CONTADOR.incrementAndGet()
                        + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        try (Connection con = conexiones.abrir();
             Statement st = con.createStatement()) {
            st.executeUpdate(
                    "INSERT INTO usuario (id, nombre_completo, rol, activo) "
                    + "VALUES ('paciente1', 'Paciente de ejemplo', 'PACIENTE', TRUE)");
            st.executeUpdate(
                    "INSERT INTO credencial (id_usuario, hash, sal) "
                    + "VALUES ('paciente1', 'JNz5Ncd3b7HDzECOVWqocO1ijJdizOPAPEF8pXK3LpY=', 'c2FsLWFkbWluMS1DVTIzIQ==')");
        }
        return conexiones;
    }

    private static FiltroAuditoria todos() {
        return new FiltroAuditoria(LocalDate.of(2020, 1, 1), LocalDate.of(2030, 12, 31),
                "", "", "", "", null, TipoAuditoria.ACTIVIDADES);
    }

    @Test
    void elServidorRegistraElInicioFallidoYLaConsultaClinica() throws Exception {
        FabricaConexiones conexiones = baseDeDatos();
        try (Servidor servidor = Servidor.crear(0, conexiones, Path.of("imagenes"), true)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                salida.println("INICIAR_SESION;admin1;mala");
                assertEquals("ERROR;CREDENCIALES_INCORRECTAS", entrada.readLine());

                salida.println("INICIAR_SESION;paciente1;Radio2026!");
                String respuesta = entrada.readLine();
                assertTrue(respuesta.startsWith("OK;"), respuesta);
                String token = Protocolo.descomponer(respuesta).get(1);

                salida.println(ProtocoloAcceso.envolver(token, "CONSULTAR_HISTORIAL;12345678Z;;"));
                assertTrue(entrada.readLine().startsWith("OK;"));
            }
        }

        AuditoriaDAO dao = new AuditoriaDAO(conexiones);
        List<EventoAuditoria> eventos = dao.buscar(todos(), 10, 0);
        assertEquals(2, eventos.size());

        EventoAuditoria consulta = eventos.get(0);
        assertEquals("CONSULTAR_HISTORIAL", consulta.operacion());
        assertEquals("CU03", consulta.modulo());
        assertEquals("12345678Z", consulta.paciente());
        assertEquals("paciente1", consulta.idUsuario());
        assertEquals(Rol.PACIENTE, consulta.rol());
        assertEquals(ResultadoEvento.EXITO, consulta.resultado());
        assertTrue(consulta.accesoClinico());

        EventoAuditoria login = eventos.get(1);
        assertEquals("INICIAR_SESION", login.operacion());
        assertEquals("admin1", login.idUsuario());
        assertEquals(Rol.DESCONOCIDO, login.rol());
        assertEquals(ResultadoEvento.FALLO, login.resultado());
        assertEquals("CREDENCIALES_INCORRECTAS", login.motivo());
    }
}
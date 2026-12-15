package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Prueba de integración de CU23 con el servidor completo: sockets, hash real con las iteraciones
 * de producción y los usuarios de ejemplo de {@code 02_datos.sql} (contraseña {@code Radio2026!}).
 */
class ServidorAccesoTest {

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    private static FabricaConexiones baseDeDatos() {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:servidoracceso" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        return conexiones;
    }

    @Test
    @DisplayName("Por defecto no se exige sesión: INICIAR_SESION funciona y el resto sigue como antes")
    void sinExigirSesion() throws Exception {
        try (Servidor servidor = Servidor.crear(0, baseDeDatos())) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                salida.println("INICIAR_SESION;recepcion1;Radio2026!");
                String respuesta = entrada.readLine();
                assertTrue(respuesta.startsWith("OK;"), respuesta);
                Sesion sesion = ProtocoloAcceso.sesionDesdeCampos(
                        Protocolo.descomponer(respuesta).subList(1, 4));
                assertEquals("recepcion1", sesion.idUsuario());
                assertEquals(Rol.ADMINISTRATIVO, sesion.rol());

                salida.println("INICIAR_SESION;recepcion1;mala");
                assertEquals("ERROR;CREDENCIALES_INCORRECTAS", entrada.readLine());
                salida.println("INICIAR_SESION;baja1;Radio2026!");
                assertEquals("ERROR;CUENTA_DESACTIVADA", entrada.readLine());
                salida.println("LISTAR_TIPOS_PRUEBA_ACTIVOS");
                assertTrue(entrada.readLine().startsWith("OK;"));
            }
        }
    }

    @Test
    @DisplayName("Con exigirSesion: sin sesión se rechaza, con el sobre pasa y tras CERRAR_SESION vuelve a rechazarse")
    void exigiendoSesion() throws Exception {
        try (Servidor servidor = Servidor.crear(0, baseDeDatos(), Path.of("imagenes"), true)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                salida.println("LISTAR_TIPOS_PRUEBA_ACTIVOS");
                assertEquals("ERROR;SESION_NO_VALIDA", entrada.readLine());

                salida.println("INICIAR_SESION;medico1;Radio2026!");
                String respuesta = entrada.readLine();
                assertTrue(respuesta.startsWith("OK;"), respuesta);
                String token = Protocolo.descomponer(respuesta).get(1);

                salida.println(ProtocoloAcceso.envolver(token, "LISTAR_TIPOS_PRUEBA_ACTIVOS"));
                assertTrue(entrada.readLine().startsWith("OK;"));

                salida.println("CERRAR_SESION;" + token);
                assertEquals("OK", entrada.readLine());
                salida.println(ProtocoloAcceso.envolver(token, "LISTAR_TIPOS_PRUEBA_ACTIVOS"));
                assertEquals("ERROR;SESION_NO_VALIDA", entrada.readLine());
            }
        }
    }

    @Test
    @DisplayName("La paciente de ejemplo inicia sesión y usa las consultas de CU01 a CU05")
    void pacienteDeEjemplo() throws Exception {
        try (Servidor servidor = Servidor.crear(0, baseDeDatos(), Path.of("imagenes"), true)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                salida.println("INICIAR_SESION;12345678Z;Radio2026!");
                String respuesta = entrada.readLine();
                assertTrue(respuesta.startsWith("OK;"), respuesta);
                Sesion sesion = ProtocoloAcceso.sesionDesdeCampos(
                        Protocolo.descomponer(respuesta).subList(1, 4));
                assertEquals("12345678Z", sesion.idUsuario());
                assertEquals(Rol.PACIENTE, sesion.rol());

                String[] consultas = {"LISTAR_MIS_CITAS;12345678Z", "CONSULTAR_HISTORIAL;12345678Z;;",
                    "LISTAR_NOTIFICACIONES;12345678Z", "LISTAR_PRUEBAS_VALORABLES;12345678Z",
                    "CONSULTAR_SEGUIMIENTOS_PACIENTE;12345678Z"};
                for (String consulta : consultas) {
                    salida.println(ProtocoloAcceso.envolver(sesion.token(), consulta));
                    String resultado = entrada.readLine();
                    assertTrue(resultado.equals("OK") || resultado.startsWith("OK;"), consulta + " -> " + resultado);
                }
            }
        }
    }
}

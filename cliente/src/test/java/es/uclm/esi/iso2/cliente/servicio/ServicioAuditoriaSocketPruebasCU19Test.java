package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.*;

/** Pruebas cruzadas de CU19 (DEC-052 y DEC-096): respuestas anómalas del servidor. */
class ServicioAuditoriaSocketPruebasCU19Test {

    private static final String EVENTO_DE_13_CAMPOS = "OK;7;2026-12-15T10:00:00;medico1;MEDICO;CREAR_SOLICITUD;"
            + "Creación;CU06;SOLICITUD;1;12345678Z;EXITO;;";

    private ServerSocket servidor;

    @BeforeEach
    void abrir() throws IOException {
        servidor = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
    }

    @AfterEach
    void cerrar() throws IOException {
        servidor.close();
    }

    /** Pide el evento 7 a un servidor que lee la petición y contesta {@code respuesta} (nada si es nula). */
    private CodigoError errorAlObtener(String respuesta) throws InterruptedException {
        Thread hilo = new Thread(() -> atender(respuesta));
        hilo.start();
        ServicioAuditoriaSocket servicio = new ServicioAuditoriaSocket(
                servidor.getInetAddress().getHostAddress(), servidor.getLocalPort());
        ExcepcionServicioAuditoria error =
                assertThrows(ExcepcionServicioAuditoria.class, () -> servicio.obtener(7));
        hilo.join();
        return error.codigo();
    }

    private void atender(String respuesta) {
        try (Socket socket = servidor.accept();
             BufferedReader entrada = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8)) {
            entrada.readLine();
            if (respuesta != null) {
                salida.println(respuesta);
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    @DisplayName("CP-CU19-113: un evento con 13 campos en vez de 14 da RESPUESTA_NO_VALIDA")
    void eventoIncompleto() throws InterruptedException {
        // Ejecutar
        CodigoError codigo = errorAlObtener(EVENTO_DE_13_CAMPOS);
        // Comprobar
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, codigo);
    }

    @Test
    @DisplayName("CP-CU19-114: si el servidor cierra sin responder, da SIN_CONEXION (FA-06)")
    void servidorQueNoResponde() throws InterruptedException {
        // Ejecutar
        CodigoError codigo = errorAlObtener(null);
        // Comprobar
        assertEquals(CodigoError.SIN_CONEXION, codigo);
    }
}

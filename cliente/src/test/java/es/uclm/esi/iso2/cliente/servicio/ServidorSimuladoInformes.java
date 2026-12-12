package es.uclm.esi.iso2.cliente.servicio;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Servidor para las pruebas de CU16: atiende una sola petición, la guarda y responde siempre la
 * misma línea. Así se prueba el cliente sin el servidor real.
 */
public final class ServidorSimuladoInformes implements AutoCloseable {

    private final ServerSocket servidor;
    private volatile String peticion;

    /**
     * @param respuesta línea que se envía, o {@code null} para cerrar la conexión sin responder
     */
    public ServidorSimuladoInformes(String respuesta) throws IOException {
        servidor = new ServerSocket(0);
        Thread hilo = new Thread(() -> atender(respuesta));
        hilo.setDaemon(true);
        hilo.start();
    }

    private void atender(String respuesta) {
        try (Socket socket = servidor.accept();
             BufferedReader entrada = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter salida = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {
            peticion = entrada.readLine();
            if (respuesta != null) {
                salida.println(respuesta);
            }
        } catch (IOException e) {
            // La prueba ha terminado y ha cerrado el servidor
        }
    }

    /** Servicio del cliente conectado a este servidor. */
    public ServicioInformesOperativosSocket servicio() {
        return new ServicioInformesOperativosSocket("localhost", servidor.getLocalPort(), 2000);
    }

    /** Última petición recibida. */
    public String peticion() {
        return peticion;
    }

    /** Servicio del cliente conectado a un puerto en el que no hay ningún servidor. */
    public static ServicioInformesOperativosSocket servicioSinServidor() throws IOException {
        int puerto;
        try (ServerSocket libre = new ServerSocket(0)) {
            puerto = libre.getLocalPort();
        }
        return new ServicioInformesOperativosSocket("localhost", puerto, 2000);
    }

    @Override
    public void close() throws IOException {
        servidor.close();
    }
}

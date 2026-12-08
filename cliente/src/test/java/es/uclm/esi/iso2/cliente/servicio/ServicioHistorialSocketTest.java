package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Prueba el servicio del historial por sockets contra un servidor falso que responde una línea fija. */
class ServicioHistorialSocketTest {

    private static final PruebaHistorial PRUEBA = new PruebaHistorial(1, "Radiografía de tórax",
            LocalDateTime.of(2026, 10, 1, 9, 0), "medico1", true);

    private ServerSocket servidor;
    private final CompletableFuture<String> peticionRecibida = new CompletableFuture<>();

    private ServicioHistorialSocket servicioQueResponde(String respuesta) throws IOException {
        servidor = new ServerSocket(0);
        Thread hilo = new Thread(() -> {
            try (Socket s = servidor.accept()) {
                BufferedReader entrada = new BufferedReader(
                        new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                peticionRecibida.complete(entrada.readLine());
                if (respuesta != null) {
                    PrintWriter salida = new PrintWriter(
                            new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
                    salida.println(respuesta);
                }
            } catch (IOException e) {
                peticionRecibida.completeExceptionally(e);
            }
        });
        hilo.setDaemon(true);
        hilo.start();
        return new ServicioHistorialSocket("localhost", servidor.getLocalPort(), 2000);
    }

    @AfterEach
    void cerrar() throws IOException {
        if (servidor != null) {
            servidor.close();
        }
    }

    private String peticion() throws Exception {
        return peticionRecibida.get(2, TimeUnit.SECONDS);
    }

    @Test
    @DisplayName("consultar envía CONSULTAR_HISTORIAL y lee la lista")
    void consultar() throws Exception {
        ServicioHistorialSocket servicio = servicioQueResponde(ProtocoloHistorial.respuestaHistorial(List.of(PRUEBA)));
        assertEquals(List.of(PRUEBA), servicio.consultar("12345678Z", LocalDate.of(2026, 1, 1), null));
        assertEquals("CONSULTAR_HISTORIAL;12345678Z;2026-01-01;", peticion());
        assertEquals("localhost", servicio.host());
    }

    @Test
    @DisplayName("obtener envía OBTENER_PRUEBA_HISTORIAL y lee el detalle")
    void obtener() throws Exception {
        DetallePruebaHistorial d = new DetallePruebaHistorial(PRUEBA, "obs", "h", "c",
                LocalDateTime.of(2026, 10, 2, 12, 0));
        ServicioHistorialSocket servicio = servicioQueResponde(ProtocoloHistorial.respuestaDetalle(d));
        assertEquals(d, servicio.obtener("12345678Z", 1));
        assertEquals("OBTENER_PRUEBA_HISTORIAL;12345678Z;1", peticion());
    }

    @Test
    @DisplayName("Respuesta ERROR → excepción con código y detalle")
    void error() throws Exception {
        ServicioHistorialSocket servicio = servicioQueResponde("ERROR;CAMPO_NO_VALIDO;dni");
        ExcepcionServicioHistorial e = assertThrows(ExcepcionServicioHistorial.class,
                () -> servicio.consultar("1", null, null));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("dni", e.detalle());
    }

    @Test
    @DisplayName("Respuesta mal formada → RESPUESTA_NO_VALIDA")
    void respuestaMalFormada() throws Exception {
        ServicioHistorialSocket servicio = servicioQueResponde("OK;2;1");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioHistorial.class,
                () -> servicio.consultar("12345678Z", null, null)).codigo());
    }

    @Test
    @DisplayName("Línea sin formato de respuesta → RESPUESTA_NO_VALIDA")
    void lineaRara() throws Exception {
        ServicioHistorialSocket servicio = servicioQueResponde("HOLA");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioHistorial.class,
                () -> servicio.obtener("12345678Z", 1)).codigo());
    }

    @Test
    @DisplayName("El servidor cierra sin responder → SIN_CONEXION")
    void cierraSinResponder() throws Exception {
        ServicioHistorialSocket servicio = servicioQueResponde(null);
        assertEquals(CodigoError.SIN_CONEXION, assertThrows(ExcepcionServicioHistorial.class,
                () -> servicio.consultar("12345678Z", null, null)).codigo());
    }

    @Test
    @DisplayName("Nadie escuchando → SIN_CONEXION")
    void sinServidor() throws Exception {
        int puerto;
        try (ServerSocket libre = new ServerSocket(0)) {
            puerto = libre.getLocalPort();
        }
        ServicioHistorialSocket servicio = new ServicioHistorialSocket("localhost", puerto);
        assertEquals(puerto, servicio.puerto());
        assertEquals(CodigoError.SIN_CONEXION, assertThrows(ExcepcionServicioHistorial.class,
                () -> servicio.consultar("12345678Z", null, null)).codigo());
    }
}

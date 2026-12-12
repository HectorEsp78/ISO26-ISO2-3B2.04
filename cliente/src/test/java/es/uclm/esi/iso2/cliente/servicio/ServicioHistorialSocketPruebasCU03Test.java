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

/**
 * Pruebas cruzadas de CU03 (DEC-052) sobre {@link ServicioHistorialSocket} contra un servidor falso
 * que responde una línea fija. Casos CP-CU03-35, 107, 108 y 109.
 */
class ServicioHistorialSocketPruebasCU03Test {

    private static final PruebaHistorial RX = new PruebaHistorial(1, "Radiografía; tórax",
            LocalDateTime.of(2026, 10, 1, 9, 0), "medico1", true);
    private static final PruebaHistorial ECO = new PruebaHistorial(2, "Ecografía",
            LocalDateTime.of(2026, 11, 15, 10, 30), "medico2", false);

    private ServerSocket servidor;
    private CompletableFuture<String> peticionRecibida;

    private ServicioHistorialSocket servicioQueResponde(String respuesta) throws IOException {
        servidor = new ServerSocket(0);
        peticionRecibida = new CompletableFuture<>();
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

    private static ExcepcionServicioHistorial fallo(Runnable operacion) {
        return assertThrows(ExcepcionServicioHistorial.class, operacion::run);
    }

    @Test
    @DisplayName("CP-CU03-35: consultar y obtener envían la petición exacta y leen la lista y el detalle (con «;» en un texto)")
    void consultarYObtener() throws Exception {
        ServicioHistorialSocket servicio = servicioQueResponde(ProtocoloHistorial.respuestaHistorial(List.of(ECO, RX)));
        assertEquals(List.of(ECO, RX),
                servicio.consultar("12345678Z", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 11, 30)));
        assertEquals("CONSULTAR_HISTORIAL;12345678Z;2026-10-01;2026-11-30", peticion());
        cerrar();

        DetallePruebaHistorial d = new DetallePruebaHistorial(RX, "obs; con punto y coma", "h", "c",
                LocalDateTime.of(2026, 10, 2, 12, 0));
        servicio = servicioQueResponde(ProtocoloHistorial.respuestaDetalle(d));
        assertEquals(d, servicio.obtener("12345678Z", 1));
        assertEquals("OBTENER_PRUEBA_HISTORIAL;12345678Z;1", peticion());
    }

    @Test
    @DisplayName("CP-CU03-107: respuesta ERROR;código;detalle → excepción con código y detalle")
    void respuestaDeError() throws Exception {
        ServicioHistorialSocket servicio = servicioQueResponde("ERROR;CAMPO_NO_VALIDO;hasta");

        ExcepcionServicioHistorial e = fallo(() -> servicio.consultar("12345678Z", null, null));

        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("hasta", e.detalle());
    }

    @Test
    @DisplayName("CP-CU03-108: respuesta con el número de pruebas que no cuadra, y línea sin formato → RESPUESTA_NO_VALIDA")
    void respuestasMalFormadas() throws Exception {
        ServicioHistorialSocket servicio = servicioQueResponde("OK;1;1;RX");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA,
                fallo(() -> servicio.consultar("12345678Z", null, null)).codigo());
        cerrar();

        ServicioHistorialSocket otro = servicioQueResponde("HOLA");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, fallo(() -> otro.obtener("12345678Z", 1)).codigo());
    }

    @Test
    @DisplayName("CP-CU03-109: el servidor cierra sin responder y nadie escuchando → SIN_CONEXION")
    void sinConexion() throws Exception {
        ServicioHistorialSocket servicio = servicioQueResponde(null);
        assertEquals(CodigoError.SIN_CONEXION, fallo(() -> servicio.consultar("12345678Z", null, null)).codigo());
        cerrar();

        int puerto;
        try (ServerSocket libre = new ServerSocket(0)) {
            puerto = libre.getLocalPort();
        }
        ServicioHistorialSocket nadie = new ServicioHistorialSocket("localhost", puerto, 500);
        assertEquals(CodigoError.SIN_CONEXION, fallo(() -> nadie.obtener("12345678Z", 1)).codigo());
    }
}

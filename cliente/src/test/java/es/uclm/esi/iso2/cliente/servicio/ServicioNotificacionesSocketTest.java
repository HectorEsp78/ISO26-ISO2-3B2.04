package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloNotificaciones;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Prueba el servicio de notificaciones por sockets contra un servidor falso que responde una línea
 * fija, en un puerto efímero (CP-CU02-nn).
 */
class ServicioNotificacionesSocketTest {

    private static final Notificacion NOTIFICACION = new Notificacion(4, "12345678Z",
            TipoNotificacion.PREPARACION_PRUEBA, 20, "Preparación de tu prueba", "Acude en ayunas; sin\nobjetos",
            EstadoNotificacion.ENVIADA, 1, LocalDateTime.of(2026, 12, 7, 9, 0), LocalDateTime.of(2026, 12, 7, 9, 1),
            null);

    private ServerSocket servidor;
    private final CompletableFuture<String> peticionRecibida = new CompletableFuture<>();

    private ServicioNotificacionesSocket servicioQueResponde(String respuesta) throws IOException {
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
        return new ServicioNotificacionesSocket("localhost", servidor.getLocalPort(), 2000);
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
    @DisplayName("CP-CU02-96: listar envía LISTAR_NOTIFICACIONES y lee la lista (CA-11)")
    void listar() throws Exception {
        ServicioNotificacionesSocket servicio = servicioQueResponde(
                ProtocoloNotificaciones.respuestaListado(List.of(NOTIFICACION)));

        assertEquals(List.of(NOTIFICACION), servicio.listar("12345678Z"));
        assertEquals("LISTAR_NOTIFICACIONES;12345678Z", peticion());
        assertEquals("localhost", servicio.host());
    }

    @Test
    @DisplayName("CP-CU02-97: abrir envía ABRIR_NOTIFICACION y lee la notificación, con ; y saltos de línea en el texto")
    void abrir() throws Exception {
        ServicioNotificacionesSocket servicio = servicioQueResponde(
                ProtocoloNotificaciones.respuestaNotificacion(NOTIFICACION));

        assertEquals(NOTIFICACION, servicio.abrir("12345678Z", 4));
        assertEquals("ABRIR_NOTIFICACION;12345678Z;4", peticion());
    }

    @Test
    @DisplayName("CP-CU02-98: respuesta ERROR → excepción con código y detalle")
    void error() throws Exception {
        ServicioNotificacionesSocket servicio = servicioQueResponde("ERROR;NOTIFICACION_NO_ENCONTRADA");

        ExcepcionNotificaciones e = assertThrows(ExcepcionNotificaciones.class, () -> servicio.abrir("12345678Z", 9));
        assertEquals(CodigoError.NOTIFICACION_NO_ENCONTRADA, e.codigo());

        ServicioNotificacionesSocket otro = servicioQueResponde("ERROR;CAMPO_OBLIGATORIO;dni");
        ExcepcionNotificaciones campo = assertThrows(ExcepcionNotificaciones.class, () -> otro.listar(""));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, campo.codigo());
        assertEquals("dni", campo.detalle());
    }

    @Test
    @DisplayName("CP-CU02-99: respuesta mal formada o línea sin formato → RESPUESTA_NO_VALIDA")
    void respuestaMalFormada() throws Exception {
        ServicioNotificacionesSocket servicio = servicioQueResponde("OK;1;2");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA,
                assertThrows(ExcepcionNotificaciones.class, () -> servicio.listar("12345678Z")).codigo());
        servidor.close();

        ServicioNotificacionesSocket rara = servicioQueResponde("HOLA");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA,
                assertThrows(ExcepcionNotificaciones.class, () -> rara.abrir("12345678Z", 1)).codigo());
    }

    @Test
    @DisplayName("CP-CU02-100: el servidor cierra sin responder o nadie escucha → SIN_CONEXION (FA-09)")
    void sinConexion() throws Exception {
        ServicioNotificacionesSocket cierra = servicioQueResponde(null);
        assertEquals(CodigoError.SIN_CONEXION,
                assertThrows(ExcepcionNotificaciones.class, () -> cierra.listar("12345678Z")).codigo());
        servidor.close();

        int puerto;
        try (ServerSocket libre = new ServerSocket(0)) {
            puerto = libre.getLocalPort();
        }
        ServicioNotificacionesSocket nadie = new ServicioNotificacionesSocket("localhost", puerto);
        assertEquals(puerto, nadie.puerto());
        assertEquals(CodigoError.SIN_CONEXION,
                assertThrows(ExcepcionNotificaciones.class, () -> nadie.abrir("12345678Z", 1)).codigo());
    }
}

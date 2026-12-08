package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOperaciones;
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
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Prueba el servicio de operaciones en curso por sockets contra un servidor falso que responde una
 * línea fija, en un puerto efímero (CP-CU22-nn).
 */
class ServicioOperacionesSocketTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 10, 10, 0);
    private static final OperacionEnCurso OPERACION = new OperacionEnCurso(4, "recepcion1",
            TipoOperacion.REPROGRAMAR_CITAS, Map.of("citas", "15,2,2026-12-10T09:30,20\n16,,,30"),
            EstadoOperacion.EN_CURSO, "", T, T, T.plusHours(24));

    private ServerSocket servidor;
    private final CompletableFuture<String> peticionRecibida = new CompletableFuture<>();

    private ServicioOperacionesSocket servicioQueResponde(String respuesta) throws IOException {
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
        return new ServicioOperacionesSocket("localhost", servidor.getLocalPort(), 2000);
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
    @DisplayName("CP-CU22-79: guardar envía GUARDAR_OPERACION con los datos y lee la operación")
    void guardar() throws Exception {
        ServicioOperacionesSocket servicio = servicioQueResponde(ProtocoloOperaciones.respuestaOk(OPERACION));

        assertEquals(OPERACION, servicio.guardar("recepcion1", null, TipoOperacion.REPROGRAMAR_CITAS, OPERACION.datos()));
        assertEquals(ProtocoloOperaciones.peticionGuardar("recepcion1", null, TipoOperacion.REPROGRAMAR_CITAS,
                OPERACION.datos()), peticion());
    }

    @Test
    @DisplayName("CP-CU22-80: recuperar, confirmar y descartar envían su operación con el usuario y el id")
    void restoDeOperaciones() throws Exception {
        ServicioOperacionesSocket recuperar = servicioQueResponde(ProtocoloOperaciones.respuestaOk(OPERACION));
        assertEquals(OPERACION, recuperar.recuperar("recepcion1", 4));
        assertEquals("RECUPERAR_OPERACION;recepcion1;4", peticion());
        servidor.close();
        ServicioOperacionesSocket confirmar = servicioQueResponde(ProtocoloOperaciones.respuestaOk(OPERACION));
        assertEquals(OPERACION, confirmar.confirmar("recepcion1", 4));
    }

    @Test
    @DisplayName("CP-CU22-81: listar envía LISTAR_OPERACIONES (tipo vacío = todos) y lee la lista")
    void listar() throws Exception {
        ResumenOperacion r = OPERACION.resumen();
        ServicioOperacionesSocket servicio = servicioQueResponde(ProtocoloOperaciones.respuestaLista(List.of(r)));

        assertEquals(List.of(r), servicio.listar("recepcion1", null));
        assertEquals("LISTAR_OPERACIONES;recepcion1;", peticion());
        assertEquals("localhost", servicio.host());
    }

    @Test
    @DisplayName("CP-CU22-82: respuesta ERROR → excepción con código y detalle (también con línea de lote)")
    void error() throws Exception {
        ServicioOperacionesSocket servicio = servicioQueResponde("ERROR;SOLAPE_RECURSO;citas:2");

        ExcepcionServicioOperaciones e = assertThrows(ExcepcionServicioOperaciones.class,
                () -> servicio.confirmar("recepcion1", 4));

        assertEquals(CodigoError.SOLAPE_RECURSO, e.codigo());
        assertEquals("citas:2", e.detalle());
    }

    @Test
    @DisplayName("CP-CU22-83: respuesta mal formada o línea sin formato → RESPUESTA_NO_VALIDA")
    void respuestaMalFormada() throws Exception {
        ServicioOperacionesSocket servicio = servicioQueResponde("OK;1;2");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA,
                assertThrows(ExcepcionServicioOperaciones.class, () -> servicio.recuperar("recepcion1", 4)).codigo());
        servidor.close();

        ServicioOperacionesSocket rara = servicioQueResponde("HOLA");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA,
                assertThrows(ExcepcionServicioOperaciones.class, () -> rara.listar("recepcion1", null)).codigo());
    }

    @Test
    @DisplayName("CP-CU22-84: el servidor cierra sin responder o nadie escucha → SIN_CONEXION")
    void sinConexion() throws Exception {
        ServicioOperacionesSocket cierra = servicioQueResponde(null);
        assertEquals(CodigoError.SIN_CONEXION,
                assertThrows(ExcepcionServicioOperaciones.class, () -> cierra.descartar("recepcion1", 4)).codigo());
        servidor.close();

        int puerto;
        try (ServerSocket libre = new ServerSocket(0)) {
            puerto = libre.getLocalPort();
        }
        ServicioOperacionesSocket nadie = new ServicioOperacionesSocket("localhost", puerto);
        assertEquals(puerto, nadie.puerto());
        assertEquals(CodigoError.SIN_CONEXION,
                assertThrows(ExcepcionServicioOperaciones.class, () -> nadie.recuperar("recepcion1", 4)).codigo());
    }
}

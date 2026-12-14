package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOpinion;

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

/** Prueba el servicio de incidencias y encuestas por sockets contra un servidor falso que responde una línea fija. */
class ServicioOpinionSocketTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 1, 10, 15, 30);
    private static final PruebaValorable PRUEBA = new PruebaValorable(1, "Radiografía de tórax",
            LocalDateTime.of(2026, 10, 1, 9, 0), false);

    private ServerSocket servidor;
    private final CompletableFuture<String> peticionRecibida = new CompletableFuture<>();

    private ServicioOpinionSocket servicioQueResponde(String respuesta) throws IOException {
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
        return new ServicioOpinionSocket("localhost", servidor.getLocalPort(), 2000);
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
    @DisplayName("pruebasValorables envía LISTAR_PRUEBAS_VALORABLES y lee la lista")
    void listar() throws Exception {
        ServicioOpinionSocket servicio = servicioQueResponde(ProtocoloOpinion.respuestaPruebas(List.of(PRUEBA)));
        assertEquals(List.of(PRUEBA), servicio.pruebasValorables("12345678Z"));
        assertEquals("LISTAR_PRUEBAS_VALORABLES;12345678Z", peticion());
        assertEquals("localhost", servicio.host());
    }

    @Test
    @DisplayName("registrarIncidencia envía REGISTRAR_INCIDENCIA y lee la incidencia")
    void incidencia() throws Exception {
        IncidenciaPaciente i = new IncidenciaPaciente(3, CategoriaIncidencia.ESPERA, 1L, "Mucha espera", FECHA);
        ServicioOpinionSocket servicio = servicioQueResponde(ProtocoloOpinion.respuestaIncidencia(i));
        assertEquals(i, servicio.registrarIncidencia("12345678Z", CategoriaIncidencia.ESPERA, 1L, "Mucha espera"));
        assertEquals("REGISTRAR_INCIDENCIA;12345678Z;ESPERA;1;Mucha espera", peticion());
    }

    @Test
    @DisplayName("registrarEncuesta envía REGISTRAR_ENCUESTA y lee la encuesta")
    void encuesta() throws Exception {
        EncuestaSatisfaccion e = new EncuestaSatisfaccion(4, 1, 5, 4, 3, "Bien", FECHA);
        ServicioOpinionSocket servicio = servicioQueResponde(ProtocoloOpinion.respuestaEncuesta(e));
        assertEquals(e, servicio.registrarEncuesta("12345678Z", 1, 5, 4, 3, "Bien"));
        assertEquals("REGISTRAR_ENCUESTA;12345678Z;1;5;4;3;Bien", peticion());
    }

    @Test
    @DisplayName("Respuesta ERROR → excepción con código y detalle")
    void error() throws Exception {
        ServicioOpinionSocket servicio = servicioQueResponde("ERROR;CAMPO_NO_VALIDO;dni");
        ExcepcionServicioOpinion e = assertThrows(ExcepcionServicioOpinion.class,
                () -> servicio.pruebasValorables("1"));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("dni", e.detalle());
    }

    @Test
    @DisplayName("ERROR;ENCUESTA_YA_EXISTE → excepción con ese código")
    void encuestaDuplicada() throws Exception {
        ServicioOpinionSocket servicio = servicioQueResponde("ERROR;ENCUESTA_YA_EXISTE");
        assertEquals(CodigoError.ENCUESTA_YA_EXISTE, assertThrows(ExcepcionServicioOpinion.class,
                () -> servicio.registrarEncuesta("12345678Z", 1, 3, 3, 3, "")).codigo());
    }

    @Test
    @DisplayName("Respuesta mal formada → RESPUESTA_NO_VALIDA")
    void respuestaMalFormada() throws Exception {
        ServicioOpinionSocket servicio = servicioQueResponde("OK;2;1");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioOpinion.class,
                () -> servicio.pruebasValorables("12345678Z")).codigo());
    }

    @Test
    @DisplayName("Línea sin formato de respuesta → RESPUESTA_NO_VALIDA")
    void lineaRara() throws Exception {
        ServicioOpinionSocket servicio = servicioQueResponde("HOLA");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioOpinion.class,
                () -> servicio.registrarIncidencia("12345678Z", CategoriaIncidencia.OTRA, null, "Algo")).codigo());
    }

    @Test
    @DisplayName("El servidor cierra sin responder → SIN_CONEXION")
    void cierraSinResponder() throws Exception {
        ServicioOpinionSocket servicio = servicioQueResponde(null);
        assertEquals(CodigoError.SIN_CONEXION, assertThrows(ExcepcionServicioOpinion.class,
                () -> servicio.pruebasValorables("12345678Z")).codigo());
    }

    @Test
    @DisplayName("Nadie escuchando → SIN_CONEXION")
    void sinServidor() throws Exception {
        int puerto;
        try (ServerSocket libre = new ServerSocket(0)) {
            puerto = libre.getLocalPort();
        }
        ServicioOpinionSocket servicio = new ServicioOpinionSocket("localhost", puerto);
        assertEquals(puerto, servicio.puerto());
        assertEquals(CodigoError.SIN_CONEXION, assertThrows(ExcepcionServicioOpinion.class,
                () -> servicio.pruebasValorables("12345678Z")).codigo());
    }
}

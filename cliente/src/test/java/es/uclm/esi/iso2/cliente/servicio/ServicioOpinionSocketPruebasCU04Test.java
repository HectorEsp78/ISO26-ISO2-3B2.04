package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU04 (DEC-052), casos CP-CU04-55 y CP-CU04-56: fallos de red del cliente. */
class ServicioOpinionSocketPruebasCU04Test {

    @Test
    @DisplayName("CP-CU04-55: servidor apagado (puerto cerrado) → SIN_CONEXION")
    void cp55ServidorApagado() throws IOException {
        int puerto;
        try (ServerSocket libre = new ServerSocket(0)) {
            puerto = libre.getLocalPort();
        }
        ServicioOpinionSocket servicio = new ServicioOpinionSocket("localhost", puerto, 1000);

        ExcepcionServicioOpinion e = assertThrows(ExcepcionServicioOpinion.class,
                () -> servicio.pruebasValorables("12345678Z"));

        assertEquals(CodigoError.SIN_CONEXION, e.codigo());
    }

    @ParameterizedTest(name = "CP-CU04-56: respuesta «{0}» → RESPUESTA_NO_VALIDA")
    @ValueSource(strings = {"basura\\", "OK;abc"})
    @DisplayName("CP-CU04-56: respuesta que no se entiende → RESPUESTA_NO_VALIDA")
    void cp56RespuestaNoValida(String respuesta) throws Exception {
        try (ServerSocket servidor = new ServerSocket(0)) {
            Thread hilo = new Thread(() -> {
                try (Socket s = servidor.accept()) {
                    new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8)).readLine();
                    new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)
                            .println(respuesta);
                } catch (IOException e) {
                    // el test fallará por la aserción
                }
            });
            hilo.setDaemon(true);
            hilo.start();
            ServicioOpinionSocket servicio = new ServicioOpinionSocket("localhost", servidor.getLocalPort(), 2000);

            ExcepcionServicioOpinion e = assertThrows(ExcepcionServicioOpinion.class,
                    () -> servicio.pruebasValorables("12345678Z"));

            assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
        }
    }
}

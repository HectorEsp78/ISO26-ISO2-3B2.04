package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Casos SS-01 a SS-11 del plan de pruebas del CU12 (docs/pruebas/CU12).
 * Un servidor falso en un puerto libre lee una línea y responde lo que pida cada caso.
 */
class ServicioPacientesSocketTest {

    /** Tiempo de espera corto para que los casos sin respuesta no tarden. */
    private static final int ESPERA_MS = 500;

    private ServerSocket servidorFalso;
    private Thread hilo;
    /** Petición que ha recibido el servidor falso. */
    private volatile String peticionRecibida;
    private ServicioPacientesSocket servicio;

    @BeforeEach
    void setUp() throws IOException {
        servidorFalso = new ServerSocket(0);
        servicio = new ServicioPacientesSocket("localhost", servidorFalso.getLocalPort(), ESPERA_MS);
    }

    @AfterEach
    void tearDown() throws IOException, InterruptedException {
        servidorFalso.close();
        if (hilo != null) {
            hilo.join(2000);
        }
    }

    private static Paciente p0() {
        return new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "611222333", "maria.perez@example.com", "C/ Toledo 3, Ciudad Real",
                EstadoPaciente.ACTIVO);
    }

    /**
     * Atiende una conexión: lee la petición y responde con la línea indicada. Si la respuesta es
     * {@code null} cierra sin responder; si {@code esperarMs} es mayor que 0, espera antes de cerrar.
     */
    private void responderUnaVez(String respuesta, int esperarMs) {
        hilo = new Thread(() -> {
            try (Socket cliente = servidorFalso.accept();
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(cliente.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter salida = new PrintWriter(
                         new OutputStreamWriter(cliente.getOutputStream(), StandardCharsets.UTF_8), true)) {
                peticionRecibida = entrada.readLine();
                if (esperarMs > 0) {
                    Thread.sleep(esperarMs);
                }
                if (respuesta != null) {
                    salida.println(respuesta);
                }
            } catch (IOException | InterruptedException e) {
                // el test comprueba lo que recibe el cliente
            }
        });
        hilo.start();
    }

    @Test
    @DisplayName("SS-01 · Si el servidor responde OK con un paciente, buscar lo devuelve")
    void buscarRespuestaCorrecta() {
        // Preparar
        responderUnaVez(Protocolo.respuestaOk(p0()), 0);
        // Ejecutar
        Paciente encontrado = servicio.buscar("12345678Z");
        // Comprobar
        assertAll(
                () -> assertEquals(p0(), encontrado),
                () -> assertEquals(Protocolo.peticionBuscar("12345678Z"), peticionRecibida));
    }

    @Test
    @DisplayName("SS-02 · Si el servidor responde ERROR;DNI_DUPLICADO se lanza esa excepción")
    void respuestaDeError() {
        // Preparar
        responderUnaVez("ERROR;DNI_DUPLICADO", 0);
        // Ejecutar
        ExcepcionServicio e = assertThrows(ExcepcionServicio.class, () -> servicio.alta(p0()));
        // Comprobar
        assertEquals(CodigoError.DNI_DUPLICADO, e.codigo());
    }

    @Test
    @DisplayName("SS-03 · Una respuesta que no sigue el protocolo: RESPUESTA_NO_VALIDA")
    void respuestaNoValida() {
        // Preparar
        responderUnaVez("HOLA", 0);
        // Ejecutar
        ExcepcionServicio e = assertThrows(ExcepcionServicio.class, () -> servicio.buscar("12345678Z"));
        // Comprobar
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
    }

    @Test
    @DisplayName("SS-09 · Una respuesta OK con un número de campos incorrecto: RESPUESTA_NO_VALIDA")
    void respuestaOkIncompleta() {
        // Preparar
        responderUnaVez("OK;a;b", 0);
        // Ejecutar
        ExcepcionServicio e = assertThrows(ExcepcionServicio.class, () -> servicio.buscar("12345678Z"));
        // Comprobar
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
    }

    @Test
    @DisplayName("SS-04 · comprobar con la respuesta OK;BAJA devuelve BAJA")
    void comprobarDeBaja() {
        // Preparar
        responderUnaVez("OK;BAJA", 0);
        // Ejecutar
        EstadoPaciente estado = servicio.comprobar("12345678Z");
        // Comprobar
        assertEquals(EstadoPaciente.BAJA, estado);
    }

    @Test
    @DisplayName("SS-10 · comprobar con un estado que no existe: RESPUESTA_NO_VALIDA")
    void comprobarEstadoNoValido() {
        // Preparar
        responderUnaVez("OK;OTRO", 0);
        // Ejecutar
        ExcepcionServicio e = assertThrows(ExcepcionServicio.class, () -> servicio.comprobar("12345678Z"));
        // Comprobar
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
    }

    @Test
    @DisplayName("SS-05 · Si no hay nadie escuchando en el puerto: SIN_CONEXION")
    void puertoSinServidor() throws IOException {
        // Preparar
        int puertoLibre = servidorFalso.getLocalPort();
        servidorFalso.close();
        ServicioPacientesSocket sinServidor = new ServicioPacientesSocket("localhost", puertoLibre, ESPERA_MS);
        // Ejecutar
        ExcepcionServicio e = assertThrows(ExcepcionServicio.class, () -> sinServidor.buscar("12345678Z"));
        // Comprobar
        assertEquals(CodigoError.SIN_CONEXION, e.codigo());
    }

    @Test
    @DisplayName("SS-06 · Si el servidor cierra sin responder: SIN_CONEXION")
    void cierraSinResponder() {
        // Preparar
        responderUnaVez(null, 0);
        // Ejecutar
        ExcepcionServicio e = assertThrows(ExcepcionServicio.class, () -> servicio.buscar("12345678Z"));
        // Comprobar
        assertEquals(CodigoError.SIN_CONEXION, e.codigo());
    }

    @Test
    @DisplayName("SS-11 · Si el servidor no responde a tiempo: SIN_CONEXION")
    void noRespondeATiempo() {
        // Preparar
        responderUnaVez(Protocolo.respuestaOk(p0()), ESPERA_MS * 3);
        // Ejecutar
        ExcepcionServicio e = assertThrows(ExcepcionServicio.class, () -> servicio.buscar("12345678Z"));
        // Comprobar
        assertEquals(CodigoError.SIN_CONEXION, e.codigo());
    }

    @Test
    @DisplayName("SS-07 · El alta envía exactamente la petición del protocolo")
    void altaEnviaLaPeticionDelProtocolo() {
        // Preparar
        responderUnaVez(Protocolo.respuestaOk(p0()), 0);
        // Ejecutar
        Paciente resultado = servicio.alta(p0());
        // Comprobar
        assertAll(
                () -> assertEquals(Protocolo.peticionAlta(p0()), peticionRecibida),
                () -> assertEquals(p0(), resultado));
    }

    @Test
    @DisplayName("SS-08 · Modificar y dar de baja envían su petición y devuelven el paciente")
    void modificarYBaja() throws InterruptedException {
        // Preparar
        Paciente deBaja = p0().conEstado(EstadoPaciente.BAJA);
        responderUnaVez(Protocolo.respuestaOk(p0()), 0);
        // Ejecutar
        Paciente modificado = servicio.modificar(p0());
        String peticionModificar = peticionRecibida;
        hilo.join(2000);
        responderUnaVez(Protocolo.respuestaOk(deBaja), 0);
        Paciente baja = servicio.baja("12345678Z");
        // Comprobar
        assertAll(
                () -> assertEquals(Protocolo.peticionModificar(p0()), peticionModificar),
                () -> assertEquals(p0(), modificado),
                () -> assertEquals(Protocolo.peticionBaja("12345678Z"), peticionRecibida),
                () -> assertEquals(deBaja, baja));
    }
}

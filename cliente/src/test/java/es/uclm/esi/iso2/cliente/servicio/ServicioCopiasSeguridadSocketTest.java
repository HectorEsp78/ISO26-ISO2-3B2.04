package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;
import es.uclm.esi.iso2.comun.dominio.MotivoFalloCopia;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCopiasSeguridad;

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

import org.junit.jupiter.api.*;

/** Prueba el servicio de copias de seguridad (CU24) por sockets contra un servidor falso que responde una línea fija. */
class ServicioCopiasSeguridadSocketTest {

    private static final CopiaSeguridad COPIA = new CopiaSeguridad("copia_radiodiagnostico_20261214_235800.sql",
            LocalDateTime.of(2026, 12, 14, 23, 58, 0), 1_288_490);
    private static final CopiaSeguridad ANTERIOR = new CopiaSeguridad("copia_radiodiagnostico_20261210_093015.sql",
            LocalDateTime.of(2026, 12, 10, 9, 30, 15), 1_003_930);

    private ServerSocket servidor;
    private CompletableFuture<String> peticionRecibida;

    /** Servidor falso que lee una petición y responde {@code respuesta} (o cierra sin responder si es nula). */
    private ServicioCopiasSeguridadSocket servicioQueResponde(String respuesta) throws IOException {
        peticionRecibida = new CompletableFuture<>();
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
        return new ServicioCopiasSeguridadSocket("localhost", servidor.getLocalPort(), 2000, 2000);
    }

    @AfterEach
    void cerrar() throws IOException {
        SesionCliente.cerrar();
        if (servidor != null) {
            servidor.close();
        }
    }

    private String peticion() throws Exception {
        return peticionRecibida.get(2, TimeUnit.SECONDS);
    }

    @Test
    @DisplayName("CP-CU24-39: crear y listar leen los datos del servidor; con sesión, la petición va en el sobre")
    void crearYListar() throws Exception {
        // Ejecutar: sin sesión
        ServicioCopiasSeguridadSocket servicio = servicioQueResponde(ProtocoloCopiasSeguridad.respuestaCopia(COPIA));
        CopiaSeguridad creada = servicio.crearCopia();
        String peticionCrear = peticion();
        cerrar();
        // Ejecutar: con la sesión del administrador
        SesionCliente.abrir(new Sesion("tok", "admin1", Rol.ADMINISTRADOR));
        List<CopiaSeguridad> lista = servicioQueResponde(ProtocoloCopiasSeguridad.respuestaLista(List.of(COPIA, ANTERIOR)))
                .copias();
        String peticionListar = peticion();

        // Comprobar
        assertEquals(COPIA, creada);
        assertEquals("CREAR_COPIA_SEGURIDAD", peticionCrear);
        assertEquals(List.of(COPIA, ANTERIOR), lista);
        assertEquals("SESION;tok;LISTAR_COPIAS_SEGURIDAD", peticionListar);
        assertEquals("localhost", servicio.host());
    }

    @Test
    @DisplayName("CP-CU24-40: ERROR;COPIA_FALLIDA;VOLCADO_FALLIDO → excepción con el código y el motivo")
    void copiaFallida() throws Exception {
        // Preparar
        ServicioCopiasSeguridadSocket servicio = servicioQueResponde("ERROR;COPIA_FALLIDA;VOLCADO_FALLIDO");

        // Ejecutar
        ExcepcionServicioCopiasSeguridad e = assertThrows(ExcepcionServicioCopiasSeguridad.class, servicio::crearCopia);

        // Comprobar
        assertEquals(CodigoError.COPIA_FALLIDA, e.codigo());
        assertEquals(MotivoFalloCopia.VOLCADO_FALLIDO, e.motivo());
    }

    @Test
    @DisplayName("CP-CU24-59: ERROR;COPIA_EN_CURSO → excepción sin motivo")
    void copiaEnCurso() throws Exception {
        // Preparar
        ServicioCopiasSeguridadSocket servicio = servicioQueResponde("ERROR;COPIA_EN_CURSO");

        // Ejecutar
        ExcepcionServicioCopiasSeguridad e = assertThrows(ExcepcionServicioCopiasSeguridad.class, servicio::crearCopia);

        // Comprobar
        assertEquals(CodigoError.COPIA_EN_CURSO, e.codigo());
        assertNull(e.motivo());
    }

    @Test
    @DisplayName("CP-CU24-41: servidor apagado o que cierra sin responder → SIN_CONEXION; respuesta mal formada → RESPUESTA_NO_VALIDA")
    void sinConexionYRespuestaNoValida() throws Exception {
        // Preparar: un puerto libre en el que no escucha nadie
        ServerSocket libre = new ServerSocket(0);
        int puerto = libre.getLocalPort();
        libre.close();
        ServicioCopiasSeguridadSocket apagado = new ServicioCopiasSeguridadSocket("localhost", puerto, 500, 500);

        // Ejecutar y comprobar
        assertEquals(CodigoError.SIN_CONEXION,
                assertThrows(ExcepcionServicioCopiasSeguridad.class, apagado::copias).codigo());
        assertEquals(puerto, apagado.puerto());
        assertEquals(CodigoError.SIN_CONEXION, assertThrows(ExcepcionServicioCopiasSeguridad.class,
                servicioQueResponde(null)::crearCopia).codigo());
        cerrar();
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioCopiasSeguridad.class,
                servicioQueResponde("OK;2;solo-un-campo")::copias).codigo());
        cerrar();
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioCopiasSeguridad.class,
                servicioQueResponde("HOLA")::crearCopia).codigo());
    }

    @Test
    @DisplayName("CP-CU24-60: el servidor no responde a tiempo → SIN_CONEXION; crear espera 11 minutos y listar 5 segundos")
    void tiempoDeEspera() throws Exception {
        // Preparar: un servidor que acepta la conexión y no responde nunca
        servidor = new ServerSocket(0);
        ServicioCopiasSeguridadSocket servicio = new ServicioCopiasSeguridadSocket("localhost", servidor.getLocalPort(),
                300, 300);

        // Ejecutar
        ExcepcionServicioCopiasSeguridad e = assertThrows(ExcepcionServicioCopiasSeguridad.class, servicio::copias);

        // Comprobar
        assertEquals(CodigoError.SIN_CONEXION, e.codigo());
        assertEquals(11 * 60 * 1000, ServicioCopiasSeguridadSocket.TIEMPO_ESPERA_CREAR_MS);
        assertEquals(5000, ServicioCopiasSeguridadSocket.TIEMPO_ESPERA_MS);
    }
}

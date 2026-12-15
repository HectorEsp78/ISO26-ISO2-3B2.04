package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Pruebas cruzadas de caja negra para {@link FabricaServicioAcceso} y {@link ServicioAccesoSocket} (CU23).
 */
class ServicioAccesoSocketYFabricaPruebasCU23Test {

    @Test
    @DisplayName("CP-CU23-14: FabricaServicioAcceso crea modo memoria y socket con puertos límite 1 y 65535")
    void fabricaModosYPuertosValidos() {
        assertInstanceOf(ServicioAccesoEnMemoria.class,
                FabricaServicioAcceso.crear(Map.of(FabricaServicio.PROPIEDAD_MODO, "memoria")::get));

        ServicioAcceso s1 = FabricaServicioAcceso.crear(Map.of(
                FabricaServicio.PROPIEDAD_MODO, "socket",
                FabricaServicio.PROPIEDAD_HOST, "127.0.0.1",
                FabricaServicio.PROPIEDAD_PUERTO, "1")::get);
        ServicioAccesoSocket sock1 = assertInstanceOf(ServicioAccesoSocket.class, s1);
        assertEquals("127.0.0.1", sock1.host());
        assertEquals(1, sock1.puerto());

        ServicioAcceso s2 = FabricaServicioAcceso.crear(Map.of(
                FabricaServicio.PROPIEDAD_MODO, "socket",
                FabricaServicio.PROPIEDAD_PUERTO, "65535")::get);
        ServicioAccesoSocket sock2 = assertInstanceOf(ServicioAccesoSocket.class, s2);
        assertEquals(65535, sock2.puerto());
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("propiedadesInvalidas")
    @DisplayName("CP-CU23-34: FabricaServicioAcceso rechaza modo desconocido y puertos inválidos")
    void fabricaPropiedadesInvalidas(String idCaso, String descripcion, Map<String, String> props) {
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioAcceso.crear(props::get));
    }

    private static Stream<Arguments> propiedadesInvalidas() {
        return Stream.of(
                Arguments.of("CP-CU23-34a", "modo desconocido", Map.of(FabricaServicio.PROPIEDAD_MODO, "ftp")),
                Arguments.of("CP-CU23-34b", "puerto no numérico", Map.of(FabricaServicio.PROPIEDAD_PUERTO, "abc")),
                Arguments.of("CP-CU23-34c", "puerto 0 (mín-1)", Map.of(FabricaServicio.PROPIEDAD_PUERTO, "0")),
                Arguments.of("CP-CU23-34d", "puerto 65536 (máx+1)", Map.of(FabricaServicio.PROPIEDAD_PUERTO, "65536")));
    }

    @Test
    @DisplayName("CP-CU23-15: ServicioAccesoSocket procesa respuestas OK de iniciarSesion y cerrarSesion")
    void socketIniciarYCerrarOk() throws Exception {
        try (ServerSocket ss = new ServerSocket(0)) {
            int puerto = ss.getLocalPort();
            Thread servidor = new Thread(() -> {
                responderUnaLinea(ss, "OK;tok-99;admin1;ADMINISTRADOR");
                responderUnaLinea(ss, "OK");
            });
            servidor.start();

            ServicioAccesoSocket cliente = new ServicioAccesoSocket("localhost", puerto, 2000);
            Sesion sesion = cliente.iniciarSesion(new DatosAcceso("admin1", "Radio2026!"));
            assertEquals(new Sesion("tok-99", "admin1", Rol.ADMINISTRADOR), sesion);
            cliente.cerrarSesion("tok-99");
            servidor.join(2000);
        }
    }

    @Test
    @DisplayName("CP-CU23-35: ServicioAccesoSocket traduce SIN_CONEXION, RESPUESTA_NO_VALIDA y errores de negocio")
    void socketErroresRedYProtocolo() throws Exception {
        // Puerto cerrado -> SIN_CONEXION
        int puertoCerrado;
        try (ServerSocket ss = new ServerSocket(0)) {
            puertoCerrado = ss.getLocalPort();
        }
        ServicioAccesoSocket clienteCerrado = new ServicioAccesoSocket("localhost", puertoCerrado, 500);
        ExcepcionServicioAcceso sinRed = assertThrows(ExcepcionServicioAcceso.class,
                () -> clienteCerrado.iniciarSesion(new DatosAcceso("admin1", "Radio2026!")));
        assertEquals(CodigoError.SIN_CONEXION, sinRed.codigo());

        // Respuesta mal formada y error de negocio con detalle
        try (ServerSocket ss = new ServerSocket(0)) {
            int puerto = ss.getLocalPort();
            Thread servidor = new Thread(() -> {
                responderUnaLinea(ss, "BASURA");
                responderUnaLinea(ss, "ERROR;CUENTA_BLOQUEADA;5");
            });
            servidor.start();

            ServicioAccesoSocket cliente = new ServicioAccesoSocket("localhost", puerto, 2000);
            ExcepcionServicioAcceso mala = assertThrows(ExcepcionServicioAcceso.class,
                    () -> cliente.iniciarSesion(new DatosAcceso("admin1", "Radio2026!")));
            assertEquals(CodigoError.RESPUESTA_NO_VALIDA, mala.codigo());

            ExcepcionServicioAcceso bloq = assertThrows(ExcepcionServicioAcceso.class,
                    () -> cliente.iniciarSesion(new DatosAcceso("admin1", "Radio2026!")));
            assertEquals(CodigoError.CUENTA_BLOQUEADA, bloq.codigo());
            assertEquals("5", bloq.detalle());
            servidor.join(2000);
        }
    }

    private static void responderUnaLinea(ServerSocket ss, String respuesta) {
        try (Socket s = ss.accept();
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)) {
            in.readLine();
            out.println(respuesta);
        } catch (IOException ignored) {
        }
    }
}

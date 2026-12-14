package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;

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

/** Prueba el servicio de integración (CU20) por sockets contra un servidor falso que responde una línea fija. */
class ServicioIntegracionSocketTest {

    private static final SistemaExterno SISTEMA = new SistemaExterno(3, "PACS", TipoSistemaExterno.RIS_PACS,
            "dicom://pacs.example:104", true, EstadoConexion.CORRECTA, LocalDateTime.of(2026, 12, 14, 22, 15));

    private ServerSocket servidor;
    private final CompletableFuture<String> peticionRecibida = new CompletableFuture<>();

    private ServicioIntegracionSocket servicioQueResponde(String respuesta) throws IOException {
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
        return new ServicioIntegracionSocket("localhost", servidor.getLocalPort(), 2000);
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
    @DisplayName("CP-CU20-56: sistemas envía LISTAR_SISTEMAS_EXTERNOS y lee la lista")
    void listar() throws Exception {
        ServicioIntegracionSocket servicio = servicioQueResponde(ProtocoloIntegracion.respuestaSistemas(List.of(SISTEMA)));
        assertEquals(List.of(SISTEMA), servicio.sistemas());
        assertEquals("LISTAR_SISTEMAS_EXTERNOS", peticion());
        assertEquals("localhost", servicio.host());
    }

    @Test
    @DisplayName("CP-CU20-57: crear envía CREAR_SISTEMA_EXTERNO y lee el sistema")
    void crear() throws Exception {
        assertEquals(SISTEMA, servicioQueResponde(ProtocoloIntegracion.respuestaSistema(SISTEMA))
                .crear("PACS", TipoSistemaExterno.RIS_PACS, "dicom://pacs.example:104"));
        assertEquals("CREAR_SISTEMA_EXTERNO;PACS;RIS_PACS;dicom://pacs.example:104", peticion());
    }

    @Test
    @DisplayName("CP-CU20-58: modificar envía MODIFICAR_SISTEMA_EXTERNO con el id")
    void modificar() throws Exception {
        assertEquals(SISTEMA, servicioQueResponde(ProtocoloIntegracion.respuestaSistema(SISTEMA))
                .modificar(3, "PACS", TipoSistemaExterno.RIS_PACS, "dicom://pacs.example:104"));
        assertEquals("MODIFICAR_SISTEMA_EXTERNO;3;PACS;RIS_PACS;dicom://pacs.example:104", peticion());
    }

    @Test
    @DisplayName("CP-CU20-59: cambiarEstado envía CAMBIAR_ESTADO_SISTEMA_EXTERNO")
    void estado() throws Exception {
        assertEquals(SISTEMA, servicioQueResponde(ProtocoloIntegracion.respuestaSistema(SISTEMA)).cambiarEstado(3, true));
        assertEquals("CAMBIAR_ESTADO_SISTEMA_EXTERNO;3;true", peticion());
    }

    @Test
    @DisplayName("CP-CU20-60: probarConexion envía PROBAR_CONEXION_SISTEMA_EXTERNO y lee el sistema y el mensaje")
    void probar() throws Exception {
        PruebaConexion prueba = new PruebaConexion(SISTEMA, "Responde con DICOM");
        assertEquals(prueba, servicioQueResponde(ProtocoloIntegracion.respuestaPrueba(prueba)).probarConexion(3));
        assertEquals("PROBAR_CONEXION_SISTEMA_EXTERNO;3", peticion());
    }

    @Test
    @DisplayName("CP-CU20-61: respuesta ERROR → excepción con código y detalle")
    void error() throws Exception {
        ServicioIntegracionSocket servicio = servicioQueResponde("ERROR;CAMPO_NO_VALIDO;direccion");
        ExcepcionServicioIntegracion e = assertThrows(ExcepcionServicioIntegracion.class,
                () -> servicio.crear("X", TipoSistemaExterno.HCE, "ftp://x"));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("direccion", e.detalle());
    }

    @Test
    @DisplayName("CP-CU20-62: respuesta mal formada o línea rara → RESPUESTA_NO_VALIDA")
    void respuestaMalFormada() throws Exception {
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioIntegracion.class,
                servicioQueResponde("OK;2;1")::sistemas).codigo());
        cerrar();
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioIntegracion.class,
                () -> servicioQueResponde("HOLA").probarConexion(1)).codigo());
    }

    @Test
    @DisplayName("CP-CU20-63: el servidor cierra sin responder o no hay nadie escuchando → SIN_CONEXION")
    void sinConexion() throws Exception {
        assertEquals(CodigoError.SIN_CONEXION, assertThrows(ExcepcionServicioIntegracion.class,
                servicioQueResponde(null)::sistemas).codigo());
        ServerSocket libre = new ServerSocket(0);
        int puerto = libre.getLocalPort();
        libre.close();
        ServicioIntegracionSocket servicio = new ServicioIntegracionSocket("localhost", puerto, 500);
        assertEquals(CodigoError.SIN_CONEXION,
                assertThrows(ExcepcionServicioIntegracion.class, servicio::sistemas).codigo());
        assertEquals(puerto, servicio.puerto());
    }
}

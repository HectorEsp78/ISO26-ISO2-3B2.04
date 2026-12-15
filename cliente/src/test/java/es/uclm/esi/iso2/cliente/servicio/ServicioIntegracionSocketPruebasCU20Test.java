package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU20 (DEC-052) sobre {@link ServicioIntegracionSocket} contra un servidor falso:
 * escapes y UTF-8 en lo que envía, listas vacías, errores con y sin detalle, respuestas mal formadas y
 * servidor que no contesta. Complementan a {@code ServicioIntegracionSocketTest} (CP-CU20-56 a 63), que
 * no se modifica.
 */
class ServicioIntegracionSocketPruebasCU20Test {

    private static final SistemaExterno SISTEMA = new SistemaExterno(3, "PACS", TipoSistemaExterno.RIS_PACS,
            "dicom://pacs.example:104", true, EstadoConexion.CORRECTA, LocalDateTime.of(2026, 12, 14, 22, 15));

    private final List<ServerSocket> servidores = new ArrayList<>();
    private final CompletableFuture<String> peticionRecibida = new CompletableFuture<>();

    /** Servidor falso: lee una línea y responde {@code respuesta}; con {@code null} no responde y espera. */
    private ServicioIntegracionSocket servicioQueResponde(String respuesta, int tiempoEsperaMs) throws IOException {
        ServerSocket servidor = new ServerSocket(0);
        servidores.add(servidor);
        Thread hilo = new Thread(() -> {
            try (Socket s = servidor.accept()) {
                BufferedReader entrada = new BufferedReader(
                        new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                peticionRecibida.complete(entrada.readLine());
                if (respuesta != null) {
                    PrintWriter salida = new PrintWriter(
                            new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
                    salida.println(respuesta);
                } else {
                    Thread.sleep(1500);
                }
            } catch (IOException | InterruptedException e) {
                peticionRecibida.completeExceptionally(e);
            }
        });
        hilo.setDaemon(true);
        hilo.start();
        return new ServicioIntegracionSocket("localhost", servidor.getLocalPort(), tiempoEsperaMs);
    }

    private ServicioIntegracionSocket servicioQueResponde(String respuesta) throws IOException {
        return servicioQueResponde(respuesta, 2000);
    }

    @AfterEach
    void cerrar() throws IOException {
        for (ServerSocket servidor : servidores) {
            servidor.close();
        }
    }

    private static ExcepcionServicioIntegracion fallo(Runnable operacion) {
        return assertThrows(ExcepcionServicioIntegracion.class, operacion::run);
    }

    @Test
    @DisplayName("CP-CU20-193: crear con nombre «PACS; norte \\ ñ» → la línea enviada lleva «;» y «\\» escapados y la «ñ» en UTF-8")
    void cp193NombreEscapadoYEnUtf8() throws Exception {
        servicioQueResponde(ProtocoloIntegracion.respuestaSistema(SISTEMA))
                .crear("PACS; norte \\ ñ", TipoSistemaExterno.RIS_PACS, "dicom://pacs.example:104");

        assertEquals("CREAR_SISTEMA_EXTERNO;PACS\\; norte \\\\ ñ;RIS_PACS;dicom://pacs.example:104",
                peticionRecibida.get(2, TimeUnit.SECONDS));
    }

    @Test
    @DisplayName("CP-CU20-194: respuestas «OK;0» y lista de 2 sistemas → lista vacía y 2 sistemas")
    void cp194ListaVaciaYListaDeDos() throws Exception {
        assertEquals(List.of(), servicioQueResponde("OK;0").sistemas());

        SistemaExterno otro = new SistemaExterno(4, "HCE", TipoSistemaExterno.HCE, "https://hce.example", false,
                EstadoConexion.SIN_PROBAR, null);
        assertEquals(List.of(SISTEMA, otro),
                servicioQueResponde(ProtocoloIntegracion.respuestaSistemas(List.of(SISTEMA, otro))).sistemas());
    }

    @Test
    @DisplayName("CP-CU20-196: respuesta «ERROR;SISTEMA_EXTERNO_INACTIVO» y «ERROR;CAMPO_NO_VALIDO;direccion» → excepción con el código y detalle nulo / «direccion»")
    void cp196ErrorConYSinDetalle() throws Exception {
        ServicioIntegracionSocket sinDetalle = servicioQueResponde("ERROR;SISTEMA_EXTERNO_INACTIVO");
        ExcepcionServicioIntegracion e1 = fallo(() -> sinDetalle.probarConexion(3));
        assertEquals(CodigoError.SISTEMA_EXTERNO_INACTIVO, e1.codigo());
        assertNull(e1.detalle());

        ServicioIntegracionSocket conDetalle = servicioQueResponde("ERROR;CAMPO_NO_VALIDO;direccion");
        ExcepcionServicioIntegracion e2 = fallo(() -> conDetalle.crear("A", TipoSistemaExterno.HCE, "x"));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, e2.codigo());
        assertEquals("direccion", e2.detalle());
    }

    @Test
    @DisplayName("CP-CU20-197: línea vacía, «OK» sin datos y «ERROR;NO_EXISTE» → RESPUESTA_NO_VALIDA")
    void cp197RespuestasMalFormadas() throws Exception {
        for (String linea : new String[] {"", "OK", "ERROR;NO_EXISTE"}) {
            ServicioIntegracionSocket servicio = servicioQueResponde(linea);

            assertEquals(CodigoError.RESPUESTA_NO_VALIDA,
                    fallo(() -> servicio.crear("A", TipoSistemaExterno.HCE, "https://x.example")).codigo(),
                    "respuesta: «" + linea + "»");
        }
    }

    @Test
    @DisplayName("CP-CU20-198: el servidor acepta y no responde (espera de 200 ms) → SIN_CONEXION sin quedarse colgado")
    void cp198ServidorQueNoResponde() throws Exception {
        ServicioIntegracionSocket servicio = servicioQueResponde(null, 200);
        long inicio = System.nanoTime();

        ExcepcionServicioIntegracion e = fallo(servicio::sistemas);

        assertEquals(CodigoError.SIN_CONEXION, e.codigo());
        assertTrue(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicio) < 1200, "tardó demasiado");
    }
}

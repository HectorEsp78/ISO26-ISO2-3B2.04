package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAuditoria;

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

class ServicioAuditoriaSocketTest {

    private static final EventoAuditoria EVENTO = new EventoAuditoria(7,
            LocalDateTime.of(2026, 12, 15, 10, 0), "admin1", Rol.ADMINISTRADOR,
            "CONSULTAR_HISTORIAL", "Consulta de historial", "CU03", "HISTORIAL", "1",
            "12345678Z", ResultadoEvento.EXITO, "", "", true);

    private ServerSocket servidor;
    private final CompletableFuture<String> peticionRecibida = new CompletableFuture<>();

    private ServicioAuditoriaSocket servicioQueResponde(String respuesta) throws IOException {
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
        return new ServicioAuditoriaSocket("localhost", servidor.getLocalPort(), 2000);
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

    private static FiltroAuditoria filtro() {
        return new FiltroAuditoria(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                "admin1", "CONSULTAR_HISTORIAL", "", "12345678Z", ResultadoEvento.EXITO,
                TipoAuditoria.ACTIVIDADES);
    }

    @Test
    @DisplayName("CP-CU19-44: consultar envía la petición y lee la página")
    void consultar() throws Exception {
        PaginaEventos pagina = new PaginaEventos(List.of(EVENTO), 1, 1, 50);
        ServicioAuditoriaSocket servicio = servicioQueResponde(ProtocoloAuditoria.respuestaPagina(pagina));

        assertEquals(pagina, servicio.consultar(filtro(), 1, 50));
        assertEquals("CONSULTAR_ACTIVIDADES;2026-01-01;2026-12-31;admin1;CONSULTAR_HISTORIAL;"
                + "12345678Z;EXITO;1;50", peticion());
        assertEquals("localhost", servicio.host());
    }

    @Test
    @DisplayName("CP-CU19-44: la vista de accesos clínicos usa su propia operación")
    void consultarAccesosClinicos() throws Exception {
        FiltroAuditoria filtro = new FiltroAuditoria(LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31), "", "", "CU03", "", null, TipoAuditoria.ACCESOS_CLINICOS);
        ServicioAuditoriaSocket servicio = servicioQueResponde(
                ProtocoloAuditoria.respuestaPagina(PaginaEventos.vacia(1, 50)));

        servicio.consultar(filtro, 1, 50);
        assertEquals("CONSULTAR_ACCESOS_CLINICOS;2026-01-01;2026-12-31;;CU03;;;1;50", peticion());
    }

    @Test
    @DisplayName("CP-CU19-45: obtener envía el id y lee el evento")
    void obtener() throws Exception {
        ServicioAuditoriaSocket servicio = servicioQueResponde(ProtocoloAuditoria.respuestaEvento(EVENTO));

        assertEquals(EVENTO, servicio.obtener(7));
        assertEquals("OBTENER_EVENTO;7", peticion());
        assertEquals(servidor.getLocalPort(), servicio.puerto());
    }

    @Test
    @DisplayName("CP-CU19-46: un ERROR del servidor se convierte en excepción con código y detalle")
    void error() throws Exception {
        ServicioAuditoriaSocket servicio = servicioQueResponde("ERROR;CAMPO_NO_VALIDO;desde");
        ExcepcionServicioAuditoria e = assertThrows(ExcepcionServicioAuditoria.class,
                () -> servicio.consultar(filtro(), 1, 50));

        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("desde", e.detalle());

        ExcepcionServicioAuditoria denegado = assertThrows(ExcepcionServicioAuditoria.class,
                () -> servicioQueResponde("ERROR;ACCESO_DENEGADO").obtener(7));
        assertEquals(CodigoError.ACCESO_DENEGADO, denegado.codigo());
    }

    @Test
    @DisplayName("CP-CU19-47: sin respuesta o sin servidor se devuelve SIN_CONEXION")
    void sinConexion() throws Exception {
        ServicioAuditoriaSocket cierra = servicioQueResponde(null);
        assertEquals(CodigoError.SIN_CONEXION, assertThrows(ExcepcionServicioAuditoria.class,
                () -> cierra.consultar(filtro(), 1, 50)).codigo());

        int puerto;
        try (ServerSocket libre = new ServerSocket(0)) {
            puerto = libre.getLocalPort();
        }
        ServicioAuditoriaSocket apagado = new ServicioAuditoriaSocket("localhost", puerto);
        assertEquals(CodigoError.SIN_CONEXION, assertThrows(ExcepcionServicioAuditoria.class,
                () -> apagado.obtener(7)).codigo());
    }

    @Test
    @DisplayName("CP-CU19-48: una respuesta mal formada se devuelve como RESPUESTA_NO_VALIDA")
    void respuestaNoValida() throws Exception {
        ServicioAuditoriaSocket servicio = servicioQueResponde("OK;2;1");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioAuditoria.class,
                () -> servicio.consultar(filtro(), 1, 50)).codigo());

        ServicioAuditoriaSocket lineaRara = servicioQueResponde("HOLA");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioAuditoria.class,
                () -> lineaRara.obtener(7)).codigo());

        ServicioAuditoriaSocket eventoIncompleto = servicioQueResponde("OK;7;2026-12-15T10:00:00");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioAuditoria.class,
                () -> eventoIncompleto.obtener(7)).codigo());
    }
}

package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.EstadoAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitas;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Prueba el servicio de agendas por sockets contra un servidor falso que responde una línea fija
 * (igual que {@code ServicioCitasSocketTest}).
 */
class ServicioAgendasSocketTest {

    private static final LocalDate LUNES = LocalDate.of(2026, 11, 30);
    private static final Agenda AGENDA = new Agenda(5, 1, LUNES, LocalTime.of(8, 0), LocalTime.of(20, 0),
            EstadoAgenda.ABIERTA, "Observaciones", List.of(new FranjaAgenda(7, LocalTime.of(8, 0),
                    LocalTime.of(9, 0), EstadoFranja.DISPONIBLE, "")));

    private ServerSocket servidor;
    private final CompletableFuture<String> peticionRecibida = new CompletableFuture<>();

    /** Arranca un servidor que atiende una conexión y responde la línea indicada (o nada si es null). */
    private ServicioAgendasSocket servicioQueResponde(String respuesta) throws IOException {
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
        return new ServicioAgendasSocket("localhost", servidor.getLocalPort(), 2000);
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

    // ---- Lectura ----

    @Test
    void listarRecursos() throws Exception {
        List<Recurso> recursos = ServicioCitasEnMemoria.RECURSOS_EJEMPLO;
        ServicioAgendasSocket servicio = servicioQueResponde(ProtocoloCitas.respuestaRecursos(recursos));
        assertEquals(recursos, servicio.listarRecursos());
        assertEquals(ProtocoloCitas.LISTAR_RECURSOS, peticion());
    }

    @Test
    void buscar() throws Exception {
        ServicioAgendasSocket servicio = servicioQueResponde(ProtocoloAgendas.respuestaOk(AGENDA));
        assertEquals(AGENDA, servicio.buscar(1, LUNES));
        assertEquals(ProtocoloAgendas.peticionBuscar(1, LUNES), peticion());
    }

    @Test
    void buscarRango() throws Exception {
        ServicioAgendasSocket servicio = servicioQueResponde(ProtocoloAgendas.respuestaAgendas(List.of(AGENDA)));
        assertEquals(List.of(AGENDA), servicio.buscarRango(1, LUNES, LUNES));
        assertEquals(ProtocoloAgendas.peticionBuscarRango(1, LUNES, LUNES), peticion());
    }

    @Test
    void consultarDisponibilidad() throws Exception {
        ServicioAgendasSocket servicio = servicioQueResponde(ProtocoloAgendas.respuestaAgendas(List.of(AGENDA)));
        assertEquals(List.of(AGENDA), servicio.consultarDisponibilidad(1, LUNES, LUNES));
        assertEquals(ProtocoloAgendas.peticionConsultarDisponibilidad(1, LUNES, LUNES), peticion());
    }

    // ---- Escritura ----

    @Test
    void crear() throws Exception {
        ServicioAgendasSocket servicio = servicioQueResponde(ProtocoloAgendas.respuestaOk(AGENDA));
        DatosAgenda datos = new DatosAgenda(1, LUNES, LocalTime.of(8, 0), LocalTime.of(20, 0), "Observaciones");
        assertEquals(AGENDA, servicio.crear(datos));
        assertEquals(ProtocoloAgendas.peticionCrear(datos), peticion());
    }

    @Test
    void cerrarAgenda() throws Exception {
        ServicioAgendasSocket servicio = servicioQueResponde(ProtocoloAgendas.respuestaOk(AGENDA));
        assertEquals(AGENDA, servicio.cerrar(5));
        assertEquals(ProtocoloAgendas.peticionCerrar(5), peticion());
    }

    @Test
    void eliminar() throws Exception {
        ServicioAgendasSocket servicio = servicioQueResponde(ProtocoloAgendas.respuestaOk());
        servicio.eliminar(5);
        assertEquals(ProtocoloAgendas.peticionEliminar(5), peticion());
    }

    @Test
    void anadirFranja() throws Exception {
        ServicioAgendasSocket servicio = servicioQueResponde(ProtocoloAgendas.respuestaOk(AGENDA));
        DatosFranja datos = new DatosFranja(LocalTime.of(8, 0), LocalTime.of(9, 0), EstadoFranja.DISPONIBLE, "");
        assertEquals(AGENDA, servicio.anadirFranja(5, datos));
        assertEquals(ProtocoloAgendas.peticionAnadirFranja(5, datos), peticion());
    }

    @Test
    void modificarFranja() throws Exception {
        ServicioAgendasSocket servicio = servicioQueResponde(ProtocoloAgendas.respuestaOk(AGENDA));
        DatosFranja datos = new DatosFranja(LocalTime.of(8, 0), LocalTime.of(9, 0), EstadoFranja.BLOQUEADA,
                "Reunión");
        assertEquals(AGENDA, servicio.modificarFranja(5, 7, datos));
        assertEquals(ProtocoloAgendas.peticionModificarFranja(5, 7, datos), peticion());
    }

    @Test
    void bloquearFranja() throws Exception {
        ServicioAgendasSocket servicio = servicioQueResponde(ProtocoloAgendas.respuestaOk(AGENDA));
        assertEquals(AGENDA, servicio.bloquearFranja(5, 7, "Reunión"));
        assertEquals(ProtocoloAgendas.peticionBloquearFranja(5, 7, "Reunión"), peticion());
    }

    @Test
    void desbloquearFranja() throws Exception {
        ServicioAgendasSocket servicio = servicioQueResponde(ProtocoloAgendas.respuestaOk(AGENDA));
        assertEquals(AGENDA, servicio.desbloquearFranja(5, 7));
        assertEquals(ProtocoloAgendas.peticionDesbloquearFranja(5, 7), peticion());
    }

    // ---- Errores ----

    @Test
    void errorDelServidor() throws Exception {
        ServicioAgendasSocket servicio = servicioQueResponde(
                ProtocoloAgendas.respuestaError(CodigoError.AGENDA_NO_ENCONTRADA, ProtocoloAgendas.CAMPO_FECHA));
        ExcepcionServicioAgendas e = assertThrows(ExcepcionServicioAgendas.class, () -> servicio.buscar(1, LUNES));
        assertEquals(CodigoError.AGENDA_NO_ENCONTRADA, e.codigo());
        assertEquals(ProtocoloAgendas.CAMPO_FECHA, e.detalle());
    }

    @Test
    void respuestaNoValida() throws Exception {
        ServicioAgendasSocket servicio = servicioQueResponde("NO_VALIDA");
        ExcepcionServicioAgendas e = assertThrows(ExcepcionServicioAgendas.class, () -> servicio.buscar(1, LUNES));
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
    }

    @Test
    void datosNoValidosEnLaRespuesta() throws Exception {
        ServicioAgendasSocket servicio = servicioQueResponde("OK;basura");
        ExcepcionServicioAgendas e = assertThrows(ExcepcionServicioAgendas.class, () -> servicio.buscar(1, LUNES));
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
    }

    @Test
    void sinRespuestaDelServidor() throws Exception {
        ServicioAgendasSocket servicio = servicioQueResponde(null);
        ExcepcionServicioAgendas e = assertThrows(ExcepcionServicioAgendas.class, () -> servicio.buscar(1, LUNES));
        assertEquals(CodigoError.SIN_CONEXION, e.codigo());
    }

    @Test
    void hostYPuerto() {
        ServicioAgendasSocket servicio = new ServicioAgendasSocket("192.168.1.10", 6000);
        assertEquals("192.168.1.10", servicio.host());
        assertEquals(6000, servicio.puerto());
    }

    @Test
    void excepcionSinDetalle() {
        ExcepcionServicioAgendas e = new ExcepcionServicioAgendas(CodigoError.ERROR_INTERNO);
        assertEquals("ERROR_INTERNO", e.getMessage());
        assertTrue(e.detalle() == null);
    }
}

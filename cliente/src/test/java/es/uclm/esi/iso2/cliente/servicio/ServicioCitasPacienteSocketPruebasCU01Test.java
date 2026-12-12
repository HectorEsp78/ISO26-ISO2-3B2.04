package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.CancelarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.ConfirmarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;
import es.uclm.esi.iso2.comun.dominio.RespuestaCitaDTO;
import es.uclm.esi.iso2.comun.dominio.SolicitudCambioRequestDTO;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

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

/**
 * Pruebas cruzadas de CU01 sobre {@link ServicioCitasPacienteSocket} con un servidor falso de un
 * solo uso que guarda la petición y responde lo indicado. Casos CP-CU01-30 y 94 a 97.
 */
class ServicioCitasPacienteSocketPruebasCU01Test {

    private static final String CITA = "1042;12345678Z;2026-12-17T10:00;Radiografía de tórax;Sala de rayos X 1;";
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 17, 10, 0);

    private ServerSocket servidor;
    private final CompletableFuture<String> peticionRecibida = new CompletableFuture<>();

    private ServicioCitasPacienteSocket servicioQueResponde(String respuesta) throws IOException {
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
        return new ServicioCitasPacienteSocket("localhost", servidor.getLocalPort(), 2000);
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

    private static CodigoError codigo(Runnable accion) {
        return assertThrows(ExcepcionServicioCitas.class, accion::run).codigo();
    }

    @Test
    @DisplayName("CP-CU01-30: listar envía LISTAR_MIS_CITAS;dni e interpreta OK;n;citas…")
    void listar() throws Exception {
        ServicioCitasPacienteSocket s = servicioQueResponde("OK;1;" + CITA + "PENDIENTE");
        List<CitaPacienteDTO> citas = s.listarMisCitas("12345678Z");
        assertEquals("LISTAR_MIS_CITAS;12345678Z", peticion());
        assertEquals(1, citas.size());
        assertEquals(1042, citas.get(0).idCita());
        assertEquals(FECHA, citas.get(0).fechaHora());
        assertEquals(EstadoCitaPaciente.PENDIENTE, citas.get(0).estado());
    }

    @Test
    @DisplayName("CP-CU01-30: confirmar, pedir cambio y cancelar envían su operación y devuelven la cita con el nuevo estado")
    void operaciones() throws Exception {
        ServicioCitasPacienteSocket s = servicioQueResponde("OK;" + CITA + "CONFIRMADA");
        RespuestaCitaDTO r = s.confirmarCita(new ConfirmarCitaRequestDTO(1042, "12345678Z"));
        assertEquals("CONFIRMAR_CITA;1042;12345678Z", peticion());
        assertEquals(EstadoCitaPaciente.CONFIRMADA, r.cita().estado());
        assertEquals(true, r.esExito());
        cerrar();
    }

    @Test
    @DisplayName("CP-CU01-30: solicitar cambio envía la nueva fecha en ISO y el motivo escapado")
    void solicitarCambio() throws Exception {
        ServicioCitasPacienteSocket s = servicioQueResponde("OK;" + CITA + "CAMBIO_SOLICITADO");
        RespuestaCitaDTO r = s.solicitarCambio(new SolicitudCambioRequestDTO(1042, "12345678Z",
                LocalDateTime.of(2026, 12, 18, 11, 30), "Turno"));
        assertEquals("SOLICITAR_CAMBIO_CITA;1042;12345678Z;2026-12-18T11:30;Turno", peticion());
        assertEquals(EstadoCitaPaciente.CAMBIO_SOLICITADO, r.cita().estado());
    }

    @Test
    @DisplayName("CP-CU01-30: cancelar envía CANCELAR_CITA_PACIENTE")
    void cancelar() throws Exception {
        ServicioCitasPacienteSocket s = servicioQueResponde("OK;" + CITA + "CANCELADA");
        RespuestaCitaDTO r = s.cancelarCita(new CancelarCitaRequestDTO(1042, "12345678Z"));
        assertEquals("CANCELAR_CITA_PACIENTE;1042;12345678Z", peticion());
        assertEquals(EstadoCitaPaciente.CANCELADA, r.cita().estado());
    }

    @Test
    @DisplayName("CP-CU01-94: ERROR;codigo;detalle del servidor se convierte en ExcepcionServicioCitas con código y detalle")
    void errorDelServidor() throws Exception {
        ServicioCitasPacienteSocket s = servicioQueResponde("ERROR;FUERA_DE_HORARIO;nuevaFechaHora");
        ExcepcionServicioCitas e = assertThrows(ExcepcionServicioCitas.class,
                () -> s.solicitarCambio(new SolicitudCambioRequestDTO(1, "12345678Z", FECHA, "")));
        assertEquals(CodigoError.FUERA_DE_HORARIO, e.codigo());
        assertEquals("nuevaFechaHora", e.detalle());
    }

    @Test
    @DisplayName("CP-CU01-95: una respuesta que no sigue el protocolo o con una cita mal formada es RESPUESTA_NO_VALIDA")
    void respuestaNoValida() throws Exception {
        ServicioCitasPacienteSocket rara = servicioQueResponde("HOLA");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, codigo(() -> rara.listarMisCitas("12345678Z")));
        cerrar();
        ServicioCitasPacienteSocket mal = servicioQueResponde("OK;1;1042;x");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, codigo(() -> mal.listarMisCitas("12345678Z")));
    }

    @Test
    @DisplayName("CP-CU01-96: si el servidor cierra sin responder es SIN_CONEXION")
    void cierraSinResponder() throws Exception {
        ServicioCitasPacienteSocket s = servicioQueResponde(null);
        assertEquals(CodigoError.SIN_CONEXION, codigo(() -> s.cancelarCita(new CancelarCitaRequestDTO(1, "12345678Z"))));
    }

    @Test
    @DisplayName("CP-CU01-97: sin servidor escuchando es SIN_CONEXION")
    void sinServidor() throws Exception {
        int puerto;
        try (ServerSocket libre = new ServerSocket(0)) {
            puerto = libre.getLocalPort();
        }
        ServicioCitasPacienteSocket nadie = new ServicioCitasPacienteSocket("localhost", puerto, 500);
        assertEquals(CodigoError.SIN_CONEXION, codigo(() -> nadie.listarMisCitas("12345678Z")));
        assertEquals("localhost", nadie.host());
        assertEquals(puerto, nadie.puerto());
    }
}

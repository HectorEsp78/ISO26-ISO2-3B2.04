package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSeguimientos;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;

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

/**
 * Pruebas cruzadas de CU07 sobre {@link ServicioSeguimientosSocket} con un servidor simulado en un
 * {@code ServerSocket(0)} efímero (DEC-084): petición enviada, respuesta leída y errores de red.
 * Casos {@code CP-CU07-124..126}.
 */
class ServicioSeguimientosSocketPruebasCU07Test {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 14, 9, 30);
    private static final PrescripcionSeguimiento SEG = new PrescripcionSeguimiento(7, "12345678Z", "med1", 2,
            "Indicación", "Justificación", Prioridad.URGENTE, 3, UnidadPeriodicidad.MESES,
            LocalDate.of(2027, 1, 15), LocalDate.of(2027, 1, 15), null, null, 0, T0, EstadoSeguimiento.ACTIVO,
            null, null);

    private ServerSocket servidor;
    private CompletableFuture<String> peticionRecibida = new CompletableFuture<>();

    private ServicioSeguimientosSocket servicioQueResponde(String respuesta) throws IOException {
        servidor = new ServerSocket(0);
        CompletableFuture<String> recibida = new CompletableFuture<>();
        peticionRecibida = recibida;
        Thread hilo = new Thread(() -> {
            try (Socket s = servidor.accept()) {
                BufferedReader entrada = new BufferedReader(
                        new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                recibida.complete(entrada.readLine());
                if (respuesta != null) {
                    PrintWriter salida = new PrintWriter(
                            new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
                    salida.println(respuesta);
                }
            } catch (IOException e) {
                recibida.completeExceptionally(e);
            }
        });
        hilo.setDaemon(true);
        hilo.start();
        return new ServicioSeguimientosSocket("localhost", servidor.getLocalPort(), 2000);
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

    private PrescribirSeguimientoRequestDTO req() {
        return new PrescribirSeguimientoRequestDTO("med1", "12345678Z", 2, "Indicación", "Justificación",
                Prioridad.URGENTE, 3, UnidadPeriodicidad.MESES, LocalDate.of(2027, 1, 15), null, null);
    }

    private ExcepcionServicioSeguimientos fallo(CodigoError esperado, org.junit.jupiter.api.function.Executable e) {
        ExcepcionServicioSeguimientos ex = assertThrows(ExcepcionServicioSeguimientos.class, e);
        assertEquals(esperado, ex.codigo());
        return ex;
    }

    @Test
    @DisplayName("CP-CU07-124: prescribir, buscar, obtener, finalizar y listar tipos envían su petición y leen la respuesta")
    void cp124() throws Exception {
        ServicioSeguimientosSocket s = servicioQueResponde(ProtocoloSeguimientos.respuestaSeguimiento(SEG));
        assertEquals(SEG, s.prescribirSeguimiento(req()));
        assertEquals(ProtocoloSeguimientos.peticionPrescribir(req()), peticion());
        cerrar();

        s = servicioQueResponde(ProtocoloSeguimientos.respuestaSeguimientos(List.of(SEG)));
        assertEquals(List.of(SEG), s.buscarSeguimientos("med1", FiltroSeguimientosDTO.SIN_FILTROS));
        assertEquals("BUSCAR_SEGUIMIENTOS;med1;;;", peticion());
        cerrar();

        DetalleSeguimientoDTO detalle = new DetalleSeguimientoDTO(SEG,
                List.of(new CicloSeguimiento(7, 1, LocalDate.of(2027, 1, 15), 11, T0)));
        s = servicioQueResponde(ProtocoloSeguimientos.respuestaDetalle(detalle));
        assertEquals(detalle, s.obtenerDetalle("med1", 7));
        assertEquals("OBTENER_SEGUIMIENTO;med1;7", peticion());
        cerrar();

        s = servicioQueResponde(ProtocoloSeguimientos.respuestaSeguimiento(SEG));
        assertEquals(SEG, s.finalizarSeguimiento(new FinalizarSeguimientoRequestDTO("med1", 7, "Alta")));
        assertEquals("FINALIZAR_SEGUIMIENTO;med1;7;Alta", peticion());
        cerrar();

        TipoPrueba tipo = new TipoPrueba(2, "TAC tórax", 20, "Ayuno", true, true, true);
        s = servicioQueResponde(ProtocoloSolicitudes.respuestaTiposActivos(List.of(tipo)));
        assertEquals(List.of(tipo), s.listarTiposPruebaActivos());
        assertEquals(ProtocoloSolicitudes.peticionListarTiposActivos(), peticion());
    }

    @Test
    @DisplayName("CP-CU07-125: un ERROR del servidor llega como excepción con su código y su detalle")
    void cp125() throws Exception {
        ServicioSeguimientosSocket s = servicioQueResponde("ERROR;SEGUIMIENTO_NO_ENCONTRADO;idSeguimiento");
        ExcepcionServicioSeguimientos ex = fallo(CodigoError.SEGUIMIENTO_NO_ENCONTRADO,
                () -> s.obtenerDetalle("med1", 99));
        assertEquals("idSeguimiento", ex.detalle());
        assertEquals("OBTENER_SEGUIMIENTO;med1;99", peticion());
    }

    @Test
    @DisplayName("CP-CU07-126: servidor apagado → SIN_CONEXION; sin respuesta o con respuesta mal formada → RESPUESTA_NO_VALIDA")
    void cp126() throws Exception {
        int puertoLibre;
        try (ServerSocket temporal = new ServerSocket(0)) {
            puertoLibre = temporal.getLocalPort();
        }
        ServicioSeguimientosSocket apagado = new ServicioSeguimientosSocket("localhost", puertoLibre, 500);
        fallo(CodigoError.SIN_CONEXION, () -> apagado.buscarSeguimientos("med1", null));

        ServicioSeguimientosSocket mudo = servicioQueResponde(null);
        fallo(CodigoError.RESPUESTA_NO_VALIDA, () -> mudo.buscarSeguimientos("med1", null));
        cerrar();

        ServicioSeguimientosSocket malFormada = servicioQueResponde("OK;1;basura");
        fallo(CodigoError.RESPUESTA_NO_VALIDA, () -> malFormada.prescribirSeguimiento(req()));
        cerrar();

        ServicioSeguimientosSocket desconocida = servicioQueResponde("QUIEN_SABE");
        fallo(CodigoError.RESPUESTA_NO_VALIDA, () -> desconocida.finalizarSeguimiento(
                new FinalizarSeguimientoRequestDTO("med1", 7, "Alta")));
    }
}

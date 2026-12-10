package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.AltaListaEsperaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AsignacionHuecoResponseDTO;
import es.uclm.esi.iso2.comun.dominio.AsignarHuecoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CambiarPrioridadRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.HuecoDisponibleDTO;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.RetirarEntradaRequestDTO;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloListasEspera;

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
 * Pruebas cruzadas de CU15 sobre {@link ServicioListasEsperaSocket} con un servidor falso de un
 * solo uso que guarda la petición y responde lo indicado. Casos CP-CU15-46 y 48 (FA-11).
 */
class ServicioListasEsperaSocketPruebasCU15Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 1, 9, 0);
    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 15, 10, 0);
    private static final EntradaListaEspera ENTRADA = new EntradaListaEspera(101, 45, "12345678Z", 5,
            Prioridad.URGENTE, FECHA, EstadoListaEspera.EN_ESPERA, "", "", null, null, "");

    private ServerSocket servidor;
    private final CompletableFuture<String> peticionRecibida = new CompletableFuture<>();

    private ServicioListasEsperaSocket servicioQueResponde(String respuesta) throws IOException {
        servidor = new ServerSocket(0);
        Thread hilo = new Thread(() -> {
            try (Socket s = servidor.accept()) {
                BufferedReader entrada = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                peticionRecibida.complete(entrada.readLine());
                if (respuesta != null) {
                    PrintWriter salida = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
                    salida.println(respuesta);
                }
            } catch (IOException e) {
                peticionRecibida.completeExceptionally(e);
            }
        });
        hilo.setDaemon(true);
        hilo.start();
        return new ServicioListasEsperaSocket("localhost", servidor.getLocalPort(), 2000);
    }

    private String peticion() throws Exception {
        return peticionRecibida.get(2, TimeUnit.SECONDS);
    }

    @AfterEach
    void cerrar() throws IOException {
        if (servidor != null) {
            servidor.close();
        }
    }

    private static CodigoError codigo(Runnable accion) {
        return assertThrows(ExcepcionServicioListasEspera.class, accion::run).codigo();
    }

    @Test
    @DisplayName("CP-CU15-46: buscar envía LISTAR_ESPERA con los cuatro filtros y lee la lista de la respuesta")
    void buscar() throws Exception {
        ServicioListasEsperaSocket s = servicioQueResponde(ProtocoloListasEspera.respuestaEntradas(List.of(ENTRADA)));
        assertEquals(List.of(ENTRADA), s.buscarEntradas(
                new FiltroListaEsperaDTO(5, Prioridad.URGENTE, EstadoListaEspera.EN_ESPERA, "12345678Z")));
        assertEquals("LISTAR_ESPERA;5;URGENTE;EN_ESPERA;12345678Z", peticion());
    }

    @Test
    @DisplayName("CP-CU15-46: registrar envía REGISTRAR_ESPERA y devuelve la entrada creada")
    void registrar() throws Exception {
        ServicioListasEsperaSocket s = servicioQueResponde(ProtocoloListasEspera.respuestaOk(ENTRADA));
        assertEquals(ENTRADA, s.registrarEntrada(new AltaListaEsperaRequestDTO(45L, Prioridad.URGENTE, "obs")));
        assertEquals("REGISTRAR_ESPERA;45;URGENTE;obs", peticion());
    }

    @Test
    @DisplayName("CP-CU15-46: cambiar la prioridad envía CAMBIAR_PRIORIDAD_ESPERA y devuelve la entrada")
    void cambiarPrioridad() throws Exception {
        ServicioListasEsperaSocket s = servicioQueResponde(ProtocoloListasEspera.respuestaOk(ENTRADA));
        assertEquals(ENTRADA, s.cambiarPrioridad(new CambiarPrioridadRequestDTO(101, Prioridad.URGENTE, "Empeora")));
        assertEquals("CAMBIAR_PRIORIDAD_ESPERA;101;URGENTE;Empeora", peticion());
    }

    @Test
    @DisplayName("CP-CU15-46: consultar huecos envía CONSULTAR_HUECOS_ESPERA y lee los huecos; una respuesta OK;0 es una lista vacía")
    void consultarHuecos() throws Exception {
        List<HuecoDisponibleDTO> huecos = List.of(new HuecoDisponibleDTO(1, INICIO, INICIO.plusMinutes(45), 45));
        ServicioListasEsperaSocket s = servicioQueResponde(ProtocoloListasEspera.respuestaHuecos(huecos));
        assertEquals(huecos, s.consultarHuecos(101, 1, LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 20)));
        assertEquals("CONSULTAR_HUECOS_ESPERA;101;1;2026-12-15;2026-12-20", peticion());
    }

    @Test
    @DisplayName("CP-CU15-30: sin huecos la respuesta OK;0 se lee como lista vacía, sin error (FA-07)")
    void consultarHuecosVacio() throws Exception {
        ServicioListasEsperaSocket s = servicioQueResponde("OK;0");
        assertEquals(List.of(), s.consultarHuecos(101, 1, LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 5)));
    }

    @Test
    @DisplayName("CP-CU15-46: asignar envía ASIGNAR_HUECO_ESPERA y devuelve la entrada asignada con la cita")
    void asignarHueco() throws Exception {
        Cita cita = new Cita(300, "12345678Z", 5, 1, INICIO, 45, EstadoCita.PROGRAMADA, "");
        AsignacionHuecoResponseDTO respuesta = new AsignacionHuecoResponseDTO(ENTRADA.asignada(300, INICIO), cita);
        ServicioListasEsperaSocket s = servicioQueResponde(ProtocoloListasEspera.respuestaAsignacion(respuesta));
        AsignacionHuecoResponseDTO leida = s.asignarHueco(new AsignarHuecoRequestDTO(101, 1, INICIO, null));
        assertEquals(respuesta.entrada(), leida.entrada());
        assertEquals(cita, leida.cita());
        assertEquals("ASIGNAR_HUECO_ESPERA;101;1;2026-12-15T10:00;", peticion());
    }

    @Test
    @DisplayName("CP-CU15-46: retirar envía RETIRAR_ESPERA con el motivo y devuelve la entrada retirada")
    void retirar() throws Exception {
        EntradaListaEspera retirada = ENTRADA.retirada("No acude", FECHA);
        ServicioListasEsperaSocket s = servicioQueResponde(ProtocoloListasEspera.respuestaOk(retirada));
        assertEquals(retirada, s.retirarEntrada(new RetirarEntradaRequestDTO(101, "No acude")));
        assertEquals("RETIRAR_ESPERA;101;No acude", peticion());
    }

    @Test
    @DisplayName("CP-CU15-46: una respuesta de error del servidor se convierte en excepción con su código y su detalle")
    void errorDelServidor() throws Exception {
        ServicioListasEsperaSocket s = servicioQueResponde("ERROR;CAMPO_OBLIGATORIO;motivo");
        ExcepcionServicioListasEspera e = assertThrows(ExcepcionServicioListasEspera.class,
                () -> s.retirarEntrada(new RetirarEntradaRequestDTO(101, "")));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
        assertEquals("motivo", e.detalle());
    }

    @Test
    @DisplayName("CP-CU15-46: errores sin detalle (PRIORIDAD_SIN_CAMBIO) llegan con detalle null")
    void errorSinDetalle() throws Exception {
        ServicioListasEsperaSocket s = servicioQueResponde("ERROR;PRIORIDAD_SIN_CAMBIO");
        ExcepcionServicioListasEspera e = assertThrows(ExcepcionServicioListasEspera.class,
                () -> s.cambiarPrioridad(new CambiarPrioridadRequestDTO(101, Prioridad.URGENTE, "Motivo")));
        assertEquals(CodigoError.PRIORIDAD_SIN_CAMBIO, e.codigo());
        assertNull(e.detalle());
    }

    @Test
    @DisplayName("CP-CU15-46: una respuesta que no se puede interpretar es RESPUESTA_NO_VALIDA")
    void respuestaNoValida() throws Exception {
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, codigo(() -> {
            try {
                servicioQueResponde("OK;1;esto;no;es;una;entrada").buscarEntradas(null);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }));
    }

    @Test
    @DisplayName("CP-CU15-48: sin servidor escuchando es SIN_CONEXION (FA-11)")
    void sinServidor() throws Exception {
        int puerto;
        try (ServerSocket libre = new ServerSocket(0)) {
            puerto = libre.getLocalPort();
        }
        ServicioListasEsperaSocket nadie = new ServicioListasEsperaSocket("localhost", puerto, 500);
        assertEquals(CodigoError.SIN_CONEXION, codigo(() -> nadie.buscarEntradas(null)));
        assertEquals(CodigoError.SIN_CONEXION, codigo(nadie::listarRecursos));
        assertEquals("localhost", nadie.host());
        assertEquals(puerto, nadie.puerto());
    }

    @Test
    @DisplayName("CP-CU15-48: si el servidor cierra la conexión sin responder es SIN_CONEXION")
    void servidorCierraSinResponder() throws Exception {
        ServicioListasEsperaSocket s = servicioQueResponde(null);
        assertEquals(CodigoError.SIN_CONEXION, codigo(() -> s.buscarEntradas(null)));
    }
}

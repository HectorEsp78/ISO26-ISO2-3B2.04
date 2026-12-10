package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.logica.GestorOperacionesCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoOperaciones;
import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOperaciones;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU22 (DEC-052) sobre los servicios del cliente: {@link ServicioOperacionesSocket}
 * contra un servidor de prueba que responde lo que se le diga, y {@link ServicioOperacionesEnMemoria}.
 */
class ServicioOperacionesPruebasCU22Test {

    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 10, 10, 0);
    private static final int ESPERA_MS = 2000;

    private ServidorDePrueba servidor;

    /**
     * Servidor de prueba: atiende una conexión por cada respuesta de la cola y apunta las peticiones.
     * La respuesta {@link #CERRAR} cierra la conexión sin responder.
     */
    private static final class ServidorDePrueba implements AutoCloseable {
        static final String CERRAR = "<cerrar sin responder>";
        private final ServerSocket socket;
        private final Deque<String> respuestas;
        final List<String> peticiones = new CopyOnWriteArrayList<>();
        private final Thread hilo;

        ServidorDePrueba(String... respuestas) throws IOException {
            this.socket = new ServerSocket(0);
            this.respuestas = new ArrayDeque<>();
            Collections.addAll(this.respuestas, respuestas);
            this.hilo = new Thread(this::atender);
            hilo.setDaemon(true);
            hilo.start();
        }

        int puerto() {
            return socket.getLocalPort();
        }

        private void atender() {
            while (!respuestas.isEmpty()) {
                String respuesta = respuestas.poll();
                try (Socket cliente = socket.accept()) {
                    BufferedReader entrada = new BufferedReader(
                            new InputStreamReader(cliente.getInputStream(), StandardCharsets.UTF_8));
                    peticiones.add(entrada.readLine());
                    if (!CERRAR.equals(respuesta)) {
                        PrintWriter salida = new PrintWriter(
                                new OutputStreamWriter(cliente.getOutputStream(), StandardCharsets.UTF_8), true);
                        salida.println(respuesta);
                    }
                } catch (IOException e) {
                    return;
                }
            }
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }

    @AfterEach
    void cerrar() throws IOException {
        if (servidor != null) {
            servidor.close();
        }
    }

    private ServicioOperacionesSocket conectar() {
        return new ServicioOperacionesSocket("localhost", servidor.puerto(), ESPERA_MS);
    }

    private static OperacionEnCurso operacion(Map<String, String> datos) {
        return new OperacionEnCurso(4, "recepcion1", TipoOperacion.ALTA_PACIENTE, datos, EstadoOperacion.EN_CURSO,
                "", T, T, T.plusHours(24));
    }

    @Test
    @DisplayName("CP-CU22-164: el gestor guarda y lista por socket con el protocolo de DEC-114 (CEV-31, CA-12)")
    void guardarYListarPorSocket() throws IOException {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("dni", "12345678Z");
        datos.put("nombre", "Ana");
        OperacionEnCurso o = operacion(datos);
        servidor = new ServidorDePrueba(ProtocoloOperaciones.respuestaOk(o),
                ProtocoloOperaciones.respuestaLista(List.of(o.resumen())));
        GestorOperacionesCliente gestor = new GestorOperacionesCliente(conectar(), "recepcion1");

        ResultadoOperaciones<OperacionEnCurso> guardada = gestor.guardar(null, TipoOperacion.ALTA_PACIENTE,
                Map.of("dni", " 12345678Z ", "nombre", "Ana", "telefono", ""));
        assertTrue(guardada.exito());
        assertEquals(o, guardada.valor());

        ResultadoOperaciones<List<ResumenOperacion>> lista = gestor.listar(null);
        assertTrue(lista.exito());
        assertEquals(List.of(o.resumen()), lista.valor());

        String peticionGuardar = servidor.peticiones.get(0);
        assertTrue(peticionGuardar.startsWith("GUARDAR_OPERACION;recepcion1;;ALTA_PACIENTE;2;"), peticionGuardar);
        assertFalse(peticionGuardar.contains("telefono"));
        assertEquals(ProtocoloOperaciones.peticionListar("recepcion1", null), servidor.peticiones.get(1));
    }

    @Test
    @DisplayName("CP-CU22-176: sin servidor el gestor informa de la falta de conexión (CEI-34, FA-07)")
    void sinServidor() throws IOException {
        int puertoLibre;
        try (ServerSocket libre = new ServerSocket(0)) {
            puertoLibre = libre.getLocalPort();
        }
        GestorOperacionesCliente gestor = new GestorOperacionesCliente(
                new ServicioOperacionesSocket("localhost", puertoLibre, ESPERA_MS), "recepcion1");
        ResultadoOperaciones<OperacionEnCurso> r = gestor.guardar(null, TipoOperacion.ALTA_PACIENTE,
                Map.of("dni", "12345678Z"));
        assertFalse(r.exito());
        assertTrue(r.sinConexion());
        assertEquals("No hay conexión con el servidor. Comprueba que está en marcha e inténtalo de nuevo.",
                r.mensaje());
    }

    @Test
    @DisplayName("CP-CU22-177: si el servidor cierra sin responder → SIN_CONEXION (CEI-34, FA-07)")
    void servidorCierraSinResponder() throws IOException {
        servidor = new ServidorDePrueba(ServidorDePrueba.CERRAR);
        ExcepcionServicioOperaciones e = assertThrows(ExcepcionServicioOperaciones.class,
                () -> conectar().recuperar("recepcion1", 4));
        assertEquals(CodigoError.SIN_CONEXION, e.codigo());
    }

    @Test
    @DisplayName("CP-CU22-178: una respuesta mal formada → RESPUESTA_NO_VALIDA (CEI-33)")
    void respuestaMalFormada() throws IOException {
        servidor = new ServidorDePrueba("HOLA", "OK;x");
        ServicioOperacionesSocket servicio = conectar();
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioOperaciones.class,
                () -> servicio.recuperar("recepcion1", 4)).codigo());
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioOperaciones.class,
                () -> servicio.listar("recepcion1", null)).codigo());
    }

    @Test
    @DisplayName("CP-CU22-180: en modo memoria, confirmar un alta sin teléfono → CAMPO_OBLIGATORIO;telefono y sigue EN_CURSO (CEI-37)")
    void memoriaConfirmarSinTelefono() {
        ServicioOperacionesEnMemoria memoria = new ServicioOperacionesEnMemoria(
                Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC));
        long id = memoria.guardar("recepcion1", null, TipoOperacion.ALTA_PACIENTE, Map.of("dni", "12345678Z",
                "tarjetaSanitaria", "ABCD123456789012", "nombre", "Ana", "apellidos", "López")).id();
        ExcepcionServicioOperaciones e = assertThrows(ExcepcionServicioOperaciones.class,
                () -> memoria.confirmar("recepcion1", id));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
        assertEquals("telefono", e.detalle());
        assertEquals(EstadoOperacion.EN_CURSO, memoria.recuperar("recepcion1", id).estado());
    }
}

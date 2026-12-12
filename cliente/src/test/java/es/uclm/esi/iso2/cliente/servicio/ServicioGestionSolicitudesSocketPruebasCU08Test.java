package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloGestionSolicitudes;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU08 (DEC-052, DEC-039 y DEC-124) sobre el servicio por sockets. */
class ServicioGestionSolicitudesSocketPruebasCU08Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 11, 9, 0);
    private static final int ESPERA_MS = 2000;
    private static final String MEDICO = "medico1";

    private ServidorDePrueba servidor;

    @AfterEach
    void cerrar() throws IOException {
        if (servidor != null) {
            servidor.close();
        }
    }

    private ServicioGestionSolicitudesSocket conectar() {
        return new ServicioGestionSolicitudesSocket("localhost", servidor.puerto(), ESPERA_MS);
    }

    private static Solicitud solicitud(long id, EstadoSolicitud estado, Long idCita) {
        return new Solicitud(id, "12345678Z", MEDICO, 1, "Dolor torácico", "Descartar neumonía",
                Prioridad.URGENTE, FECHA, estado, idCita);
    }

    private static Cita cita() {
        return new Cita(3, "12345678Z", 1, 1, FECHA.plusDays(2), 30, EstadoCita.PROGRAMADA, "");
    }

    @Test
    @DisplayName("CP-CU08-72: Por socket llega el detalle sin cita (CEV-35)")
    void cp72DetalleSinCita() throws IOException {
        DetalleSolicitud detalle = DetalleSolicitud.sinCita(solicitud(1, EstadoSolicitud.PENDIENTE_DE_CITAR, null),
                "Radiografía de tórax");
        servidor = new ServidorDePrueba(ProtocoloGestionSolicitudes.respuestaDetalle(detalle));

        assertEquals(detalle, conectar().obtenerDetalle(MEDICO, 1));
        assertEquals("OBTENER_DETALLE_SOLICITUD;medico1;1", servidor.peticiones.get(0));
    }

    @Test
    @DisplayName("CP-CU08-73: Por socket llega el detalle con cita y recurso (CEV-36)")
    void cp73DetalleConCita() throws IOException {
        DetalleSolicitud detalle = new DetalleSolicitud(solicitud(2, EstadoSolicitud.CITADA, 3L),
                "Radiografía de tórax", cita(), "Sala de rayos X 1");
        servidor = new ServidorDePrueba(ProtocoloGestionSolicitudes.respuestaDetalle(detalle));

        DetalleSolicitud leido = conectar().obtenerDetalle(MEDICO, 2);

        assertEquals(detalle, leido);
        assertEquals(cita(), leido.cita());
    }

    @Test
    @DisplayName("CP-CU08-74: Por socket llega la solicitud cancelada (CEV-37)")
    void cp74Cancelar() throws IOException {
        Solicitud cancelada = solicitud(8, EstadoSolicitud.CANCELADA, null);
        servidor = new ServidorDePrueba(ProtocoloSolicitudes.respuestaOk(cancelada));

        assertEquals(cancelada, conectar().cancelar(MEDICO, 8));
        assertEquals("CANCELAR_SOLICITUD;medico1;8", servidor.peticiones.get(0));
    }

    @Test
    @DisplayName("CP-CU08-75: Una respuesta de error conserva código y detalle (CEI-37)")
    void cp75RespuestaDeError() throws IOException {
        servidor = new ServidorDePrueba(ProtocoloSolicitudes.respuestaError(
                CodigoError.SOLICITUD_NO_ENCONTRADA, null));

        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> conectar().obtenerDetalle(MEDICO, 9));

        assertEquals(CodigoError.SOLICITUD_NO_ENCONTRADA, e.codigo());
    }

    @Test
    @DisplayName("CP-CU08-76: Una respuesta que no sigue el protocolo es RESPUESTA_NO_VALIDA (CEI-38)")
    void cp76RespuestaNoValida() throws IOException {
        servidor = new ServidorDePrueba("HOLA");

        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> conectar().obtenerDetalle(MEDICO, 1));

        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
    }

    @Test
    @DisplayName("CP-CU08-77: Si el servidor cierra sin responder es SIN_CONEXION (CEI-39, FA-08)")
    void cp77ServidorCierra() throws IOException {
        servidor = new ServidorDePrueba(ServidorDePrueba.CERRAR);

        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> conectar().cancelar(MEDICO, 1));

        assertEquals(CodigoError.SIN_CONEXION, e.codigo());
    }

    @Test
    @DisplayName("CP-CU08-78: Un detalle al que le falta un campo es RESPUESTA_NO_VALIDA (CEI-40)")
    void cp78DetalleIncompleto() throws IOException {
        DetalleSolicitud detalle = DetalleSolicitud.sinCita(solicitud(1, EstadoSolicitud.PENDIENTE_DE_CITAR, null),
                "Radiografía de tórax");
        String completa = ProtocoloGestionSolicitudes.respuestaDetalle(detalle);
        List<String> campos = Protocolo.descomponer(completa);
        servidor = new ServidorDePrueba(Protocolo.componer(campos.subList(0, campos.size() - 1)));

        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> conectar().obtenerDetalle(MEDICO, 1));

        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
    }

    @Test
    @DisplayName("CP-CU08-79: Una cita con datos no válidos es RESPUESTA_NO_VALIDA (CEI-41)")
    void cp79CitaNoValida() throws IOException {
        DetalleSolicitud detalle = new DetalleSolicitud(solicitud(2, EstadoSolicitud.CITADA, 3L),
                "Radiografía de tórax", cita(), "Sala de rayos X 1");
        List<String> campos = Protocolo.descomponer(
                ProtocoloGestionSolicitudes.respuestaDetalle(detalle));
        campos.set(1 + ProtocoloGestionSolicitudes.CAMPOS_DETALLE_SIN_CITA, "x");
        servidor = new ServidorDePrueba(Protocolo.componer(campos));

        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> conectar().obtenerDetalle(MEDICO, 2));

        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
    }

    @Test
    @DisplayName("CP-CU08-80: Listar tipos de prueba delega en CU06 (CEV-38)")
    void cp80ListarTipos() throws IOException {
        List<TipoPrueba> tipos = List.of(new TipoPrueba(1, "Radiografía de tórax", 15));
        servidor = new ServidorDePrueba(ProtocoloSolicitudes.respuestaTiposActivos(tipos));

        assertEquals(tipos, conectar().listarTiposPrueba());
    }

    @Test
    @DisplayName("CP-CU08-81: Buscar solicitudes delega en CU06 (CEV-39)")
    void cp81Buscar() throws IOException {
        List<Solicitud> lista = List.of(solicitud(1, EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        servidor = new ServidorDePrueba(ProtocoloSolicitudes.respuestaSolicitudes(lista));

        assertEquals(lista, conectar().buscar(MEDICO, FiltroSolicitudes.SIN_FILTROS));
    }

    @Test
    @DisplayName("CP-CU08-82: Sin servidor se informa de SIN_CONEXION (CEI-42, FA-08)")
    void cp82SinServidor() throws IOException {
        int puertoLibre;
        try (ServerSocket libre = new ServerSocket(0)) {
            puertoLibre = libre.getLocalPort();
        }
        ServicioGestionSolicitudesSocket servicio = new ServicioGestionSolicitudesSocket(
                "localhost", puertoLibre, ESPERA_MS);

        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicio.obtenerDetalle(MEDICO, 1));

        assertEquals(CodigoError.SIN_CONEXION, e.codigo());
    }

    @Test
    @DisplayName("CP-CU08-83: El servicio conserva host y puerto (CEV-40)")
    void cp83HostYPuerto() throws IOException {
        servidor = new ServidorDePrueba();
        ServicioGestionSolicitudesSocket servicio = new ServicioGestionSolicitudesSocket(
                "localhost", servidor.puerto(), ESPERA_MS);

        assertEquals("localhost", servicio.host());
        assertEquals(servidor.puerto(), servicio.puerto());
    }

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
}

package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionNotificaciones;
import es.uclm.esi.iso2.cliente.servicio.ServicioNotificaciones;
import es.uclm.esi.iso2.cliente.servicio.ServicioNotificacionesEnMemoria;
import es.uclm.esi.iso2.cliente.servicio.ServicioNotificacionesSocket;
import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloNotificaciones;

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
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas cruzadas del CU02 en el cliente (DEC-052, DEC-096), diseñadas con la skill
 * {@code pruebas-cu}: clases de equivalencia, valores límite y combinación Each Use con aislamiento
 * de inválidas. Casos {@code CP-CU02-09..10} y {@code CP-CU02-25..29}.
 */
class GestorNotificacionesClientePruebasCU02Test {

    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-07T11:00:00Z"), ZoneOffset.UTC);

    @Test
    @DisplayName("CP-CU02-09: Listar notificaciones de paciente sin avisos devuelve lista vacía y mensaje informativo (CEV-9, CEV-13, FA-07)")
    void cp09ListarSinNotificaciones() {
        ServicioNotificacionesEnMemoria memoria = ServicioNotificacionesEnMemoria.conDatosDeEjemplo();
        GestorNotificacionesCliente gestor = new GestorNotificacionesCliente(memoria,
                ServicioNotificacionesEnMemoria.PACIENTE_SIN_NOTIFICACIONES);

        ResultadoNotificaciones<List<Notificacion>> r = gestor.listar();

        assertTrue(r.exito());
        assertTrue(r.valor().isEmpty());
        assertEquals(MensajesNotificaciones.SIN_NOTIFICACIONES, r.mensaje());
    }

    @Test
    @DisplayName("CP-CU02-10: Listar, abrir y formatear notificaciones en memoria distingue no leídas de leídas (CEV-9, CEV-10, CEV-12)")
    void cp10ListarAbrirYFormatearEnMemoria() {
        ServicioNotificacionesEnMemoria memoria = ServicioNotificacionesEnMemoria.conDatosDeEjemplo();
        GestorNotificacionesCliente gestor = new GestorNotificacionesCliente(memoria, " 12345678z ");

        ResultadoNotificaciones<List<Notificacion>> listado = gestor.listar();
        assertTrue(listado.exito());
        assertEquals(3, listado.valor().size());
        Notificacion primera = listado.valor().get(0);
        assertTrue(FormatosNotificaciones.sinLeer(primera));
        assertEquals("Recordatorio de tu cita", primera.asunto());
        assertEquals("Recordatorio de cita", FormatosNotificaciones.tipo(primera.tipo()));
        assertEquals("Sin leer", FormatosNotificaciones.estado(primera.estado()));
        assertEquals("—", FormatosNotificaciones.fechaHora(null));

        ResultadoNotificaciones<Notificacion> abierta = gestor.abrir(primera.id());
        assertTrue(abierta.exito());
        assertEquals(EstadoNotificacion.LEIDA, abierta.valor().estado());
        assertFalse(FormatosNotificaciones.sinLeer(abierta.valor()));
        assertEquals("Leída", FormatosNotificaciones.estado(abierta.valor().estado()));
    }

    @ParameterizedTest(name = "CP-CU02-25: Gestor cliente con DNI nulo/vacío [{0}] -> CAMPO_OBLIGATORIO (dni)")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("CP-CU02-25: Listar o abrir sin DNI falla en cliente sin llamar al servidor (CEI-12)")
    void cp25ClienteSinDni(String dni) {
        ServicioNotificaciones prohibido = new ServicioNotificaciones() {
            @Override
            public List<Notificacion> listar(String d) {
                throw new AssertionError("No debe llamar al servidor");
            }

            @Override
            public Notificacion abrir(String d, long id) {
                throw new AssertionError("No debe llamar al servidor");
            }
        };
        GestorNotificacionesCliente gestor = new GestorNotificacionesCliente(prohibido, dni);

        ResultadoNotificaciones<List<Notificacion>> r1 = gestor.listar();
        ResultadoNotificaciones<Notificacion> r2 = gestor.abrir(1L);

        assertFalse(r1.exito());
        assertEquals(Optional.of(ProtocoloNotificaciones.CAMPO_DNI), r1.campo());
        assertEquals("Falta el campo obligatorio «DNI/NIE».", r1.mensaje());
        assertFalse(r2.exito());
        assertEquals(Optional.of(ProtocoloNotificaciones.CAMPO_DNI), r2.campo());
    }

    @Test
    @DisplayName("CP-CU02-26 / CP-CU02-27: Abrir notificación inexistente o de otro paciente devuelve NOTIFICACION_NO_ENCONTRADA sin revelar existencia (CEI-13, CEI-14, RN-07, FA-08)")
    void cp26Y27AbrirInexistenteOAjenaEnMemoria() {
        Notificacion ajena = Notificacion.nueva("X1234567L", TipoNotificacion.INFORME_DISPONIBLE, 9,
                "Informe", "Disponible", LocalDateTime.of(2026, 12, 7, 10, 0));
        ServicioNotificacionesEnMemoria memoria = new ServicioNotificacionesEnMemoria(
                java.util.Map.of("X1234567L", List.of(new Notificacion(50, ajena.dniPaciente(), ajena.tipo(),
                        ajena.idOrigen(), ajena.asunto(), ajena.mensaje(), EstadoNotificacion.ENVIADA, 1,
                        ajena.fechaCreacion(), ajena.fechaCreacion(), null))),
                RELOJ);
        GestorNotificacionesCliente gestor = new GestorNotificacionesCliente(memoria, "12345678Z");

        ResultadoNotificaciones<Notificacion> rInexistente = gestor.abrir(999L);
        ResultadoNotificaciones<Notificacion> rAjena = gestor.abrir(50L);

        for (ResultadoNotificaciones<Notificacion> r : List.of(rInexistente, rAjena)) {
            assertFalse(r.exito());
            assertEquals("Esa notificación no está entre las tuyas.", r.mensaje());
            assertTrue(r.campo().isEmpty());
        }
    }

    @Test
    @DisplayName("CP-CU02-28: Puerto cerrado produce SIN_CONEXION y sinConexion=true en gestor (CEI-15, FA-09)")
    void cp28SinConexionPorSocket() throws IOException {
        int puertoLibre;
        try (ServerSocket ss = new ServerSocket(0)) {
            puertoLibre = ss.getLocalPort();
        }
        ServicioNotificacionesSocket socket = new ServicioNotificacionesSocket("localhost", puertoLibre, 1000);
        GestorNotificacionesCliente gestor = new GestorNotificacionesCliente(socket, "12345678Z");

        ResultadoNotificaciones<List<Notificacion>> r = gestor.listar();

        assertFalse(r.exito());
        assertTrue(r.sinConexion());
        assertTrue(r.mensaje().toLowerCase().contains("conexión"));
    }

    @Test
    @DisplayName("CP-CU02-29: Respuesta de protocolo mal formada en socket produce RESPUESTA_NO_VALIDA (CEI-16, DEC-106)")
    void cp29RespuestaMalFormadaPorSocket() throws IOException {
        try (ServerSocket servidor = new ServerSocket(0)) {
            Thread hilo = new Thread(() -> {
                try (Socket s = servidor.accept();
                     BufferedReader in = new BufferedReader(
                             new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                     PrintWriter out = new PrintWriter(
                             new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)) {
                    in.readLine();
                    out.println("OK;1;2");
                } catch (IOException ignored) {
                }
            });
            hilo.setDaemon(true);
            hilo.start();

            ServicioNotificacionesSocket socket = new ServicioNotificacionesSocket("localhost", servidor.getLocalPort(),
                    2000);
            ExcepcionNotificaciones ex = assertThrows(ExcepcionNotificaciones.class,
                    () -> socket.abrir("12345678Z", 1L));
            assertEquals(CodigoError.RESPUESTA_NO_VALIDA, ex.codigo());
        }
    }
}

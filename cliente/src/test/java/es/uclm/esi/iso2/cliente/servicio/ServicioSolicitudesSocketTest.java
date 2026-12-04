package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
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
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class ServicioSolicitudesSocketTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 26, 9, 30);
    private static final Solicitud SOLICITUD = new Solicitud(7, "12345678Z", "medico1", 4, "Dolor",
            "Just", Prioridad.URGENTE, FECHA, EstadoSolicitud.PENDIENTE_DE_CITAR, null);
    private static final DatosSolicitud DATOS =
            new DatosSolicitud("12345678Z", 4, "Dolor", "Just", Prioridad.URGENTE);
    private static final TipoPrueba TIPO =
            new TipoPrueba(4, "TAC craneal", 30, "Retirar objetos metálicos", true, true, true);

    private ServerSocket servidor;
    private final CompletableFuture<String> peticionRecibida = new CompletableFuture<>();

    private ServicioSolicitudesSocket servicioQueResponde(String respuesta) throws IOException {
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
        return new ServicioSolicitudesSocket("localhost", servidor.getLocalPort(), 2000);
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
    void listarTiposActivos() throws Exception {
        ServicioSolicitudesSocket servicio = servicioQueResponde(
                ProtocoloSolicitudes.respuestaTiposActivos(List.of(TIPO)));
        assertEquals(List.of(TIPO), servicio.listarTiposPruebaActivos());
        assertEquals(ProtocoloSolicitudes.peticionListarTiposActivos(), peticion());
    }

    @Test
    void crear() throws Exception {
        ServicioSolicitudesSocket servicio = servicioQueResponde(
                ProtocoloSolicitudes.respuestaOk(SOLICITUD));
        assertEquals(SOLICITUD, servicio.crear("medico1", DATOS));
        assertEquals(ProtocoloSolicitudes.peticionCrear("medico1", DATOS), peticion());
    }

    @Test
    void obtener() throws Exception {
        ServicioSolicitudesSocket servicio = servicioQueResponde(
                ProtocoloSolicitudes.respuestaOk(SOLICITUD));
        assertEquals(SOLICITUD, servicio.obtener("medico1", 7));
        assertEquals("OBTENER_SOLICITUD;medico1;7", peticion());
    }

    @Test
    void buscar() throws Exception {
        ServicioSolicitudesSocket servicio = servicioQueResponde(
                ProtocoloSolicitudes.respuestaSolicitudes(List.of(SOLICITUD)));
        assertEquals(List.of(SOLICITUD), servicio.buscar("medico1", FiltroSolicitudes.SIN_FILTROS));
        assertEquals("BUSCAR_SOLICITUDES;medico1;;;;", peticion());
    }

    @Test
    void hostYPuerto() {
        ServicioSolicitudesSocket servicio = new ServicioSolicitudesSocket("servidor", 6000);
        assertEquals("servidor", servicio.host());
        assertEquals(6000, servicio.puerto());
    }

    @Test
    void erroresDelServidor() throws Exception {
        ExcepcionServicioSolicitudes conDetalle = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicioQueResponde("ERROR;TIPO_PRUEBA_INACTIVO;idTipoPrueba")
                        .obtener("medico1", 7));
        assertEquals(CodigoError.TIPO_PRUEBA_INACTIVO, conDetalle.codigo());
        assertEquals("idTipoPrueba", conDetalle.detalle());

        cerrar();
        ExcepcionServicioSolicitudes sinDetalle = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicioQueResponde("ERROR;SOLICITUD_NO_ENCONTRADA").obtener("medico1", 7));
        assertEquals(CodigoError.SOLICITUD_NO_ENCONTRADA, sinDetalle.codigo());
        assertNull(sinDetalle.detalle());
    }

    @Test
    void respuestasQueNoSiguenElProtocolo() throws Exception {
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicioQueResponde("HOLA").obtener("medico1", 7)).codigo());

        cerrar();
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicioQueResponde("OK;1;2").obtener("medico1", 7)).codigo());

        cerrar();
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicioQueResponde("ERROR;NO_EXISTE").obtener("medico1", 7)).codigo());
    }

    @Test
    void sinConexion() throws Exception {
        ServicioSolicitudesSocket servicio = servicioQueResponde(null);
        assertEquals(CodigoError.SIN_CONEXION, assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicio.obtener("medico1", 7)).codigo());

        cerrar();
        ServicioSolicitudesSocket cerrado = new ServicioSolicitudesSocket("localhost",
                servidor.getLocalPort(), 500);
        assertEquals(CodigoError.SIN_CONEXION, assertThrows(ExcepcionServicioSolicitudes.class,
                () -> cerrado.obtener("medico1", 7)).codigo());
    }
}

package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConfiguracion;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Prueba el servicio de configuración por sockets contra un servidor falso que responde una línea fija. */
class ServicioConfiguracionSocketTest {

    private static final TipoPrueba TIPO = new TipoPrueba(4, "TAC craneal", 30, "Retirar objetos", true, true, true);

    private ServerSocket servidor;
    private final CompletableFuture<String> peticionRecibida = new CompletableFuture<>();

    private ServicioConfiguracionSocket servicioQueResponde(String respuesta) throws IOException {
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
        return new ServicioConfiguracionSocket("localhost", servidor.getLocalPort(), 2000);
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
    @DisplayName("tiposPrueba envía LISTAR_TODOS_TIPOS_PRUEBA y lee la lista")
    void listar() throws Exception {
        ServicioConfiguracionSocket servicio = servicioQueResponde(ProtocoloConfiguracion.respuestaTipos(List.of(TIPO)));
        assertEquals(List.of(TIPO), servicio.tiposPrueba());
        assertEquals("LISTAR_TODOS_TIPOS_PRUEBA", peticion());
        assertEquals("localhost", servicio.host());
    }

    @Test
    @DisplayName("crearTipo envía CREAR_TIPO_PRUEBA y lee el tipo")
    void crear() throws Exception {
        ServicioConfiguracionSocket servicio = servicioQueResponde(ProtocoloConfiguracion.respuestaTipo(TIPO));
        assertEquals(TIPO, servicio.crearTipo("TAC craneal", 30, "Retirar objetos", true, true));
        assertEquals("CREAR_TIPO_PRUEBA;TAC craneal;30;Retirar objetos;true;true", peticion());
    }

    @Test
    @DisplayName("modificarTipo envía MODIFICAR_TIPO_PRUEBA y lee el tipo")
    void modificar() throws Exception {
        ServicioConfiguracionSocket servicio = servicioQueResponde(ProtocoloConfiguracion.respuestaTipo(TIPO));
        assertEquals(TIPO, servicio.modificarTipo(4, "TAC craneal", 30, "Retirar objetos", true, true));
        assertEquals("MODIFICAR_TIPO_PRUEBA;4;TAC craneal;30;Retirar objetos;true;true", peticion());
    }

    @Test
    @DisplayName("cambiarEstadoTipo envía CAMBIAR_ESTADO_TIPO_PRUEBA y lee el tipo")
    void estado() throws Exception {
        ServicioConfiguracionSocket servicio = servicioQueResponde(ProtocoloConfiguracion.respuestaTipo(TIPO));
        assertEquals(TIPO, servicio.cambiarEstadoTipo(4, false));
        assertEquals("CAMBIAR_ESTADO_TIPO_PRUEBA;4;false", peticion());
    }

    @Test
    @DisplayName("horario envía OBTENER_HORARIO y lee los tramos")
    void horario() throws Exception {
        List<TramoSemanal> horario = List.of(new TramoSemanal(1, LocalTime.of(8, 0), LocalTime.of(20, 0)));
        ServicioConfiguracionSocket servicio = servicioQueResponde(ProtocoloConfiguracion.respuestaHorario(horario));
        assertEquals(horario, servicio.horario());
        assertEquals("OBTENER_HORARIO", peticion());
    }

    @Test
    @DisplayName("guardarHorarioDia envía GUARDAR_HORARIO_DIA con los tramos y lee el horario")
    void guardarHorario() throws Exception {
        List<TramoSemanal> horario = List.of(new TramoSemanal(2, LocalTime.of(9, 0), LocalTime.of(13, 0)));
        ServicioConfiguracionSocket servicio = servicioQueResponde(ProtocoloConfiguracion.respuestaHorario(horario));
        assertEquals(horario, servicio.guardarHorarioDia(2,
                List.of(new TramoHorario(LocalTime.of(9, 0), LocalTime.of(13, 0)))));
        assertEquals("GUARDAR_HORARIO_DIA;2;1;09:00;13:00", peticion());
    }

    @Test
    @DisplayName("Respuesta ERROR → excepción con código y detalle")
    void error() throws Exception {
        ServicioConfiguracionSocket servicio = servicioQueResponde("ERROR;HORARIO_SOLAPADO;tramos");
        ExcepcionServicioConfiguracion e = assertThrows(ExcepcionServicioConfiguracion.class,
                () -> servicio.guardarHorarioDia(1, List.of()));
        assertEquals(CodigoError.HORARIO_SOLAPADO, e.codigo());
        assertEquals("tramos", e.detalle());
    }

    @Test
    @DisplayName("ERROR;TIPO_PRUEBA_DUPLICADO → excepción con ese código y sin detalle")
    void duplicado() throws Exception {
        ServicioConfiguracionSocket servicio = servicioQueResponde("ERROR;TIPO_PRUEBA_DUPLICADO");
        ExcepcionServicioConfiguracion e = assertThrows(ExcepcionServicioConfiguracion.class,
                () -> servicio.crearTipo("TAC craneal", 30, "", false, false));
        assertEquals(CodigoError.TIPO_PRUEBA_DUPLICADO, e.codigo());
        assertEquals(null, e.detalle());
    }

    @Test
    @DisplayName("Respuesta mal formada o línea rara → RESPUESTA_NO_VALIDA")
    void respuestaMalFormada() throws Exception {
        ServicioConfiguracionSocket servicio = servicioQueResponde("OK;2;1");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA,
                assertThrows(ExcepcionServicioConfiguracion.class, servicio::tiposPrueba).codigo());
    }

    @Test
    @DisplayName("Línea sin formato de respuesta → RESPUESTA_NO_VALIDA")
    void lineaRara() throws Exception {
        ServicioConfiguracionSocket servicio = servicioQueResponde("HOLA");
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA,
                assertThrows(ExcepcionServicioConfiguracion.class, servicio::horario).codigo());
    }

    @Test
    @DisplayName("El servidor cierra sin responder → SIN_CONEXION")
    void cierraSinResponder() throws Exception {
        ServicioConfiguracionSocket servicio = servicioQueResponde(null);
        assertEquals(CodigoError.SIN_CONEXION,
                assertThrows(ExcepcionServicioConfiguracion.class, servicio::tiposPrueba).codigo());
    }

    @Test
    @DisplayName("No hay nadie escuchando → SIN_CONEXION")
    void sinServidor() throws Exception {
        ServerSocket libre = new ServerSocket(0);
        int puerto = libre.getLocalPort();
        libre.close();
        ServicioConfiguracionSocket servicio = new ServicioConfiguracionSocket("localhost", puerto, 500);
        assertEquals(CodigoError.SIN_CONEXION,
                assertThrows(ExcepcionServicioConfiguracion.class, servicio::tiposPrueba).codigo());
        assertEquals(puerto, servicio.puerto());
    }
}

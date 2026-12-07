package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformes;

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
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Prueba el servicio por sockets contra un servidor falso que responde una línea fija. */
class ServicioInformesSocketTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 26, 12, 30);
    private static final Informe INFORME = new Informe(7, 3, "12345678Z", "MED1", "h", "c",
            EstadoInforme.BORRADOR, FECHA, null);
    private static final ImagenDiagnostica IMAGEN = new ImagenDiagnostica(2, 3, "rx.png", FormatoImagen.PNG, 3, FECHA);

    private ServerSocket servidor;
    private final CompletableFuture<String> peticionRecibida = new CompletableFuture<>();

    private ServicioInformesSocket servicioQueResponde(String respuesta) throws IOException {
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
        return new ServicioInformesSocket("localhost", servidor.getLocalPort(), "MED1", 2000);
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

    @Test
    void crearEnviaLaPeticionYLeeElInforme() throws Exception {
        ServicioInformesSocket servicio = servicioQueResponde(ProtocoloInformes.respuestaOk(INFORME));
        assertEquals(INFORME, servicio.crear(3, "h", "c"));
        assertEquals("CREAR_INFORME;MED1;3;h;c", peticion());
        assertEquals("localhost", servicio.host());
        assertEquals(servidor.getLocalPort(), servicio.puerto());
    }

    @Test
    void editarEnviaLaPeticion() throws Exception {
        ServicioInformesSocket servicio = servicioQueResponde(ProtocoloInformes.respuestaOk(INFORME));
        assertEquals(INFORME, servicio.editar(7, "h", "c"));
        assertEquals("EDITAR_INFORME;MED1;7;h;c", peticion());
    }

    @Test
    void finalizarEnviaLaPeticion() throws Exception {
        ServicioInformesSocket servicio = servicioQueResponde(ProtocoloInformes.respuestaOk(INFORME));
        assertEquals(INFORME, servicio.finalizar(7));
        assertEquals("FINALIZAR_INFORME;MED1;7", peticion());
    }

    @Test
    void obtenerEnviaLaPeticion() throws Exception {
        ServicioInformesSocket servicio = servicioQueResponde(ProtocoloInformes.respuestaOk(INFORME));
        assertEquals(INFORME, servicio.obtener(7));
        assertEquals("OBTENER_INFORME;MED1;7", peticion());
    }

    @Test
    void buscarEnviaLosFiltrosYLeeLaLista() throws Exception {
        ServicioInformesSocket servicio = servicioQueResponde(ProtocoloInformes.respuestaOkInformes(List.of(INFORME)));
        List<Informe> lista = servicio.buscar(new FiltroInformes("12345678Z", 3L, LocalDate.of(2026, 11, 1), null,
                EstadoInforme.BORRADOR));
        assertEquals(List.of(INFORME), lista);
        assertEquals("BUSCAR_INFORMES;MED1;12345678Z;3;2026-11-01;;BORRADOR", peticion());
    }

    @Test
    void subirImagenCodificaElContenido() throws Exception {
        ServicioInformesSocket servicio = servicioQueResponde(ProtocoloInformes.respuestaOk(IMAGEN));
        assertEquals(IMAGEN, servicio.subirImagen(3, "rx.png", FormatoImagen.PNG, new byte[] {1, 2, 3}));
        assertEquals("SUBIR_IMAGEN;MED1;3;rx.png;PNG;AQID", peticion());
    }

    @Test
    void listarImagenes() throws Exception {
        ServicioInformesSocket servicio = servicioQueResponde(ProtocoloInformes.respuestaOkImagenes(List.of(IMAGEN)));
        assertEquals(List.of(IMAGEN), servicio.listarImagenes(3));
        assertEquals("LISTAR_IMAGENES;MED1;3", peticion());
    }

    @Test
    void obtenerImagenConContenido() throws Exception {
        ServicioInformesSocket servicio = servicioQueResponde(
                ProtocoloInformes.respuestaOk(IMAGEN, new byte[] {1, 2, 3}));
        ImagenConContenido leida = servicio.obtenerImagen(2);
        assertEquals(IMAGEN, leida.imagen());
        assertArrayEquals(new byte[] {1, 2, 3}, leida.contenido());
        assertEquals("OBTENER_IMAGEN;MED1;2", peticion());
    }

    @Test
    void errorConDetalle() throws Exception {
        ServicioInformesSocket servicio = servicioQueResponde(
                Protocolo.respuestaErrorConDetalle(CodigoError.INFORME_YA_EXISTE, "12"));
        ExcepcionInformes e = assertThrows(ExcepcionInformes.class, () -> servicio.crear(3, "h", "c"));
        assertEquals(CodigoError.INFORME_YA_EXISTE, e.codigo());
        assertEquals("12", e.detalle());
    }

    @Test
    void errorSinDetalle() throws Exception {
        ServicioInformesSocket servicio = servicioQueResponde(Protocolo.respuestaErrorConDetalle(CodigoError.PRUEBA_NO_REALIZADA, null));
        ExcepcionInformes e = assertThrows(ExcepcionInformes.class, () -> servicio.crear(3, "h", "c"));
        assertEquals(CodigoError.PRUEBA_NO_REALIZADA, e.codigo());
        assertEquals(null, e.detalle());
    }

    @Test
    void respuestaQueNoSigueElProtocolo() throws Exception {
        ServicioInformesSocket servicio = servicioQueResponde("HOLA");
        ExcepcionInformes e = assertThrows(ExcepcionInformes.class, () -> servicio.obtener(1));
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
    }

    @Test
    void respuestaOkConDatosIncorrectos() throws Exception {
        ServicioInformesSocket servicio = servicioQueResponde("OK;1;2");
        ExcepcionInformes e = assertThrows(ExcepcionInformes.class, () -> servicio.obtener(1));
        assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
    }

    @Test
    void servidorQueNoResponde() throws Exception {
        ServicioInformesSocket servicio = servicioQueResponde(null);
        ExcepcionInformes e = assertThrows(ExcepcionInformes.class, () -> servicio.obtener(1));
        assertEquals(CodigoError.SIN_CONEXION, e.codigo());
    }

    @Test
    void sinServidor() throws Exception {
        int puertoLibre;
        try (ServerSocket s = new ServerSocket(0)) {
            puertoLibre = s.getLocalPort();
        }
        ServicioInformesSocket servicio = new ServicioInformesSocket("localhost", puertoLibre, "MED1");
        ExcepcionInformes e = assertThrows(ExcepcionInformes.class, () -> servicio.obtener(1));
        assertEquals(CodigoError.SIN_CONEXION, e.codigo());
    }

    @Nested
    @DisplayName("CU09 — Casos de prueba Each Use en transporte TCP (ServicioInformesSocket)")
    class CasosEachUseCu09 {

        @Test
        @DisplayName("CP-CU09-19: Envío y recepción correcta de imagen con contenido Base64 por socket (CEV-27, CEV-28)")
        void cpCu0919ComunicacionPorSocket() throws Exception {
            byte[] bytes = {1, 2, 3, 4};
            ServicioInformesSocket servicio = servicioQueResponde(ProtocoloInformes.respuestaOk(IMAGEN, bytes));
            ImagenConContenido leida = servicio.obtenerImagen(2);
            assertEquals(IMAGEN, leida.imagen());
            assertArrayEquals(bytes, leida.contenido());
            assertEquals("OBTENER_IMAGEN;MED1;2", peticion());
        }

        @Test
        @DisplayName("CP-CU09-58: Respuesta mal formada del servidor produce RESPUESTA_NO_VALIDA (CEI-25)")
        void cpCu0958RespuestaMalFormada() throws Exception {
            ServicioInformesSocket servicio = servicioQueResponde("OK;1;2");
            ExcepcionInformes e = assertThrows(ExcepcionInformes.class, () -> servicio.obtener(1));
            assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
        }

        @Test
        @DisplayName("CP-CU09-60: Servidor que cierra sin responder produce SIN_CONEXION (CEI-26, FA-12)")
        void cpCu0960ServidorCierraSinResponder() throws Exception {
            ServicioInformesSocket servicio = servicioQueResponde(null);
            ExcepcionInformes e = assertThrows(ExcepcionInformes.class, () -> servicio.obtener(1));
            assertEquals(CodigoError.SIN_CONEXION, e.codigo());
        }
    }
}

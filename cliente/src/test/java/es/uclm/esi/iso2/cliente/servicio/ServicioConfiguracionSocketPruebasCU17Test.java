package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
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
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas cruzadas de CU17 (DEC-052), casos CP-CU17-71 a CP-CU17-75: el servicio de sockets del
 * cliente frente a un servidor falso que responde una línea fija (o ninguna).
 */
class ServicioConfiguracionSocketPruebasCU17Test {

    /** Servidor falso de una sola petición: guarda lo que recibe y responde {@code respuesta} (o nada si es null). */
    private static ServerSocket servidorFalso(String respuesta, AtomicReference<String> recibida) throws IOException {
        ServerSocket servidor = new ServerSocket(0);
        Thread hilo = new Thread(() -> {
            try (Socket s = servidor.accept()) {
                String linea = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8))
                        .readLine();
                recibida.set(linea);
                if (respuesta != null) {
                    new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)
                            .println(respuesta);
                }
            } catch (IOException e) {
                // el test fallará por la aserción
            }
        });
        hilo.setDaemon(true);
        hilo.start();
        return servidor;
    }

    private static ExcepcionServicioConfiguracion fallo(Executable operacion) {
        return assertThrows(ExcepcionServicioConfiguracion.class, operacion);
    }

    @Test
    @DisplayName("CP-CU17-71: servidor apagado (puerto cerrado) → SIN_CONEXION")
    void cp71ServidorApagado() throws IOException {
        int puerto;
        try (ServerSocket libre = new ServerSocket(0)) {
            puerto = libre.getLocalPort();
        }
        ServicioConfiguracionSocket servicio = new ServicioConfiguracionSocket("localhost", puerto, 1000);

        assertEquals(CodigoError.SIN_CONEXION, fallo(servicio::tiposPrueba).codigo());
    }

    @Test
    @DisplayName("CP-CU17-72: el servidor cierra la conexión sin responder → SIN_CONEXION")
    void cp72CierraSinResponder() throws IOException {
        try (ServerSocket servidor = servidorFalso(null, new AtomicReference<>())) {
            ServicioConfiguracionSocket servicio = new ServicioConfiguracionSocket("localhost", servidor.getLocalPort(), 2000);

            assertEquals(CodigoError.SIN_CONEXION, fallo(servicio::horario).codigo());
        }
    }

    @ParameterizedTest(name = "CP-CU17-73: respuesta «{0}» → RESPUESTA_NO_VALIDA")
    @ValueSource(strings = {"OK;1;x", "OK;1;1;08:00", "OK;1;1;25:00;20:00"})
    @DisplayName("CP-CU17-73: respuesta del horario que no se entiende → RESPUESTA_NO_VALIDA")
    void cp73RespuestaNoValida(String respuesta) throws IOException {
        try (ServerSocket servidor = servidorFalso(respuesta, new AtomicReference<>())) {
            ServicioConfiguracionSocket servicio = new ServicioConfiguracionSocket("localhost", servidor.getLocalPort(), 2000);

            assertEquals(CodigoError.RESPUESTA_NO_VALIDA, fallo(servicio::horario).codigo());
        }
    }

    @Test
    @DisplayName("CP-CU17-74: respuesta ERROR;HORARIO_SOLAPADO;tramos → la excepción lleva el código y el campo")
    void cp74ErrorConDetalle() throws IOException {
        try (ServerSocket servidor = servidorFalso("ERROR;HORARIO_SOLAPADO;tramos", new AtomicReference<>())) {
            ServicioConfiguracionSocket servicio = new ServicioConfiguracionSocket("localhost", servidor.getLocalPort(), 2000);

            ExcepcionServicioConfiguracion e = fallo(() -> servicio.guardarHorarioDia(1, List.of()));

            assertEquals(CodigoError.HORARIO_SOLAPADO, e.codigo());
            assertEquals("tramos", e.detalle());
        }
    }

    @Test
    @DisplayName("CP-CU17-75: crear un tipo con «;» en el nombre → envía la petición del protocolo y lee bien el tipo devuelto")
    void cp75CrearTipoPorSocket() throws IOException {
        TipoPrueba esperado = new TipoPrueba(9, "Eco; doppler", 30, "Ayuno", true, false, true);
        AtomicReference<String> recibida = new AtomicReference<>();
        try (ServerSocket servidor = servidorFalso(ProtocoloConfiguracion.respuestaTipo(esperado), recibida)) {
            ServicioConfiguracionSocket servicio = new ServicioConfiguracionSocket("localhost", servidor.getLocalPort(), 2000);

            TipoPrueba creado = servicio.crearTipo("Eco; doppler", 30, "Ayuno", true, false);

            assertEquals(esperado, creado);
            assertEquals(ProtocoloConfiguracion.peticionCrearTipo("Eco; doppler", 30, "Ayuno", true, false),
                    recibida.get());
        }
    }
}

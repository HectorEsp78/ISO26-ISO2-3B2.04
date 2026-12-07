package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.solicitudes.BaseDatosSolicitudes;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

/**
 * Prueba de integración de CU06 con el servidor completo: sockets, servicio de pacientes real de
 * CU12 sobre H2, catálogo de tipos de prueba y servicio de solicitudes.
 */
class ServidorSolicitudesTest {

    @Test
    void crearObtenerYBuscarSolicitudesPorSocket() throws Exception {
        FabricaConexiones conexiones = BaseDatosSolicitudes.nueva();

        try (Servidor servidor = Servidor.crear(0, conexiones)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

                salida.println("LISTAR_TIPOS_PRUEBA_ACTIVOS");
                assertTrue(entrada.readLine().startsWith("OK;5;"));

                salida.println("CREAR_SOLICITUD;dr.garcia;12345678Z;1;Dolor torácico;"
                        + "Descartar neumonía;URGENTE");
                assertTrue(entrada.readLine().startsWith("OK;1;12345678Z;dr.garcia;1;"));

                salida.println("OBTENER_SOLICITUD;dr.garcia;1");
                assertTrue(entrada.readLine().startsWith("OK;1;12345678Z;"));

                salida.println("BUSCAR_SOLICITUDES;dr.garcia;;;;");
                assertTrue(entrada.readLine().startsWith("OK;1;"));

                // Paciente de baja en 02_datos.sql (RN-02)
                salida.println("CREAR_SOLICITUD;dr.garcia;87654321X;1;Dolor;Descartar;URGENTE");
                assertEquals("ERROR;PACIENTE_DE_BAJA;dni", entrada.readLine());
            }
        }
    }
}

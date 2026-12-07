package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.ProtocoloPruebas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Prueba de integración de CU13 con el servidor completo: sockets, servicio de pacientes real de
 * CU12 sobre H2 y servicio de citas.
 */
class ServidorCitasTest {

    @Test
    void asignarPorSocketYCancelarCitasAlDarDeBajaAlPaciente() throws Exception {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:servidorcitas;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        // El próximo lunes a las 10:00: siempre es futuro y laborable
        String lunes = LocalDate.now().with(TemporalAdjusters.next(java.time.DayOfWeek.MONDAY)) + "T10:00";

        try (Servidor servidor = Servidor.crear(0, conexiones)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

                // Pacientes de 02_datos.sql: 12345678Z activo y 87654321X de baja
                salida.println("ASIGNAR_CITA;12345678Z;1;1;" + lunes + ";;");
                assertTrue(entrada.readLine().startsWith("OK;1;12345678Z;"));
                salida.println("ASIGNAR_CITA;87654321X;1;2;" + lunes + ";;");
                assertEquals("ERROR;PACIENTE_DE_BAJA;dni", entrada.readLine());

                // Baja del paciente (CU12): su cita pendiente pasa a CANCELADA (DEC-048)
                salida.println("BAJA_PACIENTE;12345678Z");
                assertTrue(entrada.readLine().startsWith("OK;12345678Z;"));
                salida.println("BUSCAR_CITAS;12345678Z;;;");
                assertTrue(entrada.readLine().endsWith(";CANCELADA;Baja del paciente"));
            }
        }
    }

    @Test
    void flujoCompletoSolicitudCitaYPruebaPorSocket() throws Exception {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:servidorflujo;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        String lunes = LocalDate.now().with(TemporalAdjusters.next(java.time.DayOfWeek.MONDAY)) + "T10:00";
        String martes = LocalDate.now().with(TemporalAdjusters.next(java.time.DayOfWeek.TUESDAY)) + "T11:00";

        try (Servidor servidor = Servidor.crear(0, conexiones)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

                // 1. CU06: crear solicitud
                salida.println("CREAR_SOLICITUD;MED01;12345678Z;1;Tos persistente;Descartar neumonía;URGENTE");
                String respSol = entrada.readLine();
                assertTrue(respSol.startsWith("OK;1;12345678Z;MED01;1;"), respSol);

                // 2. CU13: asignar cita enlazada a la solicitud 1 (DEC-088)
                salida.println("ASIGNAR_CITA;12345678Z;1;1;" + lunes + ";;1");
                String respCita1 = entrada.readLine();
                assertTrue(respCita1.startsWith("OK;1;12345678Z;"), respCita1);

                // 3. CU10: ver solicitudes pendientes de realizar (CU06 -> CU10 vía adaptador, DEC-090)
                salida.println(ProtocoloPruebas.peticionListarPendientes("MED01", ""));
                String respPendientes = entrada.readLine();
                assertTrue(respPendientes.startsWith("OK;1;1;12345678Z;Lucía García Martín;Radiografía de tórax;URGENTE;1;"),
                        respPendientes);

                // 4. CU13: cancelar cita 1 libera la solicitud 1 (DEC-089)
                salida.println("CANCELAR_CITA;1;Reprogramación solicitada");
                assertTrue(entrada.readLine().startsWith("OK;1;"));
                salida.println(ProtocoloPruebas.peticionListarPendientes("MED01", ""));
                assertEquals("OK;0", entrada.readLine());

                // 5. CU13: volver a asignar cita a la solicitud 1 (ahora cita 2)
                salida.println("ASIGNAR_CITA;12345678Z;1;1;" + martes + ";;1");
                assertTrue(entrada.readLine().startsWith("OK;2;12345678Z;"));

                // 6. CU10: registrar realización de la prueba → solicitud 1 pasa a REALIZADA
                salida.println(ProtocoloPruebas.peticionRegistrar("MED01", 1L,
                        LocalDateTime.now().minusMinutes(5), "Sin incidencias", List.of()));
                String respPrueba = entrada.readLine();
                assertTrue(respPrueba.startsWith("OK;1;1;12345678Z;MED01;REALIZADA;"), respPrueba);

                salida.println(ProtocoloSolicitudes.peticionObtener("MED01", 1L));
                String respSolFinal = entrada.readLine();
                assertTrue(respSolFinal.contains(";REALIZADA;2"), respSolFinal);
            }
        }
    }
}

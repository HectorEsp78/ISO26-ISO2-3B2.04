package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformes;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloNotificaciones;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Prueba de integración de CU02 con el servidor completo: sockets, H2, el planificador y la
 * conexión con CU09 (finalizar un informe avisa al paciente).
 */
class ServidorNotificacionesTest {

    @TempDir
    Path imagenes;

    @Test
    @DisplayName("CP-CU02-41: Integración CU02: finalizar un informe (CU09) genera el aviso y el paciente lo lista y lo abre por sockets")
    void avisoDeInformeDeExtremoAExtremo() throws Exception {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:servidornotificaciones;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO paciente (dni, tarjeta_sanitaria, nombre, apellidos, telefono) VALUES "
                    + "('12345678Z', 'ABCD123456789012', 'Ana', 'García', '600000000'), "
                    + "('X1234567L', 'ABCD123456789013', 'Luis', 'Pérez', '600000001')");
            st.executeUpdate("INSERT INTO prueba (id_solicitud, dni_paciente, id_medico, estado, "
                    + "fecha_hora_realizacion, fecha_registro) VALUES (1, '12345678Z', 'MEDICO1', 'REALIZADA', "
                    + "CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
        }

        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                // Sin avisos todavía
                salida.println(ProtocoloNotificaciones.peticionListar("12345678Z"));
                assertEquals("OK", entrada.readLine());

                // CU09: crear y finalizar un informe de la prueba 1 avisa al paciente (INotificador de CU02)
                salida.println(ProtocoloInformes.peticionCrear("MEDICO1", 1, "Pulmones limpios", "Normal"));
                String creado = entrada.readLine();
                assertTrue(creado.startsWith("OK;"), creado);
                long idInforme = ProtocoloInformes.informeDesdeCampos(Protocolo.descomponer(creado), 1).id();
                salida.println(ProtocoloInformes.peticionFinalizar("MEDICO1", idInforme));
                assertTrue(entrada.readLine().contains(";FINALIZADO;"));

                salida.println(ProtocoloNotificaciones.peticionListar("12345678Z"));
                List<String> campos = Protocolo.descomponer(entrada.readLine());
                assertEquals(Protocolo.OK, campos.get(0));
                List<Notificacion> lista = ProtocoloNotificaciones.listadoDesdeCampos(campos.subList(1, campos.size()));
                assertEquals(1, lista.size());
                assertEquals(EstadoNotificacion.ENVIADA, lista.get(0).estado());

                // Abrirla la pasa a LEIDA; otro paciente no puede abrirla
                salida.println(ProtocoloNotificaciones.peticionAbrir("12345678Z", lista.get(0).id()));
                List<String> abierta = Protocolo.descomponer(entrada.readLine());
                assertEquals(EstadoNotificacion.LEIDA, ProtocoloNotificaciones
                        .notificacionDesdeRespuesta(abierta.subList(1, abierta.size())).estado());
                salida.println(ProtocoloNotificaciones.peticionAbrir("X1234567L", lista.get(0).id()));
                assertEquals("ERROR;NOTIFICACION_NO_ENCONTRADA", entrada.readLine());
                salida.println(ProtocoloNotificaciones.peticionListar("X1234567L"));
                assertEquals("OK", entrada.readLine());
            }
        }
    }
}

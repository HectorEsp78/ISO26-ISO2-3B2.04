package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;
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
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Prueba de integración de CU03 con el servidor completo: sockets, H2 y la comprobación real del
 * paciente de CU12.
 */
class ServidorHistorialTest {

    @TempDir
    Path imagenes;

    @Test
    @DisplayName("Integración CU03: historial y detalle por sockets con datos en H2")
    void consultarHistorialPorSocket() throws Exception {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:servidorhistorial;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO paciente (dni, tarjeta_sanitaria, nombre, apellidos, telefono) VALUES "
                    + "('12345678Z', 'ABCD123456789012', 'Ana', 'García', '600000000')");
            st.executeUpdate("INSERT INTO tipo_prueba (id, nombre, duracion_minutos) VALUES (1, 'Radiografía de tórax', 15)");
            st.executeUpdate("INSERT INTO solicitud (id, dni_paciente, id_medico, id_tipo_prueba, indicacion_clinica, "
                    + "justificacion, prioridad, fecha_solicitud, estado) VALUES (1, '12345678Z', 'medico1', 1, 'Tos', "
                    + "'Descartar neumonía', 'ORDINARIO', '2026-09-20 10:00:00', 'REALIZADA')");
            st.executeUpdate("INSERT INTO prueba (id, id_solicitud, dni_paciente, id_medico, estado, "
                    + "fecha_hora_realizacion, observaciones, fecha_registro) VALUES (1, 1, '12345678Z', 'medico1', "
                    + "'REALIZADA', '2026-10-01 09:00:00', 'Sin incidencias', '2026-10-01 09:20:00')");
            st.executeUpdate("INSERT INTO informe (id_prueba, dni_paciente, id_medico, hallazgos, conclusion, estado, "
                    + "fecha_creacion, fecha_finalizacion) VALUES (1, '12345678Z', 'medico1', 'Pulmones limpios', "
                    + "'Normal', 'FINALIZADO', '2026-10-02 10:00:00', '2026-10-02 12:00:00')");
        }

        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                salida.println(ProtocoloHistorial.peticionConsultar("12345678Z", LocalDate.of(2026, 1, 1), null));
                List<String> campos = Protocolo.descomponer(entrada.readLine());
                assertEquals(Protocolo.OK, campos.get(0));
                List<PruebaHistorial> pruebas = ProtocoloHistorial.historialDesdeCampos(campos.subList(1, campos.size()));
                assertEquals(1, pruebas.size());
                assertEquals("Radiografía de tórax", pruebas.get(0).tipoPrueba());
                assertTrue(pruebas.get(0).informeDisponible());

                salida.println(ProtocoloHistorial.peticionObtener("12345678Z", 1));
                List<String> detalle = Protocolo.descomponer(entrada.readLine());
                DetallePruebaHistorial d = ProtocoloHistorial.detalleDesdeCampos(detalle.subList(1, detalle.size()));
                assertEquals("Normal", d.conclusion());

                salida.println(ProtocoloHistorial.peticionConsultar("11111111H", null, null));
                assertEquals("ERROR;PACIENTE_NO_ENCONTRADO", entrada.readLine());
            }
        }
    }
}

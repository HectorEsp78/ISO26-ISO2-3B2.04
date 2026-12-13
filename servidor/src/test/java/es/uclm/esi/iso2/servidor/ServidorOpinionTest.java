package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOpinion;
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
 * Prueba de integración de CU04 con el servidor completo: sockets, H2 y la comprobación real del
 * paciente de CU12.
 */
class ServidorOpinionTest {

    @TempDir
    Path imagenes;

    @Test
    @DisplayName("Integración CU04: listar pruebas, registrar incidencia y encuesta por sockets con datos en H2")
    void opinionesPorSocket() throws Exception {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:servidoropinion;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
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
        }

        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                salida.println(ProtocoloOpinion.peticionListar("12345678Z"));
                List<String> campos = Protocolo.descomponer(entrada.readLine());
                assertEquals(Protocolo.OK, campos.get(0));
                List<PruebaValorable> pruebas = ProtocoloOpinion.pruebasDesdeCampos(campos.subList(1, campos.size()));
                assertEquals(1, pruebas.size());
                assertEquals("Radiografía de tórax", pruebas.get(0).tipoPrueba());
                assertFalse(pruebas.get(0).valorada());

                salida.println(ProtocoloOpinion.peticionIncidencia("12345678Z", CategoriaIncidencia.ESPERA, 1L,
                        "Esperé una hora"));
                List<String> incidencia = Protocolo.descomponer(entrada.readLine());
                assertEquals(Protocolo.OK, incidencia.get(0));
                IncidenciaPaciente i = ProtocoloOpinion.incidenciaDesdeCampos(incidencia.subList(1, incidencia.size()));
                assertEquals(CategoriaIncidencia.ESPERA, i.categoria());
                assertEquals(1L, i.idPrueba());

                salida.println(ProtocoloOpinion.peticionEncuesta("12345678Z", 1, 5, 4, 3, "Todo bien"));
                List<String> encuesta = Protocolo.descomponer(entrada.readLine());
                EncuestaSatisfaccion e = ProtocoloOpinion.encuestaDesdeCampos(encuesta.subList(1, encuesta.size()));
                assertEquals(4, e.espera());

                salida.println(ProtocoloOpinion.peticionEncuesta("12345678Z", 1, 1, 1, 1, ""));
                assertEquals("ERROR;ENCUESTA_YA_EXISTE", entrada.readLine());

                salida.println(ProtocoloOpinion.peticionListar("12345678Z"));
                List<String> otra = Protocolo.descomponer(entrada.readLine());
                assertTrue(ProtocoloOpinion.pruebasDesdeCampos(otra.subList(1, otra.size())).get(0).valorada());

                salida.println(ProtocoloOpinion.peticionListar("11111111H"));
                assertEquals("ERROR;PACIENTE_NO_ENCONTRADO", entrada.readLine());
                salida.println(ProtocoloOpinion.peticionIncidencia("12345678Z", CategoriaIncidencia.OTRA, null, " "));
                assertEquals("ERROR;CAMPO_OBLIGATORIO;descripcion", entrada.readLine());
            }
        }
    }
}

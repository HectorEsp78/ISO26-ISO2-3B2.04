package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformes;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Prueba de integración de CU09 con el servidor completo: sockets, H2 y almacén en disco. */
class ServidorInformesTest {

    @TempDir
    Path imagenes;

    @Test
    @DisplayName("CP-CU09-19 / CP-CU09-56: Integración completa CU09 por sockets TCP, H2 y disco (CEV-27, CEV-28, CEI-23)")
    void crearFinalizarYSubirUnaImagenPorSocket() throws Exception {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:servidorinformes;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        // Prueba 1: realizada y de MEDICO1 (la crearía CU10; aquí se inserta directamente)
        try (java.sql.Connection c = conexiones.abrir(); java.sql.Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO prueba (id_solicitud, dni_paciente, id_medico, estado, "
                    + "fecha_hora_realizacion, fecha_registro) VALUES (1, '12345678Z', 'MEDICO1', 'REALIZADA', "
                    + "CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
        }
        byte[] contenido = {5, 4, 3, 2, 1};

        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                salida.println(ProtocoloInformes.peticionCrear("MEDICO1", 1, "Hallazgos", "Conclusión"));
                String creado = entrada.readLine();
                assertTrue(creado.startsWith("OK;"), creado);
                long id = ProtocoloInformes.informeDesdeCampos(Protocolo.descomponer(creado), 1).id();

                salida.println(ProtocoloInformes.peticionCrear("MEDICO1", 1, "Otra vez", "Otra"));
                assertEquals("ERROR;INFORME_YA_EXISTE;" + id, entrada.readLine());

                salida.println(ProtocoloInformes.peticionFinalizar("MEDICO1", id));
                assertTrue(entrada.readLine().contains(";FINALIZADO;"));

                salida.println(ProtocoloInformes.peticionSubirImagen("MEDICO1", 1, "torax.png", FormatoImagen.PNG,
                        contenido));
                List<String> subida = Protocolo.descomponer(entrada.readLine());
                long idImagen = ProtocoloInformes.imagenDesdeCampos(subida, 1).id();
                assertTrue(Files.exists(imagenes.resolve(idImagen + ".png")));

                salida.println(ProtocoloInformes.peticionObtenerImagen("MEDICO1", idImagen));
                List<String> leida = Protocolo.descomponer(entrada.readLine());
                assertArrayEquals(contenido, ProtocoloInformes.contenidoDesdeCampos(leida.subList(1, leida.size())));

                Files.delete(imagenes.resolve(idImagen + ".png"));
                salida.println(ProtocoloInformes.peticionObtenerImagen("MEDICO1", idImagen));
                assertEquals("ERROR;IMAGEN_NO_DISPONIBLE", entrada.readLine());
            }
        }
    }
}

package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCopiasSeguridad;
import es.uclm.esi.iso2.servidor.copiasseguridad.IVolcadorBaseDatos;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.UncheckedIOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/**
 * Prueba de integración de CU24 con el servidor completo: sockets, sesión de CU23 y H2 con el esquema
 * de MySQL. El volcado lo hace un volcador falso, porque H2 no tiene mysqldump (DEC-093 y DEC-168).
 */
class ServidorCopiasSeguridadTest {

    private static final AtomicInteger CONTADOR = new AtomicInteger();
    private static final String VOLCADO = "-- MySQL dump\nCREATE TABLE paciente (id INT);\n"
            + "-- Dump completed on 2026-12-14 23:58:00\n";

    @TempDir
    Path carpeta;

    private static FabricaConexiones baseDeDatos() {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:servidorcopias" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        return conexiones;
    }

    /** Volcador falso que escribe un volcado correcto. */
    private static void volcar(Path destino) {
        try {
            Files.writeString(destino, VOLCADO);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Test
    @DisplayName("CP-CU24-53: con sesión de administrador: lista vacía, crear una copia, verla en la lista y petición con argumentos")
    void copiasPorSocket() throws Exception {
        Path copias = carpeta.resolve("copias");
        IVolcadorBaseDatos volcador = ServidorCopiasSeguridadTest::volcar;
        try (Servidor servidor = Servidor.crear(0, baseDeDatos(), carpeta.resolve("imagenes"), true, volcador, copias)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                // Sin sesión se rechaza como el resto de operaciones (FA-09)
                salida.println(ProtocoloCopiasSeguridad.peticionCrear());
                assertEquals("ERROR;SESION_NO_VALIDA", entrada.readLine());

                salida.println("INICIAR_SESION;admin1;Radio2026!");
                String token = Protocolo.descomponer(entrada.readLine()).get(1);

                salida.println(ProtocoloAcceso.envolver(token, ProtocoloCopiasSeguridad.peticionListar()));
                assertEquals("OK;0", entrada.readLine());

                salida.println(ProtocoloAcceso.envolver(token, ProtocoloCopiasSeguridad.peticionCrear()));
                List<String> campos = Protocolo.descomponer(entrada.readLine());
                assertEquals(Protocolo.OK, campos.get(0));
                CopiaSeguridad creada = ProtocoloCopiasSeguridad.copiaDesdeCampos(campos.subList(1, campos.size()));
                assertEquals(VOLCADO.length(), creada.tamano());
                assertTrue(Files.exists(copias.resolve(creada.nombre())));

                salida.println(ProtocoloAcceso.envolver(token, ProtocoloCopiasSeguridad.peticionListar()));
                List<String> lista = Protocolo.descomponer(entrada.readLine());
                assertEquals(List.of(creada), ProtocoloCopiasSeguridad.listaDesdeCampos(lista.subList(1, lista.size())));

                salida.println(ProtocoloAcceso.envolver(token, "LISTAR_COPIAS_SEGURIDAD;x"));
                assertEquals("ERROR;PETICION_NO_VALIDA", entrada.readLine());
            }
        }
    }

    @Test
    @DisplayName("CP-CU24-66: LISTAR_COPIAS_SEGURIDAD sin sesión responde SESION_NO_VALIDA")
    void listarSinSesion() throws Exception {
        Path copias = carpeta.resolve("copias");
        try (Servidor servidor = Servidor.crear(0, baseDeDatos(), carpeta.resolve("imagenes"), true,
                ServidorCopiasSeguridadTest::volcar, copias)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                // Ejecutar
                salida.println(ProtocoloCopiasSeguridad.peticionListar());

                // Comprobar
                assertEquals("ERROR;SESION_NO_VALIDA", entrada.readLine());
            }
        }
    }

    @Test
    @DisplayName("CP-CU24-54: con la sobrecarga sin volcador, crear responde COPIA_FALLIDA;HERRAMIENTA_NO_DISPONIBLE")
    void sinVolcadorConfigurado() throws Exception {
        try (Servidor servidor = Servidor.crear(0, baseDeDatos(), carpeta.resolve("imagenes"))) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                salida.println(ProtocoloCopiasSeguridad.peticionCrear());
                assertEquals("ERROR;COPIA_FALLIDA;HERRAMIENTA_NO_DISPONIBLE", entrada.readLine());
            }
        }
        Files.deleteIfExists(Path.of(Configuracion.COPIAS_POR_DEFECTO));
    }
}

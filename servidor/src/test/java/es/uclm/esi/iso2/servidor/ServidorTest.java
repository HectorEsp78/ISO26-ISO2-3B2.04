package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.UUID;

/**
 * Casos IE-01 a IE-05 del plan de pruebas del CU12 (docs/pruebas/CU12).
 * El servidor real escucha en un puerto libre y el test hace de cliente con un socket (CA-09).
 */
class ServidorTest {

    private Servidor servidor;
    private Socket socket;
    private PrintWriter salida;
    private BufferedReader entrada;

    @BeforeEach
    void setUp() throws SQLException, IOException {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        servidor = Servidor.crear(0, conexiones);
        servidor.arrancar();
        socket = new Socket("localhost", servidor.puerto());
        socket.setSoTimeout(5000);
        salida = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        entrada = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
    }

    @AfterEach
    void tearDown() throws IOException {
        socket.close();
        servidor.close();
    }

    private static Paciente p0() {
        return new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "611222333", "maria.perez@example.com", "C/ Toledo 3, Ciudad Real",
                EstadoPaciente.ACTIVO);
    }

    /** Envía una petición por el socket y devuelve la línea de respuesta. */
    private String enviar(String peticion) throws IOException {
        salida.println(peticion);
        return entrada.readLine();
    }

    @Test
    @DisplayName("IE-01 · Alta, búsqueda, modificación y baja de un paciente a través del servidor")
    void flujoCompletoPorSockets() throws IOException {
        // Preparar
        Paciente cambiado = new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "699888777", "maria.perez@example.com", "C/ Toledo 3, Ciudad Real", null);
        // Ejecutar
        String alta = enviar(Protocolo.peticionAlta(p0()));
        String buscar = enviar(Protocolo.peticionBuscar("12345678Z"));
        String modificar = enviar(Protocolo.peticionModificar(cambiado));
        String baja = enviar(Protocolo.peticionBaja("12345678Z"));
        String buscarDeBaja = enviar(Protocolo.peticionBuscar("12345678Z"));
        // Comprobar
        assertAll(
                () -> assertEquals(Protocolo.respuestaOk(p0()), alta),
                () -> assertEquals(Protocolo.respuestaOk(p0()), buscar),
                () -> assertEquals(Protocolo.respuestaOk(cambiado), modificar),
                () -> assertEquals(Protocolo.respuestaOk(cambiado.conEstado(EstadoPaciente.BAJA)), baja),
                () -> assertEquals(Protocolo.respuestaOk(cambiado.conEstado(EstadoPaciente.BAJA)), buscarDeBaja));
    }

    @Test
    @DisplayName("IE-02 · El segundo alta del mismo DNI llega al cliente como DNI_DUPLICADO")
    void altaDuplicadaPorSockets() throws IOException {
        // Preparar
        enviar(Protocolo.peticionAlta(p0()));
        // Ejecutar
        String respuesta = enviar(Protocolo.peticionAlta(p0()));
        // Comprobar
        assertEquals("ERROR;DNI_DUPLICADO", respuesta);
    }

    @Test
    @DisplayName("IE-03 · Después de una petición errónea el servidor sigue atendiendo")
    void sigueAtendiendoTrasUnError() throws IOException {
        // Ejecutar
        String error = enviar("BASURA");
        String correcta = enviar(Protocolo.peticionAlta(p0()));
        // Comprobar
        assertAll(
                () -> assertEquals("ERROR;PETICION_NO_VALIDA", error),
                () -> assertEquals(Protocolo.respuestaOk(p0()), correcta));
    }

    @Test
    @DisplayName("IE-04 · Si la base de datos no responde, el servidor no se crea")
    void sinBaseDeDatosNoArranca() {
        // Preparar
        FabricaConexiones caida = () -> {
            throw new SQLException("Base de datos no disponible");
        };
        // Ejecutar y comprobar
        assertThrows(SQLException.class, () -> Servidor.crear(0, caida));
    }

    @Test
    @DisplayName("IE-05 · Arrancar dos veces lanza IllegalStateException y el servicio queda accesible")
    void arrancarDosVeces() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(IllegalStateException.class, servidor::arrancar),
                () -> assertTrue(servidor.puerto() > 0),
                () -> assertNotNull(servidor.pacientes()));
    }
}

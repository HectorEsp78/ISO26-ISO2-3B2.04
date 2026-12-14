package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOpinion;
import es.uclm.esi.iso2.servidor.Servidor;
import es.uclm.esi.iso2.servidor.opiniones.BaseDatosOpinion;
import es.uclm.esi.iso2.servidor.opiniones.OpinionDAO;
import es.uclm.esi.iso2.servidor.opiniones.OpinionService;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pruebas cruzadas de CU04 (DEC-052), casos CP-CU04-39 a CP-CU04-44: el protocolo de sockets con el
 * servicio real sobre H2 (no un servicio simulado), y una prueba de punta a punta con el servidor.
 */
class OperacionesOpinionPruebasCU04Test {

    private static final String DNI = BaseDatosOpinion.PACIENTE;

    private FabricaConexiones conexiones;
    private ManejadorPeticiones manejador;

    @TempDir
    Path imagenes;

    @BeforeEach
    void preparar() {
        conexiones = BaseDatosOpinion.nueva();
        manejador = new ManejadorPeticiones();
        OperacionesOpinion.registrar(manejador,
                new OpinionService(new OpinionDAO(conexiones), BaseDatosOpinion.PACIENTES, Clock.systemDefaultZone()));
    }

    private int guardadas() throws SQLException {
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT (SELECT COUNT(*) FROM incidencia_paciente)"
                     + " + (SELECT COUNT(*) FROM encuesta_satisfaccion)")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @Test
    @DisplayName("CP-CU04-39: categoría desconocida o en minúsculas → ERROR;CAMPO_NO_VALIDO;categoria")
    void cp39CategoriaNoValida() throws SQLException {
        assertEquals("ERROR;CAMPO_NO_VALIDO;categoria",
                manejador.atender("REGISTRAR_INCIDENCIA;" + DNI + ";QUEJA;;Algo"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;categoria",
                manejador.atender("REGISTRAR_INCIDENCIA;" + DNI + ";espera;;Algo"));
        assertEquals(0, guardadas());
    }

    @Test
    @DisplayName("CP-CU04-40: idPrueba no numérico en la incidencia → ERROR;CAMPO_NO_VALIDO;idPrueba")
    void cp40IdPruebaNoNumerico() throws SQLException {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idPrueba",
                manejador.atender("REGISTRAR_INCIDENCIA;" + DNI + ";OTRA;abc;Algo"));
        assertEquals(0, guardadas());
    }

    @Test
    @DisplayName("CP-CU04-41: encuesta sin idPrueba → ERROR;CAMPO_OBLIGATORIO;idPrueba")
    void cp41EncuestaSinPrueba() throws SQLException {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idPrueba",
                manejador.atender("REGISTRAR_ENCUESTA;" + DNI + ";;3;3;3;"));
        assertEquals(0, guardadas());
    }

    @Test
    @DisplayName("CP-CU04-42: valoración no numérica → ERROR;CAMPO_NO_VALIDO;trato")
    void cp42ValoracionNoNumerica() throws SQLException {
        assertEquals("ERROR;CAMPO_NO_VALIDO;trato",
                manejador.atender("REGISTRAR_ENCUESTA;" + DNI + ";2;cinco;3;3;"));
        assertEquals(0, guardadas());
    }

    @Test
    @DisplayName("CP-CU04-43: número de argumentos de más o de menos → ERROR;PETICION_NO_VALIDA")
    void cp43ArgumentosIncorrectos() throws SQLException {
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("LISTAR_PRUEBAS_VALORABLES"));
        assertEquals("ERROR;PETICION_NO_VALIDA",
                manejador.atender("LISTAR_PRUEBAS_VALORABLES;" + DNI + ";extra"));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("REGISTRAR_INCIDENCIA;" + DNI + ";OTRA;Algo"));
        assertEquals("ERROR;PETICION_NO_VALIDA",
                manejador.atender("REGISTRAR_ENCUESTA;" + DNI + ";2;3;3;3;comentario;extra"));
        assertEquals(0, guardadas());
    }

    @Test
    @DisplayName("CP-CU04-44: de punta a punta por sockets: ';', '\\' y saltos de línea llegan intactos")
    void cp44PuntaAPuntaConCaracteresEspeciales() throws Exception {
        FabricaConexiones bd = FabricaConexiones.jdbc(
                "jdbc:h2:mem:pruebascu04punta;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(bd, "/sql/01_esquema.sql");
        try (Connection c = bd.abrir(); Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO paciente (dni, tarjeta_sanitaria, nombre, apellidos, telefono) VALUES "
                    + "('" + DNI + "', 'ABCD123456789012', 'Ana', 'García', '600000000')");
        }
        BaseDatosOpinion.cargarDatos(bd);
        String descripcion = "Esperé; mucho\\rato\nen la sala";

        try (Servidor servidor = Servidor.crear(0, bd, imagenes)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                salida.println(ProtocoloOpinion.peticionIncidencia(DNI, CategoriaIncidencia.ESPERA, 1L, descripcion));
                List<String> inc = Protocolo.descomponer(entrada.readLine());
                assertEquals(Protocolo.OK, inc.get(0));
                IncidenciaPaciente i = ProtocoloOpinion.incidenciaDesdeCampos(inc.subList(1, inc.size()));
                assertEquals(descripcion, i.descripcion());

                salida.println(ProtocoloOpinion.peticionEncuesta(DNI, 2, 5, 4, 3, "Bien; gracias"));
                List<String> enc = Protocolo.descomponer(entrada.readLine());
                assertEquals(Protocolo.OK, enc.get(0));
                EncuestaSatisfaccion e = ProtocoloOpinion.encuestaDesdeCampos(enc.subList(1, enc.size()));
                assertEquals("Bien; gracias", e.comentario());

                salida.println(ProtocoloOpinion.peticionListar(DNI));
                List<String> lista = Protocolo.descomponer(entrada.readLine());
                List<PruebaValorable> pruebas = ProtocoloOpinion.pruebasDesdeCampos(lista.subList(1, lista.size()));
                assertEquals(2L, pruebas.get(0).idPrueba());
                assertTrue(pruebas.get(0).valorada());
            }
        }
    }
}

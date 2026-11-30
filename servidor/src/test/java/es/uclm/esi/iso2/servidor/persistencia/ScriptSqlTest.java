package es.uclm.esi.iso2.servidor.persistencia;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

/**
 * Casos SQ-01 a SQ-05 del plan de pruebas del CU12 (docs/pruebas/CU12).
 */
class ScriptSqlTest {

    private FabricaConexiones conexiones;

    @BeforeEach
    void setUp() {
        conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
    }

    @AfterEach
    void tearDown() {
        conexiones = null;
    }

    @Test
    @DisplayName("SQ-01 · Se ignoran los comentarios y las líneas vacías y se separa por ;")
    void separarSentencias() {
        // Preparar
        String script = "-- comentario\n\nCREATE TABLE a (x INT);\n  -- otro\nINSERT INTO a\nVALUES (1);\n";
        // Ejecutar
        List<String> sentencias = ScriptSql.sentencias(script);
        // Comprobar
        assertEquals(List.of("CREATE TABLE a (x INT)", "INSERT INTO a\nVALUES (1)"), sentencias);
    }

    @Test
    @DisplayName("SQ-02 · Una última sentencia sin ; también se ejecuta")
    void ultimaSentenciaSinPuntoYComa() {
        // Ejecutar
        List<String> sentencias = ScriptSql.sentencias("SELECT 1;\nSELECT 2");
        // Comprobar
        assertEquals(List.of("SELECT 1", "SELECT 2"), sentencias);
    }

    @Test
    @DisplayName("SQ-03 · Un script que no existe lanza IllegalArgumentException")
    void scriptInexistente() {
        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class, () -> ScriptSql.ejecutar(conexiones, "/sql/no_existe.sql"));
    }

    @Test
    @DisplayName("SQ-04 · Ejecutar el esquema por segunda vez no falla ni borra los datos")
    void esquemaSeEjecutaDosVecesSinBorrarDatos() throws SQLException {
        // Preparar
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        try (Connection c = conexiones.abrir(); Statement s = c.createStatement()) {
            s.execute("INSERT INTO paciente (dni, tarjeta_sanitaria, nombre, apellidos, telefono) "
                    + "VALUES ('12345678Z', 'CMCM000000000004', 'María', 'Pérez Gómez', '611222333')");
        }
        // Ejecutar
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        // Comprobar
        try (Connection c = conexiones.abrir(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM paciente")) {
            rs.next();
            assertEquals(1, rs.getInt(1));
        }
    }

    @Test
    @DisplayName("SQ-05 · Si la base de datos no responde se lanza ErrorPersistencia")
    void baseDeDatosCaida() {
        // Preparar
        FabricaConexiones caida = () -> {
            throw new SQLException("Base de datos no disponible");
        };
        // Ejecutar y comprobar
        assertThrows(ErrorPersistencia.class, () -> ScriptSql.ejecutar(caida, "/sql/01_esquema.sql"));
    }
}

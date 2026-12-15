package es.uclm.esi.iso2.servidor.copiasseguridad;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.MotivoFalloCopia;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pruebas del volcado con mysqldump (DEC-165) sin lanzar mysqldump: un ejecutor falso anota la orden,
 * lee el fichero de credenciales mientras «se ejecuta», escribe el destino y devuelve el resultado pedido.
 */
class VolcadorMysqldumpTest {

    private static final DatosConexionMysql DATOS = new DatosConexionMysql("db.example", 3307, "radiodiagnostico");
    private static final String CONTRASENA = "s3cr3t;\"x\\y";

    @TempDir
    Path carpeta;

    private Path destino;
    private List<String> orden;
    private Path credenciales;
    private String contenidoCredenciales;
    private Duration limite;

    @BeforeEach
    void setUp() {
        destino = carpeta.resolve("copia.sql.parcial");
        orden = new ArrayList<>();
        credenciales = null;
        contenidoCredenciales = null;
        limite = null;
    }

    /**
     * Volcador con un ejecutor falso que anota la orden y las credenciales, escribe {@code contenido} en el
     * destino (si no es nulo) y devuelve {@code resultado}.
     */
    private VolcadorMysqldump volcador(String contenido, ResultadoProceso resultado) {
        return new VolcadorMysqldump(DATOS, "radiodiagnostico", CONTRASENA, "/usr/bin/mysqldump", (o, l) -> {
            orden.addAll(o);
            limite = l;
            credenciales = Path.of(o.get(1).substring("--defaults-extra-file=".length()));
            contenidoCredenciales = leer(credenciales);
            if (contenido != null) {
                VolcadoFalso.escribir(destino, contenido);
            }
            return resultado;
        });
    }

    private static String leer(Path fichero) {
        try {
            return Files.readString(fichero);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static ResultadoProceso correcto() {
        return new ResultadoProceso(0, "", false);
    }

    @Test
    @DisplayName("CP-CU24-16: la orden empieza por la herramienta y las credenciales, lleva las opciones de DEC-165 y termina con la base de datos")
    void orden() {
        // Ejecutar
        volcador(VolcadoFalso.CORRECTO, correcto()).volcar(destino);

        // Comprobar
        assertEquals(8, orden.size());
        assertEquals("/usr/bin/mysqldump", orden.get(0));
        assertTrue(orden.get(1).startsWith("--defaults-extra-file="));
        assertEquals(List.of("--single-transaction", "--no-tablespaces", "--hex-blob",
                "--default-character-set=utf8mb4", "--result-file=" + destino), orden.subList(2, 7));
        assertEquals("radiodiagnostico", orden.get(7));
        assertEquals(VolcadorMysqldump.LIMITE, limite);
    }

    @Test
    @DisplayName("CP-CU24-17: la contraseña no aparece en ningún elemento de la orden")
    void contrasenaFueraDeLaOrden() {
        // Ejecutar
        volcador(VolcadoFalso.CORRECTO, correcto()).volcar(destino);

        // Comprobar
        for (String argumento : orden) {
            assertFalse(argumento.contains("s3cr3t"), argumento);
        }
    }

    @Test
    @DisplayName("CP-CU24-18: el fichero de credenciales tiene [client], el usuario, la contraseña escapada, el servidor y el puerto")
    void contenidoDeLasCredenciales() {
        // Ejecutar
        volcador(VolcadoFalso.CORRECTO, correcto()).volcar(destino);

        // Comprobar
        assertEquals("[client]\n"
                + "user=\"radiodiagnostico\"\n"
                + "password=\"s3cr3t;\\\"x\\\\y\"\n"
                + "host=\"db.example\"\n"
                + "port=3307\n"
                + "protocol=TCP\n", contenidoCredenciales);
    }

    @Test
    @DisplayName("CP-CU24-19: después de volcar, bien o mal, el fichero de credenciales ya no existe")
    void credencialesBorradas() {
        // Ejecutar
        volcador(VolcadoFalso.CORRECTO, correcto()).volcar(destino);
        Path trasExito = credenciales;
        assertThrows(CopiaSeguridadException.class,
                () -> volcador(null, new ResultadoProceso(2, "error", false)).volcar(destino));
        Path trasFallo = credenciales;

        // Comprobar
        assertFalse(Files.exists(trasExito));
        assertFalse(Files.exists(trasFallo));
    }

    @Test
    @DisplayName("CP-CU24-20: código 0 y última línea «-- Dump completed on …» → sin excepción")
    void volcadoCorrecto() {
        // Ejecutar
        volcador(VolcadoFalso.CORRECTO + "\n\n", correcto()).volcar(destino);

        // Comprobar
        assertTrue(Files.exists(destino));
    }

    @Test
    @DisplayName("CP-CU24-21: el ejecutor no puede lanzar la herramienta → COPIA_FALLIDA, HERRAMIENTA_NO_DISPONIBLE")
    void herramientaNoDisponible() {
        // Preparar
        VolcadorMysqldump volcador = new VolcadorMysqldump(DATOS, "u", CONTRASENA, "mysqldump", (o, l) -> {
            throw new IOException("No existe mysqldump");
        });

        // Ejecutar
        CopiaSeguridadException e = assertThrows(CopiaSeguridadException.class, () -> volcador.volcar(destino));

        // Comprobar
        assertEquals(CodigoError.COPIA_FALLIDA, e.codigo());
        assertEquals(MotivoFalloCopia.HERRAMIENTA_NO_DISPONIBLE, e.motivo());
    }

    @Test
    @DisplayName("CP-CU24-22: proceso agotado → COPIA_FALLIDA, TIEMPO_AGOTADO")
    void tiempoAgotado() {
        // Ejecutar
        CopiaSeguridadException e = assertThrows(CopiaSeguridadException.class,
                () -> volcador(null, new ResultadoProceso(-1, "", true)).volcar(destino));

        // Comprobar
        assertEquals(MotivoFalloCopia.TIEMPO_AGOTADO, e.motivo());
    }

    @Test
    @DisplayName("CP-CU24-23: código 2, fichero vacío o sin la línea final → VOLCADO_FALLIDO en los tres")
    void volcadoFallido() {
        // Ejecutar
        CopiaSeguridadException codigo = assertThrows(CopiaSeguridadException.class,
                () -> volcador(VolcadoFalso.CORRECTO, new ResultadoProceso(2, "Access denied", false)).volcar(destino));
        CopiaSeguridadException vacio = assertThrows(CopiaSeguridadException.class,
                () -> volcador("", correcto()).volcar(destino));
        CopiaSeguridadException incompleto = assertThrows(CopiaSeguridadException.class,
                () -> volcador("-- MySQL dump\nINSERT INTO paciente VALUES (1);\n", correcto()).volcar(destino));

        // Comprobar
        assertEquals(MotivoFalloCopia.VOLCADO_FALLIDO, codigo.motivo());
        assertEquals(MotivoFalloCopia.VOLCADO_FALLIDO, vacio.motivo());
        assertEquals(MotivoFalloCopia.VOLCADO_FALLIDO, incompleto.motivo());
    }

    @Test
    @DisplayName("CP-CU24-56: código 0 pero mysqldump no ha escrito el fichero → VOLCADO_FALLIDO")
    void sinFichero() {
        // Ejecutar
        CopiaSeguridadException e = assertThrows(CopiaSeguridadException.class,
                () -> volcador(null, correcto()).volcar(destino));

        // Comprobar
        assertEquals(MotivoFalloCopia.VOLCADO_FALLIDO, e.motivo());
    }

    @Test
    @DisplayName("CP-CU24-24: si la salida de error repite la contraseña, el mensaje de la excepción no la contiene")
    void contrasenaFueraDelMensaje() {
        // Ejecutar
        CopiaSeguridadException e = assertThrows(CopiaSeguridadException.class,
                () -> volcador(null, new ResultadoProceso(2, "bad password " + CONTRASENA, false)).volcar(destino));

        // Comprobar
        assertFalse(e.getMessage().contains(CONTRASENA), e.getMessage());
        assertTrue(e.getMessage().contains("****"), e.getMessage());
    }

    @Test
    @DisplayName("CP-CU24-25: el volcador no configurado → COPIA_FALLIDA, HERRAMIENTA_NO_DISPONIBLE")
    void noConfigurado() {
        // Ejecutar
        CopiaSeguridadException e = assertThrows(CopiaSeguridadException.class,
                () -> IVolcadorBaseDatos.NO_CONFIGURADO.volcar(destino));

        // Comprobar
        assertEquals(CodigoError.COPIA_FALLIDA, e.codigo());
        assertEquals(MotivoFalloCopia.HERRAMIENTA_NO_DISPONIBLE, e.motivo());
    }
}

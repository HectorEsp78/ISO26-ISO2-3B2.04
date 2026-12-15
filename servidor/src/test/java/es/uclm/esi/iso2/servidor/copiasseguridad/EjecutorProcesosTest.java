package es.uclm.esi.iso2.servidor.copiasseguridad;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pruebas de la ejecución de procesos (DEC-168). Como proceso de prueba se usa el ejecutable java de la
 * propia máquina virtual de las pruebas, que existe en cualquier equipo donde se ejecuten.
 */
class EjecutorProcesosTest {

    private static final String JAVA = Path.of(System.getProperty("java.home"), "bin", "java").toString();
    private static final Duration UN_MINUTO = Duration.ofMinutes(1);

    private EjecutorProcesos ejecutor;

    @BeforeEach
    void setUp() {
        ejecutor = new EjecutorProcesos();
    }

    @Test
    @DisplayName("CP-CU24-14: una orden que no existe no se puede lanzar → IOException")
    void ordenQueNoExiste() {
        // Ejecutar y comprobar
        assertThrows(IOException.class,
                () -> ejecutor.ejecutar(List.of("orden-que-no-existe-cu24"), UN_MINUTO));
    }

    @Test
    @DisplayName("CP-CU24-15: java -version termina con código 0 y sin agotar el tiempo")
    void procesoCorrecto() throws IOException {
        // Ejecutar
        ResultadoProceso resultado = ejecutor.ejecutar(List.of(JAVA, "-version"), UN_MINUTO);

        // Comprobar
        assertEquals(0, resultado.codigoSalida());
        assertFalse(resultado.agotado());
    }

    @Test
    @DisplayName("CP-CU24-51: un proceso que falla devuelve su código y su salida de error")
    void procesoQueFalla() throws IOException {
        // Ejecutar
        ResultadoProceso resultado = ejecutor.ejecutar(List.of(JAVA, "-XX:+OpcionQueNoExisteCU24"), UN_MINUTO);

        // Comprobar
        assertNotEquals(0, resultado.codigoSalida());
        assertFalse(resultado.agotado());
        assertTrue(resultado.errores().contains("OpcionQueNoExisteCU24"), resultado.errores());
    }

    @Test
    @DisplayName("CP-CU24-52: un proceso que no termina en el límite se detiene y queda como agotado")
    void procesoQueNoTermina(@TempDir Path carpeta) throws IOException {
        // Preparar: un programa de un solo fichero que espera un minuto
        Path programa = carpeta.resolve("Esperar.java");
        Files.writeString(programa,
                "public class Esperar { public static void main(String[] a) throws Exception { Thread.sleep(60000); } }");

        // Ejecutar
        ResultadoProceso resultado = ejecutor.ejecutar(List.of(JAVA, programa.toString()), Duration.ofMillis(300));

        // Comprobar
        assertTrue(resultado.agotado());
        assertEquals(-1, resultado.codigoSalida());
    }
}

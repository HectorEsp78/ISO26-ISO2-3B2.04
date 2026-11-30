package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Casos CF-01 a CF-07 del plan de pruebas del CU12 (docs/pruebas/CU12).
 * Orden de prioridad: propiedades del sistema, variables de entorno y fichero (DEC-092).
 */
class ConfiguracionTest {

    private static final String CLAVE = Configuracion.BD_URL;
    private static final String CLAVE_ENTORNO = "RADIODIAGNOSTICO_BD_URL";

    private Map<String, String> sistema;
    private Map<String, String> entorno;
    private Properties fichero;
    private Configuracion configuracion;

    @BeforeEach
    void setUp() {
        sistema = new HashMap<>();
        entorno = new HashMap<>();
        fichero = new Properties();
        configuracion = new Configuracion(sistema::get, entorno::get, fichero);
    }

    @AfterEach
    void tearDown() {
        configuracion = null;
    }

    @Test
    @DisplayName("CF-01 · Si la clave está en los tres sitios, gana la propiedad del sistema")
    void ganaLaPropiedadDelSistema() {
        // Preparar
        sistema.put(CLAVE, "sistema");
        entorno.put(CLAVE_ENTORNO, "entorno");
        fichero.setProperty(CLAVE, "fichero");
        // Ejecutar
        String valor = configuracion.valor(CLAVE);
        // Comprobar
        assertEquals("sistema", valor);
    }

    @Test
    @DisplayName("CF-02 · Sin propiedad del sistema, gana la variable de entorno")
    void ganaElEntorno() {
        // Preparar
        entorno.put(CLAVE_ENTORNO, "entorno");
        fichero.setProperty(CLAVE, "fichero");
        // Ejecutar
        String valor = configuracion.valor(CLAVE);
        // Comprobar
        assertEquals("entorno", valor);
    }

    @Test
    @DisplayName("CF-03 · Solo en el fichero: se devuelve sin los espacios de alrededor")
    void soloEnElFichero() {
        // Preparar
        fichero.setProperty(CLAVE, "  jdbc:mysql://localhost/bd  ");
        // Ejecutar
        String valor = configuracion.valor(CLAVE);
        // Comprobar
        assertEquals("jdbc:mysql://localhost/bd", valor);
    }

    @Test
    @DisplayName("CF-04 · Un valor en blanco cuenta como vacío y se busca en el siguiente sitio")
    void valorEnBlancoCuentaComoVacio() {
        // Preparar
        sistema.put(CLAVE, "   ");
        entorno.put(CLAVE_ENTORNO, "");
        fichero.setProperty(CLAVE, "fichero");
        // Ejecutar
        String valor = configuracion.valor(CLAVE);
        // Comprobar
        assertEquals("fichero", valor);
    }

    @Test
    @DisplayName("CF-05 · Una clave que no está en ningún sitio lanza IllegalStateException")
    void claveQueNoExiste() {
        // Ejecutar y comprobar
        assertThrows(IllegalStateException.class, () -> configuracion.valor(CLAVE));
    }

    @Test
    @DisplayName("CF-06 · Puerto 0, 1, 65535, 65536 y no numérico")
    void puertoValoresLimite() {
        // Preparar
        Configuracion puerto0 = conPuerto("0");
        Configuracion puerto1 = conPuerto("1");
        Configuracion puerto65535 = conPuerto("65535");
        Configuracion puerto65536 = conPuerto("65536");
        Configuracion puertoTexto = conPuerto("abc");
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(IllegalStateException.class, puerto0::puerto),
                () -> assertEquals(1, puerto1.puerto()),
                () -> assertEquals(65535, puerto65535.puerto()),
                () -> assertThrows(IllegalStateException.class, puerto65536::puerto),
                () -> assertThrows(IllegalStateException.class, puertoTexto::puerto));
    }

    @Test
    @DisplayName("CF-07 · La configuración del sistema lee servidor.properties")
    void configuracionDelSistema() {
        // Ejecutar
        Configuracion real = Configuracion.delSistema();
        // Comprobar
        assertNotNull(real.valor(Configuracion.BD_URL));
    }

    private static Configuracion conPuerto(String puerto) {
        Properties p = new Properties();
        p.setProperty(Configuracion.PUERTO, puerto);
        return new Configuracion(clave -> null, clave -> null, p);
    }
}

package es.uclm.esi.iso2.servidor.copiasseguridad;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.*;

/** Pruebas de la lectura de la URL de MySQL (DEC-165). */
class DatosConexionMysqlTest {

    @Test
    @DisplayName("CP-CU24-11: la URL de servidor.properties")
    void urlDeLaConfiguracion() {
        // Ejecutar y comprobar
        assertEquals(new DatosConexionMysql("localhost", 3306, "radiodiagnostico"),
                DatosConexionMysql.desdeUrl("jdbc:mysql://localhost:3306/radiodiagnostico"));
    }

    @Test
    @DisplayName("CP-CU24-12: sin puerto se usa el 3306 y los parámetros no forman parte del nombre")
    void sinPuertoYConParametros() {
        // Ejecutar y comprobar
        assertEquals(new DatosConexionMysql("db.example", 3306, "radiodiagnostico"),
                DatosConexionMysql.desdeUrl("jdbc:mysql://db.example/radiodiagnostico?useSSL=false"));
    }

    @Test
    @DisplayName("CP-CU24-55: otro servidor y puertos límite 1 y 65535")
    void otroPuerto() {
        // Ejecutar y comprobar
        assertEquals(new DatosConexionMysql("db.example", 1, "radio"),
                DatosConexionMysql.desdeUrl("jdbc:mysql://db.example:1/radio"));
        assertEquals(65535, DatosConexionMysql.desdeUrl("jdbc:mysql://db.example:65535/radio").puerto());
    }

    @Test
    @DisplayName("CP-CU24-13: URL de H2, sin base de datos, sin servidor o con un puerto no válido → IllegalArgumentException")
    void urlsNoValidas() {
        // Comprobar
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> DatosConexionMysql.desdeUrl("jdbc:h2:mem:x")),
                () -> assertThrows(IllegalArgumentException.class, () -> DatosConexionMysql.desdeUrl(null)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> DatosConexionMysql.desdeUrl("jdbc:mysql://localhost:3306/")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> DatosConexionMysql.desdeUrl("jdbc:mysql://localhost")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> DatosConexionMysql.desdeUrl("jdbc:mysql:///radiodiagnostico")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> DatosConexionMysql.desdeUrl("jdbc:mysql://:3306/radiodiagnostico")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> DatosConexionMysql.desdeUrl("jdbc:mysql://localhost:abc/radiodiagnostico")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> DatosConexionMysql.desdeUrl("jdbc:mysql://localhost:0/radiodiagnostico")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> DatosConexionMysql.desdeUrl("jdbc:mysql://localhost:70000/radiodiagnostico")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> DatosConexionMysql.desdeUrl("jdbc:mysql://localhost/radio/otra")));
    }
}

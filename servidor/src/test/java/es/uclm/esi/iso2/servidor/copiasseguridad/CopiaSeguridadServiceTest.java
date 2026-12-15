package es.uclm.esi.iso2.servidor.copiasseguridad;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;
import es.uclm.esi.iso2.comun.dominio.MotivoFalloCopia;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pruebas del servicio de CU24 con el almacén real sobre una carpeta temporal y volcadores falsos que
 * escriben un volcado o fallan (DEC-168). El reloj está fijo a las 23:58:00 del 14/12/2026.
 */
class CopiaSeguridadServiceTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 14, 23, 58, 0);
    private static final String NOMBRE = "copia_radiodiagnostico_20261214_235800.sql";

    @TempDir
    Path raiz;

    private Path carpeta;
    private AlmacenCopias almacen;
    private Clock reloj;

    @BeforeEach
    void setUp() {
        carpeta = raiz.resolve("copias");
        almacen = new AlmacenCopias(carpeta);
        reloj = Clock.fixed(AHORA.plusNanos(123_000_000).atZone(ZONA).toInstant(), ZONA);
    }

    private CopiaSeguridadService servicio(IVolcadorBaseDatos volcador) {
        return new CopiaSeguridadService(volcador, almacen, reloj);
    }

    private static IVolcadorBaseDatos correcto() {
        return destino -> VolcadoFalso.escribir(destino, VolcadoFalso.CORRECTO);
    }

    private List<Path> ficheros() throws IOException {
        if (!Files.exists(carpeta)) {
            return List.of();
        }
        try (Stream<Path> lista = Files.list(carpeta)) {
            return lista.toList();
        }
    }

    @Test
    @DisplayName("CP-CU24-26: crear con un volcado correcto da la copia con su nombre, fecha y tamaño, y sale la primera en la lista")
    void crearCopia() {
        // Preparar
        CopiaSeguridadService servicio = servicio(correcto());

        // Ejecutar
        CopiaSeguridad copia = servicio.crearCopia();

        // Comprobar
        assertEquals(new CopiaSeguridad(NOMBRE, AHORA, VolcadoFalso.CORRECTO.length()), copia);
        assertEquals(List.of(copia), servicio.listarCopias());
    }

    @Test
    @DisplayName("CP-CU24-27: una segunda petición con una copia en curso → COPIA_EN_CURSO; al terminar, otra funciona")
    void copiaEnCurso() {
        // Preparar: el volcador pide otra copia mientras está volcando
        CopiaSeguridadService[] servicio = new CopiaSeguridadService[1];
        CopiaSeguridadException[] segunda = new CopiaSeguridadException[1];
        servicio[0] = servicio(destino -> {
            segunda[0] = assertThrows(CopiaSeguridadException.class, () -> servicio[0].crearCopia());
            VolcadoFalso.escribir(destino, VolcadoFalso.CORRECTO);
        });

        // Ejecutar
        CopiaSeguridad primera = servicio[0].crearCopia();
        CopiaSeguridadException durante = segunda[0];
        CopiaSeguridad tercera = servicio[0].crearCopia();

        // Comprobar
        assertEquals(CodigoError.COPIA_EN_CURSO, durante.codigo());
        assertNull(durante.motivo());
        assertEquals(NOMBRE, primera.nombre());
        assertEquals("copia_radiodiagnostico_20261214_235800_2.sql", tercera.nombre());
    }

    @Test
    @DisplayName("CP-CU24-28: el volcador escribe medio fichero y falla → se relanza y no queda ningún fichero")
    void volcadoFallidoSinFicheros() throws IOException {
        // Preparar
        CopiaSeguridadService servicio = servicio(destino -> {
            VolcadoFalso.escribir(destino, "-- MySQL dump\nINSERT INTO pac");
            throw CopiaSeguridadException.fallo(MotivoFalloCopia.VOLCADO_FALLIDO, "código 2");
        });

        // Ejecutar
        CopiaSeguridadException e = assertThrows(CopiaSeguridadException.class, servicio::crearCopia);

        // Comprobar
        assertEquals(MotivoFalloCopia.VOLCADO_FALLIDO, e.motivo());
        assertEquals(List.of(), ficheros());
    }

    @Test
    @DisplayName("CP-CU24-29: el volcador lanza un error inesperado → se borra el temporal y se libera la copia en curso")
    void errorInesperado() throws IOException {
        // Preparar
        boolean[] fallar = {true};
        CopiaSeguridadService servicio = servicio(destino -> {
            VolcadoFalso.escribir(destino, "a medias");
            if (fallar[0]) {
                throw new IllegalStateException("error inesperado");
            }
            VolcadoFalso.escribir(destino, VolcadoFalso.CORRECTO);
        });

        // Ejecutar
        assertThrows(IllegalStateException.class, servicio::crearCopia);
        List<Path> trasElError = ficheros();
        fallar[0] = false;
        CopiaSeguridad copia = servicio.crearCopia();

        // Comprobar
        assertEquals(List.of(), trasElError);
        assertEquals(NOMBRE, copia.nombre());
    }

    @Test
    @DisplayName("CP-CU24-30: dos copias seguidas en el mismo segundo dan dos ficheros y la primera no cambia")
    void dosCopiasSeguidas() throws IOException {
        // Preparar
        CopiaSeguridadService servicio = servicio(correcto());

        // Ejecutar
        CopiaSeguridad primera = servicio.crearCopia();
        String contenidoPrimera = Files.readString(carpeta.resolve(primera.nombre()));
        CopiaSeguridad segunda = servicio.crearCopia();

        // Comprobar
        assertEquals(NOMBRE, primera.nombre());
        assertEquals("copia_radiodiagnostico_20261214_235800_2.sql", segunda.nombre());
        assertEquals(contenidoPrimera, Files.readString(carpeta.resolve(primera.nombre())));
        assertEquals(List.of(segunda, primera), servicio.listarCopias());
    }

    @Test
    @DisplayName("CP-CU24-31: sin copias la lista está vacía")
    void listarSinCopias() {
        // Ejecutar y comprobar
        assertEquals(List.of(), servicio(correcto()).listarCopias());
    }

    @Test
    @DisplayName("CP-CU24-57: si la carpeta no se puede preparar no se llama al volcador → DESTINO_NO_ESCRIBIBLE")
    void carpetaNoEscribible() throws IOException {
        // Preparar
        Files.writeString(carpeta, "no soy una carpeta");
        boolean[] llamado = {false};
        CopiaSeguridadService servicio = servicio(destino -> llamado[0] = true);

        // Ejecutar
        CopiaSeguridadException e = assertThrows(CopiaSeguridadException.class, servicio::crearCopia);

        // Comprobar
        assertEquals(MotivoFalloCopia.DESTINO_NO_ESCRIBIBLE, e.motivo());
        assertFalse(llamado[0]);
    }
}

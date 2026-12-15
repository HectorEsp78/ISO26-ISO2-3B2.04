package es.uclm.esi.iso2.servidor.copiasseguridad;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;
import es.uclm.esi.iso2.comun.dominio.MotivoFalloCopia;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/** Pruebas de la carpeta de las copias de CU24 (DEC-166), sobre una carpeta temporal. */
class AlmacenCopiasTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 14, 23, 58, 0);
    private static final String NOMBRE = "copia_radiodiagnostico_20261214_235800.sql";

    @TempDir
    Path raiz;

    private Path carpeta;
    private AlmacenCopias almacen;

    @BeforeEach
    void setUp() {
        carpeta = raiz.resolve("copias");
        almacen = new AlmacenCopias(carpeta);
    }

    private void fichero(String nombre, String contenido) throws IOException {
        Files.createDirectories(carpeta);
        Files.writeString(carpeta.resolve(nombre), contenido);
    }

    @Test
    @DisplayName("CP-CU24-01: si la carpeta no existe, la lista está vacía y no se crea la carpeta")
    void carpetaQueNoExiste() {
        // Ejecutar
        List<CopiaSeguridad> copias = almacen.listar();

        // Comprobar
        assertEquals(List.of(), copias);
        assertFalse(Files.exists(carpeta));
    }

    @Test
    @DisplayName("CP-CU24-02: de más reciente a más antigua; con el mismo segundo, la de sufijo _2 primero")
    void ordenDeLaLista() throws IOException {
        // Preparar
        fichero("copia_radiodiagnostico_20261210_093015.sql", "a");
        fichero("copia_radiodiagnostico_20261214_120000.sql", "bb");
        fichero("copia_radiodiagnostico_20261214_120000_2.sql", "ccc");
        fichero(NOMBRE, "dddd");

        // Ejecutar
        List<CopiaSeguridad> copias = almacen.listar();

        // Comprobar
        assertEquals(List.of(
                new CopiaSeguridad(NOMBRE, AHORA, 4),
                new CopiaSeguridad("copia_radiodiagnostico_20261214_120000_2.sql", LocalDateTime.of(2026, 12, 14, 12, 0), 3),
                new CopiaSeguridad("copia_radiodiagnostico_20261214_120000.sql", LocalDateTime.of(2026, 12, 14, 12, 0), 2),
                new CopiaSeguridad("copia_radiodiagnostico_20261210_093015.sql", LocalDateTime.of(2026, 12, 10, 9, 30, 15), 1)),
                copias);
    }

    @Test
    @DisplayName("CP-CU24-03: se ignoran los temporales, otros ficheros, las fechas imposibles y las carpetas")
    void ficherosQueNoSonCopias() throws IOException {
        // Preparar
        fichero(NOMBRE + ".parcial", "a medias");
        fichero("notas.txt", "x");
        fichero("copia_radiodiagnostico_20261340_250000.sql", "fecha imposible");
        Files.createDirectories(carpeta.resolve("copia_radiodiagnostico_20261201_000000.sql"));

        // Ejecutar
        List<CopiaSeguridad> copias = almacen.listar();

        // Comprobar
        assertEquals(List.of(), copias);
    }

    @Test
    @DisplayName("CP-CU24-04: sin ninguna copia, el nombre lleva la fecha y la hora sin sufijo")
    void nombreSinSufijo() {
        // Ejecutar y comprobar
        assertEquals(NOMBRE, almacen.nombreLibre(AHORA));
    }

    @Test
    @DisplayName("CP-CU24-05: si el nombre existe se usa _2; si también existe _2, se usa _3")
    void nombreConSufijo() throws IOException {
        // Preparar
        fichero(NOMBRE, "x");

        // Ejecutar
        String segundo = almacen.nombreLibre(AHORA);
        fichero(segundo, "x");
        String tercero = almacen.nombreLibre(AHORA);

        // Comprobar
        assertEquals("copia_radiodiagnostico_20261214_235800_2.sql", segundo);
        assertEquals("copia_radiodiagnostico_20261214_235800_3.sql", tercero);
    }

    @Test
    @DisplayName("CP-CU24-06: primer segundo de 2027 y último de 2026")
    void nombreEnLosLimitesDelAno() {
        // Ejecutar y comprobar
        assertEquals("copia_radiodiagnostico_20270101_000000.sql",
                almacen.nombreLibre(LocalDateTime.of(2027, 1, 1, 0, 0, 0)));
        assertEquals("copia_radiodiagnostico_20261231_235959.sql",
                almacen.nombreLibre(LocalDateTime.of(2026, 12, 31, 23, 59, 59)));
    }

    @Test
    @DisplayName("CP-CU24-07: publicar cuando el destino ya existe no lo sustituye: usa el siguiente nombre libre")
    void publicarSinSustituir() throws IOException {
        // Preparar
        fichero(NOMBRE, "copia anterior");
        Path temporal = almacen.temporal(NOMBRE);
        Files.writeString(temporal, "copia nueva");

        // Ejecutar
        CopiaSeguridad copia = almacen.publicar(temporal, NOMBRE, AHORA);

        // Comprobar
        assertEquals("copia_radiodiagnostico_20261214_235800_2.sql", copia.nombre());
        assertEquals("copia anterior", Files.readString(carpeta.resolve(NOMBRE)));
        assertEquals("copia nueva", Files.readString(carpeta.resolve(copia.nombre())));
    }

    @Test
    @DisplayName("CP-CU24-08: publicar un temporal de 2048 bytes: desaparece el .parcial y la copia tiene su nombre, fecha y tamaño")
    void publicar() throws IOException {
        // Preparar
        almacen.prepararCarpeta();
        Path temporal = almacen.temporal(NOMBRE);
        Files.write(temporal, new byte[2048]);

        // Ejecutar
        CopiaSeguridad copia = almacen.publicar(temporal, NOMBRE, AHORA);

        // Comprobar
        assertEquals(new CopiaSeguridad(NOMBRE, AHORA, 2048), copia);
        assertFalse(Files.exists(temporal));
        assertTrue(Files.exists(carpeta.resolve(NOMBRE)));
    }

    @Test
    @DisplayName("CP-CU24-58: la copia publicada solo la puede leer y escribir su propietario (donde hay permisos POSIX)")
    void publicarSoloPropietario() throws IOException {
        // Preparar
        almacen.prepararCarpeta();
        Path temporal = almacen.temporal(NOMBRE);
        Files.writeString(temporal, "datos clínicos");
        boolean posix = FileSystems.getDefault().supportedFileAttributeViews().contains("posix");

        // Ejecutar
        almacen.publicar(temporal, NOMBRE, AHORA);

        // Comprobar
        if (posix) {
            assertEquals("rw-------", PosixFilePermissions.toString(
                    Files.getPosixFilePermissions(carpeta.resolve(NOMBRE))));
        }
    }

    @Test
    @DisplayName("CP-CU24-09: si la ruta de la carpeta es un fichero → COPIA_FALLIDA, DESTINO_NO_ESCRIBIBLE")
    void carpetaQueEsUnFichero() throws IOException {
        // Preparar
        Files.writeString(carpeta, "no soy una carpeta");

        // Ejecutar
        CopiaSeguridadException e = assertThrows(CopiaSeguridadException.class, () -> almacen.prepararCarpeta());

        // Comprobar
        assertEquals(CodigoError.COPIA_FALLIDA, e.codigo());
        assertEquals(MotivoFalloCopia.DESTINO_NO_ESCRIBIBLE, e.motivo());
    }

    @Test
    @DisplayName("CP-CU24-10: descartar borra el temporal si existe y no falla si no existe")
    void descartar() throws IOException {
        // Preparar
        almacen.prepararCarpeta();
        Path temporal = almacen.temporal(NOMBRE);
        Files.writeString(temporal, "a medias");

        // Ejecutar
        almacen.descartar(temporal);
        almacen.descartar(temporal);

        // Comprobar
        assertFalse(Files.exists(temporal));
    }

    @Test
    @DisplayName("CP-CU24-65: carpeta existente sin permiso de escritura → COPIA_FALLIDA, DESTINO_NO_ESCRIBIBLE")
    void carpetaDeSoloLectura() throws IOException {
        // Preparar: solo se puede simular donde hay permisos POSIX y no se ejecuta como root
        Assumptions.assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
        Assumptions.assumeFalse("root".equals(System.getProperty("user.name")));
        Files.createDirectories(carpeta);
        Set<PosixFilePermission> originales = Files.getPosixFilePermissions(carpeta);
        Files.setPosixFilePermissions(carpeta, PosixFilePermissions.fromString("r-xr-xr-x"));
        try {
            // Ejecutar
            CopiaSeguridadException e = assertThrows(CopiaSeguridadException.class, () -> almacen.prepararCarpeta());

            // Comprobar
            assertEquals(CodigoError.COPIA_FALLIDA, e.codigo());
            assertEquals(MotivoFalloCopia.DESTINO_NO_ESCRIBIBLE, e.motivo());
        } finally {
            Files.setPosixFilePermissions(carpeta, originales);
        }
    }

    @Test
    @DisplayName("CP-CU24-67: si no se puede publicar el temporal → COPIA_FALLIDA, DESTINO_NO_ESCRIBIBLE y el .parcial sigue ahí")
    void publicarSinPermisoDeEscritura() throws IOException {
        // Preparar: solo se puede simular donde hay permisos POSIX y no se ejecuta como root
        Assumptions.assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
        Assumptions.assumeFalse("root".equals(System.getProperty("user.name")));
        almacen.prepararCarpeta();
        Path temporal = almacen.temporal(NOMBRE);
        Files.writeString(temporal, "datos clínicos");
        Set<PosixFilePermission> originales = Files.getPosixFilePermissions(carpeta);
        Files.setPosixFilePermissions(carpeta, PosixFilePermissions.fromString("r-xr-xr-x"));
        try {
            // Ejecutar
            CopiaSeguridadException e = assertThrows(CopiaSeguridadException.class,
                    () -> almacen.publicar(temporal, NOMBRE, AHORA));

            // Comprobar
            assertEquals(CodigoError.COPIA_FALLIDA, e.codigo());
            assertEquals(MotivoFalloCopia.DESTINO_NO_ESCRIBIBLE, e.motivo());
            assertTrue(Files.exists(temporal));
        } finally {
            Files.setPosixFilePermissions(carpeta, originales);
        }
    }
}

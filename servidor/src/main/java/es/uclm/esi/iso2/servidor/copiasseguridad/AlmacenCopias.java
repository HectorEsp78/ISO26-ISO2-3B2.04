package es.uclm.esi.iso2.servidor.copiasseguridad;

import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;
import es.uclm.esi.iso2.comun.dominio.MotivoFalloCopia;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Carpeta de las copias de seguridad (DEC-166): nombres, fichero temporal, publicación y lista.
 *
 * <p>Una copia se llama {@code copia_radiodiagnostico_AAAAMMDD_HHMMSS.sql}, o con {@code _2},
 * {@code _3}… antes de {@code .sql} si el nombre ya existe (RN-03). Mientras se vuelca se llama igual
 * con {@value #EXTENSION_TEMPORAL} al final, y solo se renombra cuando el volcado es correcto (RN-05).</p>
 */
public class AlmacenCopias {

    private static final System.Logger LOG = System.getLogger(AlmacenCopias.class.getName());

    public static final String PREFIJO = "copia_radiodiagnostico_";
    public static final String EXTENSION = ".sql";
    public static final String EXTENSION_TEMPORAL = ".parcial";
    /** Nombres que se muestran en la lista (RN-07). */
    public static final Pattern PATRON_NOMBRE =
            Pattern.compile("copia_radiodiagnostico_(\\d{8}_\\d{6})(?:_(\\d+))?\\.sql");

    /** Intentos de publicar con otro nombre si alguien crea el fichero justo antes. */
    private static final int INTENTOS_PUBLICAR = 100;

    private static final DateTimeFormatter FECHA_NOMBRE =
            DateTimeFormatter.ofPattern("uuuuMMdd_HHmmss").withResolverStyle(ResolverStyle.STRICT);

    private static final Comparator<Entrada> MAS_RECIENTE_PRIMERO =
            Comparator.comparing((Entrada e) -> e.copia().fechaHora()).thenComparingInt(Entrada::sufijo).reversed();

    private final Path carpeta;

    /** @param carpeta carpeta de las copias ({@code radiodiagnostico.copias}); puede no existir todavía */
    public AlmacenCopias(Path carpeta) {
        this.carpeta = Objects.requireNonNull(carpeta, "carpeta");
    }

    /**
     * Copias de la carpeta, de la más reciente a la más antigua, y con el mismo segundo la de mayor
     * sufijo primero. Los temporales, las carpetas y los ficheros con otro nombre se ignoran (RN-07).
     *
     * @return lista vacía si la carpeta no existe
     */
    public List<CopiaSeguridad> listar() {
        if (!Files.isDirectory(carpeta)) {
            return List.of();
        }
        List<Entrada> entradas = new ArrayList<>();
        try (Stream<Path> ficheros = Files.list(carpeta)) {
            ficheros.filter(Files::isRegularFile)
                    .forEach(f -> leer(f).ifPresent(entradas::add));
        } catch (IOException e) {
            throw new UncheckedIOException("No se puede leer la carpeta de copias", e);
        }
        entradas.sort(MAS_RECIENTE_PRIMERO);
        return entradas.stream().map(Entrada::copia).toList();
    }

    /**
     * Crea la carpeta si no existe y comprueba que se puede escribir en ella.
     *
     * @throws CopiaSeguridadException con {@code DESTINO_NO_ESCRIBIBLE} si no se puede
     */
    public void prepararCarpeta() {
        try {
            Files.createDirectories(carpeta);
        } catch (IOException e) {
            throw CopiaSeguridadException.fallo(MotivoFalloCopia.DESTINO_NO_ESCRIBIBLE,
                    "No se puede crear la carpeta de copias " + carpeta, e);
        }
        if (!Files.isWritable(carpeta)) {
            throw CopiaSeguridadException.fallo(MotivoFalloCopia.DESTINO_NO_ESCRIBIBLE,
                    "No se puede escribir en la carpeta de copias " + carpeta);
        }
    }

    /** Primer nombre libre para una copia de ese instante: sin sufijo, o con {@code _2}, {@code _3}… (RN-03). */
    public String nombreLibre(LocalDateTime fechaHora) {
        String base = PREFIJO + FECHA_NOMBRE.format(fechaHora);
        String nombre = base + EXTENSION;
        for (int sufijo = 2; Files.exists(carpeta.resolve(nombre)); sufijo++) {
            nombre = base + "_" + sufijo + EXTENSION;
        }
        return nombre;
    }

    /** Fichero donde se vuelca la copia antes de publicarla. */
    public Path temporal(String nombre) {
        return carpeta.resolve(nombre + EXTENSION_TEMPORAL);
    }

    /**
     * Renombra el temporal a {@code nombre} sin sustituir ningún fichero: si en ese momento ya existe,
     * usa el siguiente nombre libre (RN-03 y RN-05).
     *
     * @return la copia publicada
     * @throws CopiaSeguridadException con {@code DESTINO_NO_ESCRIBIBLE} si no se puede renombrar
     */
    public CopiaSeguridad publicar(Path temporal, String nombre, LocalDateTime fechaHora) {
        String candidato = nombre;
        for (int intento = 0; intento < INTENTOS_PUBLICAR; intento++) {
            Path destino = carpeta.resolve(candidato);
            try {
                // Sin REPLACE_EXISTING: si el destino existe, falla en lugar de sustituirlo. Dentro de la
                // misma carpeta es un renombrado, así que la copia aparece ya completa.
                Files.move(temporal, destino);
                soloPropietario(destino);
                return new CopiaSeguridad(candidato, fechaHora, Files.size(destino));
            } catch (FileAlreadyExistsException e) {
                candidato = nombreLibre(fechaHora);
            } catch (IOException e) {
                throw CopiaSeguridadException.fallo(MotivoFalloCopia.DESTINO_NO_ESCRIBIBLE,
                        "No se ha podido publicar la copia " + candidato, e);
            }
        }
        throw CopiaSeguridadException.fallo(MotivoFalloCopia.DESTINO_NO_ESCRIBIBLE,
                "No se ha encontrado un nombre libre para la copia " + nombre);
    }

    /**
     * La copia tiene datos clínicos: donde hay permisos POSIX, solo la puede leer el usuario del servidor
     * (mysqldump la crea con los permisos por defecto, que suelen dejar leerla a todos).
     */
    private static void soloPropietario(Path copia) throws IOException {
        if (FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) {
            Files.setPosixFilePermissions(copia, PosixFilePermissions.fromString("rw-------"));
        }
    }

    /** Borra el temporal si existe. Un fallo al borrarlo solo se anota en el registro. */
    public void descartar(Path temporal) {
        try {
            Files.deleteIfExists(temporal);
        } catch (IOException e) {
            LOG.log(System.Logger.Level.WARNING, "No se ha podido borrar el fichero temporal " + temporal, e);
        }
    }

    /** Copia que corresponde a un fichero, si su nombre sigue el formato y su fecha existe. */
    private static Optional<Entrada> leer(Path fichero) {
        String nombre = fichero.getFileName().toString();
        Matcher m = PATRON_NOMBRE.matcher(nombre);
        if (!m.matches()) {
            return Optional.empty();
        }
        try {
            LocalDateTime fechaHora = LocalDateTime.parse(m.group(1), FECHA_NOMBRE);
            int sufijo = m.group(2) == null ? 1 : Integer.parseInt(m.group(2));
            return Optional.of(new Entrada(new CopiaSeguridad(nombre, fechaHora, Files.size(fichero)), sufijo));
        } catch (DateTimeParseException | NumberFormatException e) {
            return Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException("No se puede leer el tamaño de " + nombre, e);
        }
    }

    /** Copia con su sufijo, para ordenar las del mismo segundo. */
    private record Entrada(CopiaSeguridad copia, int sufijo) {
    }
}

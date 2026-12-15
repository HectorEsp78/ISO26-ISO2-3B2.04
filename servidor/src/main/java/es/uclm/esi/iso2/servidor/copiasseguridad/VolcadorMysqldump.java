package es.uclm.esi.iso2.servidor.copiasseguridad;

import es.uclm.esi.iso2.comun.dominio.MotivoFalloCopia;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Vuelca la base de datos con mysqldump (DEC-165).
 *
 * <p>La orden es {@code mysqldump --defaults-extra-file=<credenciales> --single-transaction --no-tablespaces
 * --hex-blob --default-character-set=utf8mb4 --result-file=<destino> <baseDatos>}. El usuario, la
 * contraseña, el servidor y el puerto van en un fichero temporal {@code [client]} que solo puede leer el
 * propietario y que se borra al terminar: la contraseña nunca va en la línea de órdenes ni en los
 * mensajes (RN-08). El volcado es correcto si mysqldump termina con código 0, el fichero no está vacío
 * y su última línea empieza por {@value #FIN_VOLCADO}.</p>
 */
public class VolcadorMysqldump implements IVolcadorBaseDatos {

    private static final System.Logger LOG = System.getLogger(VolcadorMysqldump.class.getName());

    /** Tiempo máximo del volcado (RN-10). */
    public static final Duration LIMITE = Duration.ofMinutes(10);
    /** Comienzo de la última línea que escribe mysqldump cuando termina bien. */
    public static final String FIN_VOLCADO = "-- Dump completed";

    /** Bytes del final del fichero que se leen para buscar la última línea. */
    private static final int COLA = 256;

    private final DatosConexionMysql datos;
    private final String usuario;
    private final String contrasena;
    private final String herramienta;
    private final IEjecutorProcesos ejecutor;

    /**
     * @param datos       servidor, puerto y base de datos (de {@code radiodiagnostico.bd.url})
     * @param usuario     usuario de la base de datos
     * @param contrasena  contraseña de la base de datos
     * @param herramienta orden o ruta de mysqldump ({@code radiodiagnostico.copias.mysqldump})
     * @param ejecutor    lanza el proceso
     */
    public VolcadorMysqldump(DatosConexionMysql datos, String usuario, String contrasena, String herramienta,
            IEjecutorProcesos ejecutor) {
        this.datos = Objects.requireNonNull(datos, "datos");
        this.usuario = Objects.requireNonNull(usuario, "usuario");
        this.contrasena = Objects.requireNonNull(contrasena, "contrasena");
        this.herramienta = Objects.requireNonNull(herramienta, "herramienta");
        this.ejecutor = Objects.requireNonNull(ejecutor, "ejecutor");
    }

    @Override
    public void volcar(Path destino) {
        Path credenciales;
        try {
            credenciales = escribirCredenciales();
        } catch (IOException e) {
            throw CopiaSeguridadException.fallo(MotivoFalloCopia.VOLCADO_FALLIDO,
                    "No se ha podido escribir el fichero temporal de credenciales", e);
        }
        try {
            ResultadoProceso resultado;
            try {
                resultado = ejecutor.ejecutar(orden(credenciales, destino), LIMITE);
            } catch (IOException e) {
                throw CopiaSeguridadException.fallo(MotivoFalloCopia.HERRAMIENTA_NO_DISPONIBLE,
                        "No se ha podido lanzar " + herramienta, e);
            }
            if (resultado.agotado()) {
                throw CopiaSeguridadException.fallo(MotivoFalloCopia.TIEMPO_AGOTADO,
                        "mysqldump no ha terminado en " + LIMITE.toMinutes() + " minutos");
            }
            if (resultado.codigoSalida() != 0) {
                throw CopiaSeguridadException.fallo(MotivoFalloCopia.VOLCADO_FALLIDO,
                        "mysqldump ha terminado con el código " + resultado.codigoSalida() + ": "
                                + sinContrasena(resultado.errores()).strip());
            }
            comprobarCompleto(destino);
        } finally {
            borrar(credenciales);
        }
    }

    /** Argumentos de mysqldump. {@code --defaults-extra-file} tiene que ser el primero. */
    List<String> orden(Path credenciales, Path destino) {
        return List.of(herramienta,
                "--defaults-extra-file=" + credenciales,
                "--single-transaction",
                "--no-tablespaces",
                "--hex-blob",
                "--default-character-set=utf8mb4",
                "--result-file=" + destino,
                datos.baseDatos());
    }

    /**
     * Escribe el fichero temporal {@code [client]} con el usuario, la contraseña, el servidor y el puerto.
     * {@code protocol=TCP} hace falta porque, con {@code localhost}, mysqldump usa el socket local e ignora el
     * puerto: copiaría la base de datos de otro MySQL (DEF-CU24-01).
     * Donde hay permisos POSIX, solo lo puede leer y escribir el propietario.
     */
    Path escribirCredenciales() throws IOException {
        Path fichero = FileSystems.getDefault().supportedFileAttributeViews().contains("posix")
                ? Files.createTempFile("radiodiagnostico-mysqldump-", ".cnf",
                        PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
                : Files.createTempFile("radiodiagnostico-mysqldump-", ".cnf");
        String contenido = "[client]\n"
                + "user=" + entrecomillar(usuario) + "\n"
                + "password=" + entrecomillar(contrasena) + "\n"
                + "host=" + entrecomillar(datos.host()) + "\n"
                + "port=" + datos.puerto() + "\n"
                + "protocol=TCP\n";
        Files.writeString(fichero, contenido, StandardCharsets.UTF_8);
        return fichero;
    }

    /** Valor entre comillas del fichero de opciones de MySQL: se escapan {@code \} y {@code "}. */
    static String entrecomillar(String valor) {
        return "\"" + valor.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    /**
     * Comprueba que el fichero existe, no está vacío y su última línea no vacía empieza por
     * {@value #FIN_VOLCADO} (RN-05).
     */
    void comprobarCompleto(Path destino) {
        try (SeekableByteChannel canal = Files.newByteChannel(destino)) {
            long tamano = canal.size();
            if (tamano == 0) {
                throw CopiaSeguridadException.fallo(MotivoFalloCopia.VOLCADO_FALLIDO, "El fichero está vacío");
            }
            int leer = (int) Math.min(COLA, tamano);
            ByteBuffer cola = ByteBuffer.allocate(leer);
            canal.position(tamano - leer);
            while (cola.hasRemaining() && canal.read(cola) > 0) {
                // lee hasta llenar el búfer
            }
            String texto = new String(cola.array(), 0, cola.position(), StandardCharsets.UTF_8).stripTrailing();
            String ultima = texto.substring(texto.lastIndexOf('\n') + 1);
            if (!ultima.startsWith(FIN_VOLCADO)) {
                throw CopiaSeguridadException.fallo(MotivoFalloCopia.VOLCADO_FALLIDO,
                        "El fichero no termina con «" + FIN_VOLCADO + "»: está incompleto");
            }
        } catch (IOException e) {
            throw CopiaSeguridadException.fallo(MotivoFalloCopia.VOLCADO_FALLIDO,
                    "No se ha podido leer el fichero volcado", e);
        }
    }

    /** Quita la contraseña de un texto que va al registro, por si mysqldump la repitiera (RN-08). */
    private String sinContrasena(String texto) {
        return contrasena.isEmpty() ? texto : texto.replace(contrasena, "****");
    }

    private static void borrar(Path fichero) {
        try {
            Files.deleteIfExists(fichero);
        } catch (IOException e) {
            LOG.log(System.Logger.Level.WARNING, "No se ha podido borrar el fichero de credenciales " + fichero, e);
        }
    }
}

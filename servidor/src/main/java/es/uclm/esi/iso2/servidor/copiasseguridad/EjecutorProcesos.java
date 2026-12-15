package es.uclm.esi.iso2.servidor.copiasseguridad;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Ejecuta procesos con {@link ProcessBuilder} (DEC-168). La salida estándar se descarta (mysqldump
 * escribe la copia con {@code --result-file}) y la de error se lee en otro hilo, para que el proceso no
 * se bloquee si escribe mucho, guardando solo los primeros {@value #MAXIMO_ERRORES} caracteres.
 */
public class EjecutorProcesos implements IEjecutorProcesos {

    /** Caracteres de la salida de error que se guardan para el registro del servidor. */
    public static final int MAXIMO_ERRORES = 4096;

    @Override
    public ResultadoProceso ejecutar(List<String> orden, Duration limite) throws IOException {
        Process proceso = new ProcessBuilder(orden)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .start();
        StringBuilder errores = new StringBuilder();
        Thread lector = Thread.ofVirtual().start(() -> leer(proceso.getErrorStream(), errores));
        try {
            boolean terminado = proceso.waitFor(limite.toMillis(), TimeUnit.MILLISECONDS);
            if (!terminado) {
                proceso.destroyForcibly().waitFor();
            }
            lector.join(Duration.ofSeconds(1));
            synchronized (errores) {
                return new ResultadoProceso(terminado ? proceso.exitValue() : -1, errores.toString(), !terminado);
            }
        } catch (InterruptedException e) {
            proceso.destroyForcibly();
            Thread.currentThread().interrupt();
            return new ResultadoProceso(-1, "Interrumpido", false);
        }
    }

    /** Lee la salida de error hasta el final y guarda los primeros {@value #MAXIMO_ERRORES} caracteres. */
    private static void leer(InputStream flujo, StringBuilder destino) {
        char[] bloque = new char[1024];
        try (Reader lector = new InputStreamReader(flujo, StandardCharsets.UTF_8)) {
            int leidos;
            while ((leidos = lector.read(bloque)) != -1) {
                synchronized (destino) {
                    int caben = Math.min(leidos, MAXIMO_ERRORES - destino.length());
                    if (caben > 0) {
                        destino.append(bloque, 0, caben);
                    }
                }
            }
        } catch (IOException e) {
            // el flujo se cierra al detener el proceso: lo leído hasta ahí es lo que se guarda
        }
    }
}

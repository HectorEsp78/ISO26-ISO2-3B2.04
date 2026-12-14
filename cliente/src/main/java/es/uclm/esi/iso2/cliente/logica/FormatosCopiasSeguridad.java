package es.uclm.esi.iso2.cliente.logica;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Cómo ve el administrador la fecha y el tamaño de las copias de seguridad (CU24). */
public final class FormatosCopiasSeguridad {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final Locale ESPANOL = Locale.forLanguageTag("es-ES");
    private static final String[] UNIDADES = {"KB", "MB", "GB", "TB"};
    private static final double KB = 1024;

    private FormatosCopiasSeguridad() {
    }

    /** Fecha y hora de la copia como {@code dd/MM/yyyy HH:mm:ss}. */
    public static String fechaHora(LocalDateTime fechaHora) {
        return fechaHora == null ? "" : fechaHora.format(FECHA_HORA);
    }

    /**
     * Tamaño legible: en bytes por debajo de 1024 ({@code 980 B}) y, si no, en la mayor unidad en la que
     * el valor redondeado a un decimal es menor que 1024, con coma decimal ({@code 980,4 KB},
     * {@code 1,2 GB}). Así, 1 048 575 bytes son {@code 1,0 MB} y no {@code 1024,0 KB}.
     */
    public static String tamano(long bytes) {
        if (bytes < KB) {
            return bytes + " B";
        }
        double valor = bytes / KB;
        int unidad = 0;
        while (Math.round(valor * 10) >= KB * 10 && unidad < UNIDADES.length - 1) {
            valor /= KB;
            unidad++;
        }
        return String.format(ESPANOL, "%.1f %s", valor, UNIDADES[unidad]);
    }
}

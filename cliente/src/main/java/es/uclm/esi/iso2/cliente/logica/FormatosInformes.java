package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.EstadoInforme;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Cómo se muestran en pantalla los estados, las fechas y los tamaños de CU09. Las fechas se
 * escriben igual que en CU12 y CU13 ({@link FormatosCitas}).
 */
public final class FormatosInformes {

    private static final int KB = 1024;
    private static final int MB = 1024 * 1024;

    private FormatosInformes() {
    }

    /** Nombre del estado para el usuario. */
    public static String estado(EstadoInforme estado) {
        return switch (estado) {
            case BORRADOR -> "Borrador";
            case FINALIZADO -> "Finalizado";
        };
    }

    /** {@code dd/mm/aaaa hh:mm}, o cadena vacía si es {@code null}. */
    public static String fechaHora(LocalDateTime fechaHora) {
        return FormatosCitas.fechaHora(fechaHora);
    }

    /** Tamaño legible: {@code 800 B}, {@code 12 KB} o {@code 1,5 MB}. */
    public static String tamano(int bytes) {
        if (bytes < KB) {
            return bytes + " B";
        }
        if (bytes < MB) {
            return bytes / KB + " KB";
        }
        return String.format(Locale.forLanguageTag("es-ES"), "%.1f MB", (double) bytes / MB);
    }
}

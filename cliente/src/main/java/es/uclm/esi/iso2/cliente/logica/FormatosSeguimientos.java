package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Optional;

/**
 * Formatos de fechas, enteros y textos de presentación para CU07.
 */
public final class FormatosSeguimientos {

    private static final DateTimeFormatter FECHA_ES = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FECHA_HORA_ES = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);

    private FormatosSeguimientos() {
    }

    /** Acepta {@code dd/MM/yyyy} o ISO {@code yyyy-MM-dd}. */
    public static Optional<LocalDate> parsearFecha(String texto) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        String limpio = texto.strip();
        try {
            return Optional.of(LocalDate.parse(limpio, FECHA_ES));
        } catch (DateTimeParseException ignored) {
            try {
                return Optional.of(LocalDate.parse(limpio));
            } catch (DateTimeParseException e) {
                return Optional.empty();
            }
        }
    }

    public static Optional<Integer> parsearEntero(String texto) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Integer.valueOf(texto.strip()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public static String fecha(LocalDate f) {
        return f == null ? "-" : f.format(FECHA_ES);
    }

    public static String fechaHora(LocalDateTime fh) {
        return fh == null ? "-" : fh.format(FECHA_HORA_ES);
    }

    public static String periodicidad(PrescripcionSeguimiento s) {
        return "Cada " + s.intervaloPeriodicidad() + " " + s.unidadPeriodicidad().name();
    }

    public static String revisiones(PrescripcionSeguimiento s) {
        return s.maxRevisiones() == null
                ? s.revisionesGeneradas() + " / -"
                : s.revisionesGeneradas() + " / " + s.maxRevisiones();
    }

    public static String requisitosTipoPrueba(TipoPrueba t) {
        if (t == null) {
            return "";
        }
        String prep = t.preparacion() == null || t.preparacion().isBlank() ? "Sin preparación" : t.preparacion();
        return prep
                + " · Contraste: " + (t.requiereContraste() ? "Sí" : "No")
                + " · Consentimiento informado: " + (t.requiereConsentimiento() ? "Sí" : "No");
    }
}

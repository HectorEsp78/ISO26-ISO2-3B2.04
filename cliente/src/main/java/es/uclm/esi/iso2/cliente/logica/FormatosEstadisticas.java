package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.Prioridad;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Conversión entre lo que ve el médico en sus estadísticas (CU11) y los valores del protocolo. Los
 * porcentajes y las medias se muestran con un decimal; lo que no se puede calcular, con un guion.
 */
public final class FormatosEstadisticas {

    public static final String GUION = "—";

    private static final Locale ESPANOL = Locale.forLanguageTag("es-ES");

    private FormatosEstadisticas() {
    }

    /** Fecha escrita como {@code dd/mm/aaaa}; vacío si el texto está vacío o no es válido. */
    public static Optional<LocalDate> fecha(String texto) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDate.parse(texto.strip(), Formatos.FECHA_PANTALLA));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    public static String porcentaje(OptionalDouble valor) {
        return valor.isEmpty() ? GUION : String.format(ESPANOL, "%.1f %%", valor.getAsDouble());
    }

    /** Media con un decimal y número de solicitudes, por ejemplo «3,5 días (2)». */
    public static String espera(DatosEspera espera) {
        OptionalDouble media = espera.media();
        return media.isEmpty() ? GUION
                : String.format(ESPANOL, "%.1f días (%d)", media.getAsDouble(), espera.numero());
    }

    public static String esperaMaxima(DatosEspera espera) {
        if (espera.numero() == 0) {
            return GUION;
        }
        return espera.maximoDias() + (espera.maximoDias() == 1 ? " día" : " días");
    }

    public static String prioridad(Prioridad prioridad) {
        return switch (prioridad) {
            case URGENTE -> "Urgente";
            case PREFERENTE -> "Preferente";
            case ORDINARIO -> "Ordinario";
        };
    }

    /** Minutos como horas y minutos, por ejemplo «2 h 15 min» o «45 min». */
    public static String duracion(long minutos) {
        long horas = minutos / 60;
        long resto = minutos % 60;
        if (horas == 0) {
            return resto + " min";
        }
        return resto == 0 ? horas + " h" : horas + " h " + resto + " min";
    }
}

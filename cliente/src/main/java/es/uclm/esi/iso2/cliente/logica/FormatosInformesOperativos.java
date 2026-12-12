package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Prioridad;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Conversión entre lo que ve el personal administrativo en los informes operativos (CU16) y los
 * valores del protocolo. Los porcentajes y las medias se muestran con un decimal.
 */
public final class FormatosInformesOperativos {

    public static final String SIN_AGENDA = "Sin agenda";
    public static final String SIN_FRANJAS = "Sin franjas disponibles";

    private static final Locale ESPANOL = Locale.forLanguageTag("es-ES");
    private static final String GUION = "—";

    private FormatosInformesOperativos() {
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

    /** Porcentaje de ocupación, o por qué no se puede calcular (FA-05). */
    public static String ocupacion(LineaOcupacion linea) {
        if (linea.agendas() == 0) {
            return SIN_AGENDA;
        }
        return linea.porcentaje().isEmpty() ? SIN_FRANJAS : porcentaje(linea.porcentaje());
    }

    public static String porcentaje(OptionalDouble valor) {
        return valor.isEmpty() ? GUION : String.format(ESPANOL, "%.1f %%", valor.getAsDouble());
    }

    public static String esperaMedia(DatosEspera espera) {
        OptionalDouble media = espera.media();
        return media.isEmpty() ? GUION : String.format(ESPANOL, "%.1f días", media.getAsDouble());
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
}

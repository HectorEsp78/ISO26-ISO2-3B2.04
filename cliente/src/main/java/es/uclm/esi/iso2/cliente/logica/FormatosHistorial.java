package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Optional;

/**
 * Conversión entre lo que ve el paciente en la pantalla del historial y los valores del protocolo.
 */
public final class FormatosHistorial {

    public static final DateTimeFormatter FECHA_HORA_PANTALLA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private FormatosHistorial() {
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

    public static String aPantalla(LocalDateTime fechaHora) {
        return fechaHora == null ? "—" : fechaHora.format(FECHA_HORA_PANTALLA);
    }

    /** Texto de la columna «Informe». */
    public static String estadoInforme(PruebaHistorial prueba) {
        return prueba.informeDisponible() ? "Disponible" : "Pendiente";
    }

    /** Un texto vacío se muestra como «—». */
    public static String textoOGuion(String texto) {
        return texto == null || texto.isBlank() ? "—" : texto;
    }
}

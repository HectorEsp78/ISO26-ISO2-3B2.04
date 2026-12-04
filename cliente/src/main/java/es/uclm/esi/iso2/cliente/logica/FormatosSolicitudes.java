package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Optional;

/**
 * Conversión entre lo que ve el usuario en las pantallas de solicitudes y los valores del
 * protocolo (CU06).
 */
public final class FormatosSolicitudes {

    public static final DateTimeFormatter FECHA_HORA_PANTALLA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private FormatosSolicitudes() {
    }

    /** Fecha y hora escritas como {@code dd/mm/aaaa hh:mm}; vacío si el texto está vacío o no es válido. */
    public static Optional<LocalDateTime> fechaHora(String texto) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDateTime.parse(texto.strip(), FECHA_HORA_PANTALLA));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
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

    public static String aPantalla(LocalDate fecha) {
        return fecha == null ? "—" : fecha.format(Formatos.FECHA_PANTALLA);
    }

    public static String aPantalla(EstadoSolicitud estado) {
        return switch (estado) {
            case PENDIENTE_DE_CITAR -> "Pendiente de citar";
            case CITADA -> "Citada";
            case REALIZADA -> "Realizada";
            case CANCELADA -> "Cancelada";
        };
    }

    public static String aPantalla(Prioridad prioridad) {
        return switch (prioridad) {
            case URGENTE -> "Urgente";
            case PREFERENTE -> "Preferente";
            case ORDINARIO -> "Ordinario";
        };
    }

    public static String aPantalla(boolean valor) {
        return valor ? "Sí" : "No";
    }

    /** Preparación previa del tipo de prueba, o «No requiere» si no tiene. */
    public static String preparacion(TipoPrueba tipo) {
        if (tipo == null || tipo.preparacion() == null || tipo.preparacion().isBlank()) {
            return "No requiere";
        }
        return tipo.preparacion();
    }

    /** Texto que se muestra para un valor opcional vacío. */
    public static String oGuion(String valor) {
        return valor == null || valor.isBlank() ? "—" : valor;
    }
}

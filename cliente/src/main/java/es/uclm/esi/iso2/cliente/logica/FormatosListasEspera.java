package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.Prioridad;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Cómo se muestran en pantalla las fechas, horas, prioridades y estados de las listas de espera (CU15).
 */
public final class FormatosListasEspera {

    private FormatosListasEspera() {
    }

    /** {@code dd/mm/aaaa}, o cadena vacía si es {@code null}. */
    public static String fecha(LocalDate fecha) {
        return FormatosCitas.fecha(fecha);
    }

    /** {@code hh:mm}, o cadena vacía si es {@code null}. */
    public static String hora(LocalTime hora) {
        return FormatosCitas.hora(hora);
    }

    /** {@code dd/mm/aaaa hh:mm}, o cadena vacía si es {@code null}. */
    public static String fechaHora(LocalDateTime fechaHora) {
        return FormatosCitas.fechaHora(fechaHora);
    }

    /** Nombre de la prioridad clínica para el usuario. */
    public static String prioridad(Prioridad prioridad) {
        if (prioridad == null) {
            return "";
        }
        return switch (prioridad) {
            case URGENTE -> "Urgente";
            case PREFERENTE -> "Preferente";
            case ORDINARIO -> "Ordinario";
        };
    }

    /** Nombre del estado de la entrada para el usuario. */
    public static String estado(EstadoListaEspera estado) {
        if (estado == null) {
            return "";
        }
        return switch (estado) {
            case EN_ESPERA -> "En espera";
            case ASIGNADA -> "Asignada";
            case RETIRADA -> "Retirada";
        };
    }

    /** Código visible de una solicitud ({@code SOL-<id>}). */
    public static String codigoSolicitud(long idSolicitud) {
        return "SOL-" + idSolicitud;
    }

    /** {@code dd/mm/aaaa hh:mm–hh:mm}, o cadena vacía si falta algún extremo. */
    public static String intervalo(LocalDateTime inicio, LocalDateTime fin) {
        if (inicio == null || fin == null) {
            return "";
        }
        return fechaHora(inicio) + "–" + hora(fin.toLocalTime());
    }

    /** Duración en minutos legible ({@code "<n> min"}). */
    public static String duracion(int minutos) {
        return minutos + " min";
    }

    /** Texto que se muestra para un valor opcional vacío. */
    public static String oGuion(String valor) {
        return Formatos.oGuion(valor);
    }
}

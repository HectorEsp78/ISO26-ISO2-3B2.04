package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.EstadoRevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;

/**
 * Conversión entre lo que ve el paciente en la pantalla de seguimientos y los valores del
 * protocolo (CU05).
 */
public final class FormatosConsultaSeguimientos {

    public static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter FECHA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private FormatosConsultaSeguimientos() {
    }

    /** Fecha en pantalla; un {@code null} se muestra como «—». */
    public static String fecha(LocalDate fecha) {
        return fecha == null ? "—" : fecha.format(FECHA);
    }

    /** Fecha y hora en pantalla; un {@code null} se muestra como «—». */
    public static String fechaHora(LocalDateTime fechaHora) {
        return fechaHora == null ? "—" : fechaHora.format(FECHA_HORA);
    }

    /** Periodicidad legible: «Cada 6 meses», «Cada 1 semana»… */
    public static String periodicidad(int intervalo, UnidadPeriodicidad unidad) {
        if (unidad == null) {
            return "—";
        }
        String nombre = switch (unidad) {
            case DIAS -> intervalo == 1 ? "día" : "días";
            case SEMANAS -> intervalo == 1 ? "semana" : "semanas";
            case MESES -> intervalo == 1 ? "mes" : "meses";
            case ANOS -> intervalo == 1 ? "año" : "años";
        };
        return "Cada " + intervalo + " " + nombre;
    }

    /** Texto del estado de la revisión. */
    public static String estadoRevision(EstadoRevisionSeguimiento estado) {
        return switch (estado == null ? EstadoRevisionSeguimiento.NO_GENERADA : estado) {
            case NO_GENERADA -> "No generada";
            case SIN_CITA -> "Sin cita";
            case PENDIENTE_DE_CITA -> "Pendiente de cita";
            case CON_CITA -> "Con cita";
            case FINALIZADO -> "Finalizado";
        };
    }

    /** Texto de la prioridad. */
    public static String prioridad(Prioridad prioridad) {
        return switch (prioridad == null ? Prioridad.ORDINARIO : prioridad) {
            case URGENTE -> "Urgente";
            case PREFERENTE -> "Preferente";
            case ORDINARIO -> "Ordinaria";
        };
    }

    /** Un texto vacío se muestra como «—». */
    public static String textoOGuion(String texto) {
        return texto == null || texto.isBlank() ? "—" : texto;
    }
}

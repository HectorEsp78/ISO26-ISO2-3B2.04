package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.EstadoAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Cómo se muestran en pantalla las fechas, horas y estados de las agendas (CU14). Las fechas y las
 * horas se escriben igual que en CU13 ({@link FormatosCitas}).
 */
public final class FormatosAgendas {

    /** Formato de hora que escribe y ve el usuario. */
    public static final DateTimeFormatter HORA_PANTALLA = FormatosCitas.HORA_PANTALLA;

    private FormatosAgendas() {
    }

    /** {@code dd/mm/aaaa}, o cadena vacía si es {@code null}. */
    public static String fecha(LocalDate fecha) {
        return FormatosCitas.fecha(fecha);
    }

    /** {@code hh:mm}, o cadena vacía si es {@code null}. */
    public static String hora(LocalTime hora) {
        return FormatosCitas.hora(hora);
    }

    /** {@code hh:mm–hh:mm}, o cadena vacía si falta alguna hora. */
    public static String intervalo(LocalTime inicio, LocalTime fin) {
        return inicio == null || fin == null ? "" : hora(inicio) + "–" + hora(fin);
    }

    /** Nombre del estado de la agenda para el usuario. */
    public static String estado(EstadoAgenda estado) {
        return switch (estado) {
            case ABIERTA -> "Abierta";
            case CERRADA -> "Cerrada";
        };
    }

    /** Nombre del estado de la franja para el usuario. */
    public static String estado(EstadoFranja estado) {
        return switch (estado) {
            case DISPONIBLE -> "Disponible";
            case BLOQUEADA -> "Bloqueada";
        };
    }

    /** {@code hh:mm–hh:mm} de la franja. */
    public static String franja(FranjaAgenda franja) {
        return intervalo(franja.inicio(), franja.fin());
    }

    /** Texto que se muestra para un valor opcional vacío. */
    public static String oGuion(String valor) {
        return Formatos.oGuion(valor);
    }
}

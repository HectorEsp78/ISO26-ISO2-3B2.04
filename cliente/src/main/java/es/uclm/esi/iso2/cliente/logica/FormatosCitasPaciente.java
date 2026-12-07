package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Formateo para pantalla de las fechas, horas y estados de las citas del paciente (CU01).
 */
public final class FormatosCitasPaciente {

    private FormatosCitasPaciente() {
    }

    /** {@code dd/mm/aaaa hh:mm}, o cadena vacía si es {@code null}. */
    public static String fechaHora(LocalDateTime fechaHora) {
        return FormatosCitas.fechaHora(fechaHora);
    }

    /** {@code dd/mm/aaaa}, o cadena vacía si es {@code null}. */
    public static String fecha(LocalDate fecha) {
        return FormatosCitas.fecha(fecha);
    }

    /** {@code hh:mm}, o cadena vacía si es {@code null}. */
    public static String hora(LocalTime hora) {
        return FormatosCitas.hora(hora);
    }

    /** Código legible de la cita (p. ej. {@code C-1042}). */
    public static String codigo(CitaPacienteDTO cita) {
        return cita == null ? "" : cita.codigo();
    }

    /** Nombre legible del estado de la cita para el paciente. */
    public static String estado(EstadoCitaPaciente estado) {
        if (estado == null) {
            return "";
        }
        return switch (estado) {
            case PENDIENTE -> "Pendiente";
            case CONFIRMADA -> "Confirmada";
            case CAMBIO_SOLICITADO -> "Cambio solicitado";
            case CANCELADA -> "Cancelada";
            case FINALIZADA -> "Finalizada";
        };
    }
}

package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Aviso que CU02 envía a un paciente (DEC-103).
 *
 * @param id            identificador; {@code 0} mientras no se ha guardado
 * @param dniPaciente   DNI/NIE del paciente (CU12)
 * @param tipo          tipo de aviso
 * @param idOrigen      identificador del informe (CU09) o de la cita (CU13) que lo origina
 * @param asunto        entre 1 y {@value #MAX_ASUNTO} caracteres
 * @param mensaje       entre 1 y {@value #MAX_MENSAJE} caracteres; sin datos clínicos (RN-08)
 * @param estado        estado de la notificación
 * @param intentos      intentos de envío realizados (máximo 3, DEC-105)
 * @param fechaCreacion cuándo se creó
 * @param fechaEnvio    cuándo se envió, o {@code null} si todavía no
 * @param fechaLectura  cuándo la abrió el paciente, o {@code null} si todavía no
 */
public record Notificacion(long id, String dniPaciente, TipoNotificacion tipo, long idOrigen, String asunto,
        String mensaje, EstadoNotificacion estado, int intentos, LocalDateTime fechaCreacion,
        LocalDateTime fechaEnvio, LocalDateTime fechaLectura) {

    public static final int MAX_ASUNTO = 100;
    public static final int MAX_MENSAJE = 500;

    public Notificacion {
        dniPaciente = dniPaciente == null ? "" : dniPaciente;
        asunto = asunto == null ? "" : asunto;
        mensaje = mensaje == null ? "" : mensaje;
    }

    /** Notificación nueva: {@code PENDIENTE}, sin intentos y sin guardar (id 0). */
    public static Notificacion nueva(String dniPaciente, TipoNotificacion tipo, long idOrigen, String asunto,
            String mensaje, LocalDateTime fechaCreacion) {
        return new Notificacion(0, dniPaciente, tipo, idOrigen, asunto, mensaje, EstadoNotificacion.PENDIENTE, 0,
                fechaCreacion, null, null);
    }

    /** Copia enviada en la fecha indicada, con un intento más. */
    public Notificacion enviada(LocalDateTime fecha) {
        return new Notificacion(id, dniPaciente, tipo, idOrigen, asunto, mensaje, EstadoNotificacion.ENVIADA,
                intentos + 1, fechaCreacion, fecha, fechaLectura);
    }

    /** Copia leída por el paciente en la fecha indicada. */
    public Notificacion leida(LocalDateTime fecha) {
        return new Notificacion(id, dniPaciente, tipo, idOrigen, asunto, mensaje, EstadoNotificacion.LEIDA,
                intentos, fechaCreacion, fechaEnvio, fecha);
    }
}

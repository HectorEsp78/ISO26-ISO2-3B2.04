package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;
import java.time.LocalDateTime;

/**
 * Cómo se muestran en pantalla el tipo, el estado y las fechas de las notificaciones (CU02). Las
 * fechas se escriben igual que en CU13 ({@link FormatosCitas}).
 */
public final class FormatosNotificaciones {

    private FormatosNotificaciones() {
    }

    /** Nombre del tipo para el paciente. */
    public static String tipo(TipoNotificacion tipo) {
        return switch (tipo) {
            case INFORME_DISPONIBLE -> "Informe disponible";
            case RECORDATORIO_CITA -> "Recordatorio de cita";
            case PREPARACION_PRUEBA -> "Preparación de la prueba";
        };
    }

    /** Nombre del estado para el paciente: lo que aún no ha abierto se distingue de lo leído. */
    public static String estado(EstadoNotificacion estado) {
        return switch (estado) {
            case PENDIENTE -> "Pendiente de envío";
            case ENVIADA -> "Sin leer";
            case LEIDA -> "Leída";
        };
    }

    /** {@code true} si el paciente todavía no la ha abierto (se muestra destacada). */
    public static boolean sinLeer(Notificacion notificacion) {
        return notificacion.estado() != EstadoNotificacion.LEIDA;
    }

    /** {@code dd/mm/aaaa hh:mm}, o «—» si no hay fecha. */
    public static String fechaHora(LocalDateTime fechaHora) {
        return fechaHora == null ? "—" : FormatosCitas.fechaHora(fechaHora);
    }
}

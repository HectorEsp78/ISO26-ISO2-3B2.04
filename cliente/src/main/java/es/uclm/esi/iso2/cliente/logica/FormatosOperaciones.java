package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import java.time.LocalDateTime;

/**
 * Cómo se muestran en pantalla el tipo, el estado y las fechas de las operaciones guardadas (CU22).
 * Las fechas se escriben igual que en CU13 ({@link FormatosCitas}).
 */
public final class FormatosOperaciones {

    private FormatosOperaciones() {
    }

    public static String tipo(TipoOperacion tipo) {
        return tipo.descripcion();
    }

    public static String estado(EstadoOperacion estado) {
        return switch (estado) {
            case EN_CURSO -> "En curso";
            case CONFIRMADA -> "Confirmada";
            case DESCARTADA -> "Descartada";
        };
    }

    /** {@code dd/mm/aaaa hh:mm}, o «—» si no hay fecha. */
    public static String fechaHora(LocalDateTime fechaHora) {
        return fechaHora == null ? "—" : FormatosCitas.fechaHora(fechaHora);
    }

    /** Lo que se muestra en una lista cuando todavía no hay nada con que identificar la operación. */
    public static String descripcion(String descripcion) {
        return descripcion == null || descripcion.isBlank() ? "(sin datos identificativos)" : descripcion;
    }
}

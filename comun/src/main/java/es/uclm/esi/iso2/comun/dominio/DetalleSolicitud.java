package es.uclm.esi.iso2.comun.dominio;

import java.util.Objects;

/**
 * Detalle de una solicitud que el médico consulta en CU08 (flujo 6.2, apartado 8 y DEC-124).
 *
 * <p>Junta la solicitud de CU06 con los nombres que el médico necesita ver y, si la solicitud
 * tiene cita, la cita de CU13 y el nombre de su recurso. Objeto de solo lectura: CU08 no modifica
 * los datos de la solicitud (RN-06).</p>
 *
 * @param solicitud        solicitud de CU06; obligatoria
 * @param nombreTipoPrueba nombre del tipo de prueba del catálogo (DEC-047); cadena vacía si no se conoce
 * @param cita             cita de la solicitud (CU13); {@code null} si no tiene
 * @param nombreRecurso    nombre de la sala o equipo de la cita; cadena vacía si no hay cita o no se conoce
 */
public record DetalleSolicitud(Solicitud solicitud, String nombreTipoPrueba, Cita cita, String nombreRecurso) {

    public DetalleSolicitud {
        Objects.requireNonNull(solicitud, "La solicitud es obligatoria");
        nombreTipoPrueba = nombreTipoPrueba == null ? "" : nombreTipoPrueba;
        nombreRecurso = cita == null || nombreRecurso == null ? "" : nombreRecurso;
    }

    /** Detalle de una solicitud sin cita. */
    public static DetalleSolicitud sinCita(Solicitud solicitud, String nombreTipoPrueba) {
        return new DetalleSolicitud(solicitud, nombreTipoPrueba, null, "");
    }

    /** Indica si el detalle incluye la cita de la solicitud (flujo 6.2, paso 2). */
    public boolean tieneCita() {
        return cita != null;
    }
}

package es.uclm.esi.iso2.comun.dominio;

/**
 * Grupos en los que CU16 reúne los motivos de cancelación de una cita (RN-10, DEC-125). El texto
 * libre del motivo no se envía al cliente, porque podría contener datos personales (RN-11).
 */
public enum GrupoMotivo {
    /** Cancelada por el paciente desde CU01. */
    PACIENTE,
    /** Solicitud cancelada por el médico en CU08. */
    MEDICO,
    /** Baja del paciente en CU12. */
    BAJA_PACIENTE,
    /** Cualquier otro motivo, incluidos los escritos por el personal administrativo. */
    OTROS
}

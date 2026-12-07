package es.uclm.esi.iso2.comun.dominio;

/**
 * Datos que introduce el usuario al solicitar una prueba diagnóstica (CU06, DEC-081).
 *
 * <p>Objeto de solo lectura. Se llama así para no confundirlo con {@code DatosCita} (DEC-063) ni
 * con {@code DatosPrueba} (DEC-075). El identificador, la fecha, el estado y la cita los pone el
 * servidor.</p>
 *
 * @param dniPaciente       DNI/NIE del paciente
 * @param idTipoPrueba      tipo de prueba del catálogo
 * @param indicacionClinica indicación clínica
 * @param justificacion     justificación
 * @param prioridad         prioridad de la solicitud
 */
public record DatosSolicitud(String dniPaciente, int idTipoPrueba, String indicacionClinica,
        String justificacion, Prioridad prioridad) {
}

package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Incidencia sobre el servicio registrada por un paciente (CU04, DEC-138).
 *
 * @param id          identificador, lo asigna el sistema
 * @param categoria   sobre qué trata
 * @param idPrueba    prueba realizada a la que se refiere, o {@code null} si es sobre el servicio en general
 * @param descripcion lo que el paciente cuenta, sin espacios al principio ni al final
 * @param fechaHora   cuándo la registró el servidor
 */
public record IncidenciaPaciente(long id, CategoriaIncidencia categoria, Long idPrueba, String descripcion,
        LocalDateTime fechaHora) {

    public IncidenciaPaciente {
        descripcion = descripcion == null ? "" : descripcion;
    }
}

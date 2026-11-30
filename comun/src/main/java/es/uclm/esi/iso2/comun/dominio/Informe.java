package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Informe radiológico de una prueba (DEC-068).
 *
 * @param id                    identificador asignado por la base de datos
 * @param idPrueba              prueba a la que pertenece (un informe por prueba, RN-03)
 * @param dni                   DNI/NIE del paciente, copiado de la prueba
 * @param idMedico              médico autor (identificador provisional, DEC-072)
 * @param hallazgos             entre 1 y 4000 caracteres
 * @param conclusion            entre 1 y 1000 caracteres
 * @param estado                {@code BORRADOR} o {@code FINALIZADO}
 * @param fechaCreacion         la asigna el servidor
 * @param fechaFinalizacion     {@code null} mientras es {@code BORRADOR}
 */
public record Informe(long id, long idPrueba, String dni, String idMedico, String hallazgos, String conclusion,
        EstadoInforme estado, LocalDateTime fechaCreacion, LocalDateTime fechaFinalizacion) {

    /** {@code true} si todavía se puede editar y finalizar (RN-05). */
    public boolean esBorrador() {
        return estado == EstadoInforme.BORRADOR;
    }

    /** Copia del informe con otros hallazgos y conclusión. */
    public Informe conTextos(String nuevosHallazgos, String nuevaConclusion) {
        return new Informe(id, idPrueba, dni, idMedico, nuevosHallazgos, nuevaConclusion, estado,
                fechaCreacion, fechaFinalizacion);
    }

    /** Copia del informe ya finalizado en la fecha indicada. */
    public Informe finalizado(LocalDateTime fecha) {
        return new Informe(id, idPrueba, dni, idMedico, hallazgos, conclusion, EstadoInforme.FINALIZADO,
                fechaCreacion, fecha);
    }
}

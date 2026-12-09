package es.uclm.esi.iso2.servidor.operaciones;

import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Acceso a las operaciones en curso guardadas (DEC-110). Lo implementa {@link OperacionEnCursoDAO}. */
public interface IOperacionEnCursoDAO {

    /** Guarda una operación nueva y la devuelve con su identificador. */
    OperacionEnCurso insertar(OperacionEnCurso operacion);

    Optional<OperacionEnCurso> buscarPorId(long id);

    /**
     * Operaciones del usuario que siguen {@code EN_CURSO} y no han caducado en {@code ahora}, de la
     * actualizada más recientemente a la más antigua. {@code tipo} {@code null} las devuelve de todos los tipos.
     */
    List<OperacionEnCurso> listarEnCurso(String idUsuario, TipoOperacion tipo, LocalDateTime ahora);

    /**
     * Guarda los cambios de la operación, solo si en la base de datos sigue {@code EN_CURSO}, para que
     * dos cambios simultáneos no se pisen.
     *
     * @return si se cambió alguna fila
     */
    boolean actualizar(OperacionEnCurso operacion);
}

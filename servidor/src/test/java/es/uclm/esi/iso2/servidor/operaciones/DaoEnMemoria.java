package es.uclm.esi.iso2.servidor.operaciones;

import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/** DAO de prueba que guarda las operaciones en memoria, con las mismas condiciones que el DAO real. */
final class DaoEnMemoria implements IOperacionEnCursoDAO {

    final Map<Long, OperacionEnCurso> filas = new TreeMap<>();
    private long siguiente = 1;
    /** Si es {@code true}, {@link #actualizar} no cambia nada (otro cambio se adelantó). */
    boolean actualizacionPerdida;

    @Override
    public OperacionEnCurso insertar(OperacionEnCurso operacion) {
        OperacionEnCurso guardada = operacion.conId(siguiente++);
        filas.put(guardada.id(), guardada);
        return guardada;
    }

    @Override
    public Optional<OperacionEnCurso> buscarPorId(long id) {
        return Optional.ofNullable(filas.get(id));
    }

    @Override
    public List<OperacionEnCurso> listarEnCurso(String idUsuario, TipoOperacion tipo, LocalDateTime ahora) {
        List<OperacionEnCurso> lista = new ArrayList<>();
        for (OperacionEnCurso o : filas.values()) {
            if (o.idUsuario().equals(idUsuario) && o.estado() == EstadoOperacion.EN_CURSO
                    && o.caduca().isAfter(ahora) && (tipo == null || o.tipo() == tipo)) {
                lista.add(o);
            }
        }
        lista.sort(Comparator.comparing(OperacionEnCurso::actualizada).thenComparing(OperacionEnCurso::id).reversed());
        return lista;
    }

    @Override
    public boolean actualizar(OperacionEnCurso operacion) {
        OperacionEnCurso actual = filas.get(operacion.id());
        if (actualizacionPerdida || actual == null || actual.estado() != EstadoOperacion.EN_CURSO) {
            return false;
        }
        filas.put(operacion.id(), operacion);
        return true;
    }
}

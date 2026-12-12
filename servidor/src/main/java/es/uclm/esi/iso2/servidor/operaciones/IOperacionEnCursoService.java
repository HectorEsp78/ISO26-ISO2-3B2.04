package es.uclm.esi.iso2.servidor.operaciones;

import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;

import java.util.List;
import java.util.Map;

/**
 * Operaciones de CU22 que usa la red (DEC-110 y DEC-114). Todas se hacen en nombre de un usuario
 * y solo ven sus propias operaciones (RN-02). Los errores se lanzan como {@link OperacionEnCursoException}.
 */
public interface IOperacionEnCursoService {

    /**
     * Flujo 6.1 y 6.2: guarda los datos de una operación. Sin {@code id} crea una nueva; con {@code id}
     * sustituye los datos de esa y renueva su caducidad. Solo se comprueba la forma de los datos, no su
     * contenido (RN-03).
     *
     * @throws OperacionEnCursoException {@code CAMPO_OBLIGATORIO} o {@code CAMPO_NO_VALIDO} con el campo;
     *                                   {@code OPERACION_NO_ENCONTRADA}, {@code OPERACION_CADUCADA} u
     *                                   {@code OPERACION_NO_EN_CURSO} al actualizar
     */
    OperacionEnCurso guardar(String idUsuario, Long id, String tipo, Map<String, String> datos);

    /**
     * Flujo 6.3: la operación con todos sus datos, para continuarla.
     *
     * @throws OperacionEnCursoException {@code OPERACION_NO_ENCONTRADA} si no existe o es de otro usuario;
     *                                   {@code OPERACION_CADUCADA} si estaba en curso y ya caducó
     */
    OperacionEnCurso recuperar(String idUsuario, long id);

    /** Flujo 6.3: operaciones en curso del usuario que no han caducado, de la más reciente a la más antigua. {@code tipo} vacío o {@code null} = todos. */
    List<ResumenOperacion> listar(String idUsuario, String tipo);

    /**
     * Flujo 6.4: ejecuta la operación con su ejecutor. Si la operación real falla, se devuelve su error
     * y la operación sigue en curso con sus datos para corregirlos (RN-06); si acaba bien pasa a
     * {@code CONFIRMADA}.
     */
    OperacionEnCurso confirmar(String idUsuario, long id);

    /** Flujo 6.5 (FA-03): descarta la operación; ya no se puede recuperar ni confirmar. */
    OperacionEnCurso descartar(String idUsuario, long id);
}

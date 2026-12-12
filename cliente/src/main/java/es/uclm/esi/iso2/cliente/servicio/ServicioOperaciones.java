package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;

import java.util.List;
import java.util.Map;

/**
 * Operaciones de CU22 que el cliente pide al servidor (DEC-110 y DEC-114). Llevan la identificación
 * provisional del usuario (DEC-111) y lanzan {@link ExcepcionServicioOperaciones} si el servidor las
 * rechaza o no se puede contactar con él.
 */
public interface ServicioOperaciones {

    /** Guarda los datos de una operación; con {@code id} {@code null} crea una nueva. */
    OperacionEnCurso guardar(String idUsuario, Long id, TipoOperacion tipo, Map<String, String> datos);

    OperacionEnCurso recuperar(String idUsuario, long id);

    /** Operaciones en curso del usuario; {@code tipo} {@code null} las da de todos los tipos. */
    List<ResumenOperacion> listar(String idUsuario, TipoOperacion tipo);

    OperacionEnCurso confirmar(String idUsuario, long id);

    OperacionEnCurso descartar(String idUsuario, long id);
}

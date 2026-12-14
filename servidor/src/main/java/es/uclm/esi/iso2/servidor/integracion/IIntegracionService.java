package es.uclm.esi.iso2.servidor.integracion;

import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;

import java.util.List;

/**
 * Servicio de CU20 «Integrar sistemas hospitalarios» (DEC-154): alta, modificación, activación y prueba
 * de conexión de los sistemas externos. Lanza {@link IntegracionException} con el código del protocolo
 * si una regla no se cumple.
 *
 * <p>Otros casos de uso podrán usar {@link #listarSistemas()} para saber a qué sistemas activos enviar
 * datos, sin conocer la tabla.</p>
 */
public interface IIntegracionService {

    /** Todos los sistemas externos, activos o no, ordenados por nombre. */
    List<SistemaExterno> listarSistemas();

    /** Da de alta un sistema externo, que queda activo y sin probar. */
    SistemaExterno crearSistema(String nombre, TipoSistemaExterno tipo, String direccion);

    /** Cambia los datos de un sistema; si cambian el tipo o la dirección, vuelve a quedar sin probar. */
    SistemaExterno modificarSistema(Integer id, String nombre, TipoSistemaExterno tipo, String direccion);

    /** Activa o desactiva un sistema; si ya estaba en ese estado no cambia nada. */
    SistemaExterno cambiarEstado(Integer id, boolean activo);

    /** Prueba la conexión con un sistema activo a través de su adaptador y guarda el resultado. */
    PruebaConexion probarConexion(Integer id);
}

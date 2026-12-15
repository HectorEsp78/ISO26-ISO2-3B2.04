package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;

import java.util.List;

/**
 * Operaciones de CU20 que el cliente pide al servidor (DEC-156). Lanzan
 * {@link ExcepcionServicioIntegracion} si el servidor las rechaza o no se puede contactar con él.
 */
public interface ServicioIntegracion {

    /** Todos los sistemas externos, activos o no, ordenados por nombre. */
    List<SistemaExterno> sistemas();

    /** Da de alta un sistema externo, que queda activo y sin probar. */
    SistemaExterno crear(String nombre, TipoSistemaExterno tipo, String direccion);

    /** Cambia los datos de un sistema; si cambian el tipo o la dirección, vuelve a quedar sin probar. */
    SistemaExterno modificar(int id, String nombre, TipoSistemaExterno tipo, String direccion);

    /** Activa o desactiva un sistema. */
    SistemaExterno cambiarEstado(int id, boolean activo);

    /** Prueba la conexión con un sistema activo. */
    PruebaConexion probarConexion(int id);
}

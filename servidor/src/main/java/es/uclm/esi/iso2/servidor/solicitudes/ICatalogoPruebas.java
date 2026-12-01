package es.uclm.esi.iso2.servidor.solicitudes;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.util.List;

/**
 * Catálogo de tipos de prueba que necesita CU06 (DEC-082).
 *
 * <p>Hasta que exista CU17 lo implementa {@link CatalogoPruebas} sobre la tabla
 * {@code tipo_prueba}. {@code SolicitudService} solo depende de esta interfaz, así que se puede
 * probar con una versión simulada.</p>
 */
public interface ICatalogoPruebas {

    /** Tipos con {@code activo = true}, ordenados por nombre. */
    List<TipoPrueba> listarTiposPruebaActivos();

    /**
     * Tipo con ese identificador, esté activo o no.
     *
     * @throws SolicitudException con {@code TIPO_PRUEBA_NO_ENCONTRADO} si no existe
     */
    TipoPrueba obtenerTipoPrueba(int id);
}

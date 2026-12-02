package es.uclm.esi.iso2.servidor.solicitudes;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.List;

/**
 * Catálogo de tipos de prueba sobre la tabla {@code tipo_prueba} (DEC-082 y DEC-090).
 *
 * <p>Es una clase independiente de {@code CitaService}: {@code SolicitudService} necesita el
 * catálogo y, más adelante, {@code CitaService} necesitará {@code ISolicitudService}.</p>
 */
public class CatalogoPruebas implements ICatalogoPruebas {

    private final CatalogoPruebasDAO dao;

    public CatalogoPruebas(CatalogoPruebasDAO dao) {
        this.dao = dao;
    }

    @Override
    public List<TipoPrueba> listarTiposPruebaActivos() {
        return dao.listarActivos();
    }

    @Override
    public TipoPrueba obtenerTipoPrueba(int id) {
        return dao.buscar(id)
                .orElseThrow(() -> new SolicitudException(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO));
    }
}

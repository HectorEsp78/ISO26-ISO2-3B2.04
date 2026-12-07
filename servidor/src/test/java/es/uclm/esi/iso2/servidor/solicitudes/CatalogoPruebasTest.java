package es.uclm.esi.iso2.servidor.solicitudes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de {@link CatalogoPruebas} sobre H2.
 */
class CatalogoPruebasTest {

    private CatalogoPruebas catalogo;

    @BeforeEach
    void preparar() {
        catalogo = new CatalogoPruebas(new CatalogoPruebasDAO(BaseDatosSolicitudes.nueva()));
    }

    @Test
    void obtenerTipoPruebaDevuelveElTipoAunqueEsteInactivo() {
        TipoPrueba tipo = catalogo.obtenerTipoPrueba(1);

        assertEquals(1, tipo.id());
        assertEquals("Radiografía de tórax", tipo.nombre());
    }

    @Test
    void obtenerTipoPruebaInexistenteLanzaSolicitudException() {
        SolicitudException e = assertThrows(SolicitudException.class,
                () -> catalogo.obtenerTipoPrueba(999));

        assertEquals(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, e.codigo());
    }

    @Test
    void listarTiposPruebaActivosDevuelveLosCinco() {
        assertEquals(5, catalogo.listarTiposPruebaActivos().size());
    }
}

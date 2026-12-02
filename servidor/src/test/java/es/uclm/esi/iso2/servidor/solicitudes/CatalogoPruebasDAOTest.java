package es.uclm.esi.iso2.servidor.solicitudes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de {@link CatalogoPruebasDAO} sobre H2 con los datos de ejemplo de {@code 02_datos.sql}.
 */
class CatalogoPruebasDAOTest {

    private FabricaConexiones conexiones;
    private CatalogoPruebasDAO dao;

    @BeforeEach
    void preparar() {
        conexiones = BaseDatosSolicitudes.nueva();
        dao = new CatalogoPruebasDAO(conexiones);
    }

    @Test
    void listarActivosDevuelveLosCincoOrdenadosPorNombre() {
        List<TipoPrueba> tipos = dao.listarActivos();

        assertEquals(5, tipos.size());
        assertEquals("Ecografía abdominal", tipos.get(0).nombre());
        assertEquals("TAC craneal", tipos.get(4).nombre());
        assertTrue(tipos.stream().allMatch(TipoPrueba::activo));
    }

    @Test
    void listarActivosExcluyeLosInactivos() throws SQLException {
        ejecutar("UPDATE tipo_prueba SET activo = FALSE WHERE id = 5");

        List<TipoPrueba> tipos = dao.listarActivos();

        assertEquals(4, tipos.size());
        assertTrue(tipos.stream().noneMatch(t -> t.id() == 5));
    }

    @Test
    void buscarDevuelveElTipoConSusRequisitos() {
        TipoPrueba tac = dao.buscar(4).orElseThrow();

        assertEquals("TAC craneal", tac.nombre());
        assertEquals(30, tac.duracionMinutos());
        assertFalse(tac.preparacion().isEmpty());
        assertTrue(tac.requiereContraste());
        assertTrue(tac.requiereConsentimiento());
        assertTrue(tac.activo());
    }

    @Test
    void buscarInexistenteDevuelveVacio() {
        assertTrue(dao.buscar(999).isEmpty());
    }

    private void ejecutar(String sql) throws SQLException {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }
}

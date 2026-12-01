package es.uclm.esi.iso2.servidor.solicitudes;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acceso a la tabla {@code tipo_prueba} para CU06 (DEC-082 y DEC-085).
 *
 * <p>Es independiente de {@code CitaDAO} para que CU06 no dependa de CU13 (DEC-090).</p>
 */
public class CatalogoPruebasDAO {

    private static final String COLUMNAS =
            "id, nombre, duracion_minutos, preparacion, requiere_contraste, requiere_consentimiento, activo";

    private final FabricaConexiones conexiones;

    public CatalogoPruebasDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    public List<TipoPrueba> listarActivos() {
        String sql = "SELECT " + COLUMNAS + " FROM tipo_prueba WHERE activo = TRUE ORDER BY nombre";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<TipoPrueba> tipos = new ArrayList<>();
            while (rs.next()) {
                tipos.add(leer(rs));
            }
            return tipos;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al leer los tipos de prueba activos", e);
        }
    }

    public Optional<TipoPrueba> buscar(int id) {
        String sql = "SELECT " + COLUMNAS + " FROM tipo_prueba WHERE id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leer(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar el tipo de prueba", e);
        }
    }

    private static TipoPrueba leer(ResultSet rs) throws SQLException {
        return new TipoPrueba(
                rs.getInt("id"),
                rs.getString("nombre"),
                rs.getInt("duracion_minutos"),
                rs.getString("preparacion"),
                rs.getBoolean("requiere_contraste"),
                rs.getBoolean("requiere_consentimiento"),
                rs.getBoolean("activo"));
    }
}

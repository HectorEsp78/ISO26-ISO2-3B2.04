package es.uclm.esi.iso2.servidor.historial;

import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Consulta de solo lectura del historial de pruebas de un paciente (DEC-100).
 *
 * <p>Lee las tablas de CU10 ({@code prueba}), CU06 ({@code solicitud} y {@code tipo_prueba}) y
 * CU09 ({@code informe}) con una sola consulta, sin modificar nada ni cambiar el código de esos
 * casos de uso. Solo devuelve pruebas {@code REALIZADA} y solo cuenta como disponible un informe
 * {@code FINALIZADO} (DEC-102).</p>
 */
public class HistorialDAO {

    private static final String SELECT = "SELECT p.id, COALESCE(t.nombre, ''), p.fecha_hora_realizacion, "
            + "p.id_medico, i.id, p.observaciones, i.hallazgos, i.conclusion, i.fecha_finalizacion "
            + "FROM prueba p "
            + "LEFT JOIN solicitud s ON s.id = p.id_solicitud "
            + "LEFT JOIN tipo_prueba t ON t.id = s.id_tipo_prueba "
            + "LEFT JOIN informe i ON i.id_prueba = p.id AND i.estado = 'FINALIZADO' "
            + "WHERE p.dni_paciente = ? AND p.estado = 'REALIZADA'";

    private final FabricaConexiones conexiones;

    public HistorialDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    /**
     * Pruebas realizadas del paciente, de la más reciente a la más antigua. {@code desde} y
     * {@code hasta} incluyen el día completo y se comparan con la fecha de realización; un
     * {@code null} no limita.
     */
    public List<PruebaHistorial> buscarPorPaciente(String dni, LocalDate desde, LocalDate hasta) {
        StringBuilder sql = new StringBuilder(SELECT);
        List<Object> valores = new ArrayList<>();
        valores.add(dni);
        if (desde != null) {
            sql.append(" AND p.fecha_hora_realizacion >= ?");
            valores.add(Timestamp.valueOf(desde.atStartOfDay()));
        }
        if (hasta != null) {
            sql.append(" AND p.fecha_hora_realizacion < ?");
            valores.add(Timestamp.valueOf(hasta.plusDays(1).atStartOfDay()));
        }
        sql.append(" ORDER BY p.fecha_hora_realizacion DESC, p.id DESC");
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < valores.size(); i++) {
                ps.setObject(i + 1, valores.get(i));
            }
            List<PruebaHistorial> pruebas = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pruebas.add(prueba(rs));
                }
            }
            return pruebas;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar el historial de pruebas", e);
        }
    }

    /**
     * Detalle de una prueba realizada del paciente; vacío si no existe, no está realizada o es de
     * otro paciente.
     */
    public Optional<DetallePruebaHistorial> buscarDetalle(String dni, long idPrueba) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(SELECT + " AND p.id = ?")) {
            ps.setString(1, dni);
            ps.setLong(2, idPrueba);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new DetallePruebaHistorial(prueba(rs), rs.getString(6), rs.getString(7),
                        rs.getString(8), fecha(rs, 9)));
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar la prueba del historial", e);
        }
    }

    private static PruebaHistorial prueba(ResultSet rs) throws SQLException {
        rs.getLong(5);
        boolean informe = !rs.wasNull();
        return new PruebaHistorial(rs.getLong(1), rs.getString(2), fecha(rs, 3), rs.getString(4), informe);
    }

    private static LocalDateTime fecha(ResultSet rs, int columna) throws SQLException {
        Timestamp t = rs.getTimestamp(columna);
        return t == null ? null : t.toLocalDateTime();
    }
}

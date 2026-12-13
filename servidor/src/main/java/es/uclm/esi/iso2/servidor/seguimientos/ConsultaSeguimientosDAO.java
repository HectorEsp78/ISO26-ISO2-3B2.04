package es.uclm.esi.iso2.servidor.seguimientos;

import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.RevisionSeguimiento;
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
 * Consulta de solo lectura de seguimientos (CU05, DEC-143 a DEC-146).
 *
 * <p>Lee las tablas de CU07 ({@code prescripcion_seguimiento} y {@code ciclo_seguimiento}),
 * CU06 ({@code solicitud} y {@code tipo_prueba}), CU13 ({@code cita} y {@code recurso}) y
 * CU10 ({@code prueba}) sin modificar nada.</p>
 */
public class ConsultaSeguimientosDAO implements IConsultaSeguimientosDAO {

    private static final String SELECT_REVISIONES = "SELECT cs.numero_ciclo, cs.fecha_prevista, "
            + "cs.id_solicitud, cs.fecha_generacion, so.dni_paciente, so.estado AS estado_solicitud, "
            + "c.id AS id_cita, c.id_tipo_prueba, c.id_recurso, c.inicio, c.duracion_minutos, "
            + "c.estado AS estado_cita, c.motivo_cancelacion "
            + "FROM ciclo_seguimiento cs "
            + "JOIN solicitud so ON so.id = cs.id_solicitud "
            + "LEFT JOIN cita c ON c.id = so.id_cita "
            + "WHERE cs.id_seguimiento = ? "
            + "ORDER BY cs.numero_ciclo ASC";

    private static final String SELECT_ULTIMA_REALIZACION = "SELECT MAX(p.fecha_hora_realizacion) "
            + "FROM ciclo_seguimiento cs "
            + "JOIN solicitud so ON so.id = cs.id_solicitud "
            + "JOIN prueba p ON p.id_solicitud = so.id AND p.estado = 'REALIZADA' "
            + "WHERE cs.id_seguimiento = ?";

    private final FabricaConexiones conexiones;

    public ConsultaSeguimientosDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    @Override
    public DatosConsultaSeguimiento datosSeguimiento(long idSeguimiento) {
        return new DatosConsultaSeguimiento(nombreTipoPruebaDeSeguimiento(idSeguimiento),
                ultimaRealizacion(idSeguimiento).orElse(null), listarRevisiones(idSeguimiento));
    }

    @Override
    public List<RevisionSeguimiento> listarRevisiones(long idSeguimiento) {
        List<RevisionSeguimiento> revisiones = new ArrayList<>();
        try (Connection c = conexiones.abrir();
                PreparedStatement ps = c.prepareStatement(SELECT_REVISIONES)) {
            ps.setLong(1, idSeguimiento);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    revisiones.add(revision(rs, idSeguimiento));
                }
            }
            return revisiones;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar las revisiones del seguimiento", e);
        }
    }

    @Override
    public Optional<LocalDate> ultimaRealizacion(long idSeguimiento) {
        try (Connection c = conexiones.abrir();
                PreparedStatement ps = c.prepareStatement(SELECT_ULTIMA_REALIZACION)) {
            ps.setLong(1, idSeguimiento);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Timestamp fecha = rs.getTimestamp(1);
                return fecha == null ? Optional.empty()
                        : Optional.of(fecha.toLocalDateTime().toLocalDate());
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar la última realización del seguimiento", e);
        }
    }

    @Override
    public String nombreTipoPrueba(int idTipoPrueba) {
        try (Connection c = conexiones.abrir();
                PreparedStatement ps = c.prepareStatement("SELECT nombre FROM tipo_prueba WHERE id = ?")) {
            ps.setInt(1, idTipoPrueba);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : "";
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar el tipo de prueba", e);
        }
    }

    private String nombreTipoPruebaDeSeguimiento(long idSeguimiento) {
        String sql = "SELECT tp.nombre FROM prescripcion_seguimiento s "
                + "JOIN tipo_prueba tp ON tp.id = s.id_tipo_prueba WHERE s.id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idSeguimiento);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : "";
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar el tipo de prueba del seguimiento", e);
        }
    }

    private static RevisionSeguimiento revision(ResultSet rs, long idSeguimiento) throws SQLException {
        CicloSeguimiento ciclo = new CicloSeguimiento(
                idSeguimiento,
                rs.getInt("numero_ciclo"),
                fecha(rs, "fecha_prevista"),
                rs.getLong("id_solicitud"),
                fechaHora(rs, "fecha_generacion"));
        EstadoSolicitud estado = EstadoSolicitud.valueOf(rs.getString("estado_solicitud"));
        Cita cita = null;
        if (rs.getObject("id_cita") != null) {
            cita = new Cita(
                    rs.getLong("id_cita"),
                    rs.getString("dni_paciente"),
                    rs.getInt("id_tipo_prueba"),
                    rs.getInt("id_recurso"),
                    fechaHora(rs, "inicio"),
                    rs.getInt("duracion_minutos"),
                    EstadoCita.valueOf(rs.getString("estado_cita")),
                    rs.getString("motivo_cancelacion"));
        }
        String recurso = "";
        return new RevisionSeguimiento(ciclo, estado, cita, recurso);
    }

    private static LocalDate fecha(ResultSet rs, String columna) throws SQLException {
        java.sql.Date fecha = rs.getDate(columna);
        return fecha == null ? null : fecha.toLocalDate();
    }

    private static LocalDateTime fechaHora(ResultSet rs, String columna) throws SQLException {
        Timestamp fecha = rs.getTimestamp(columna);
        return fecha == null ? null : fecha.toLocalDateTime();
    }
}

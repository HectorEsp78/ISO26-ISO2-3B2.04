package es.uclm.esi.iso2.servidor.solicitudes;

import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acceso a la tabla {@code solicitud} con JDBC (DEC-085).
 */
public class SolicitudDAO implements ISolicitudDAO {

    private static final String COLUMNAS =
            "id, dni_paciente, id_medico, id_tipo_prueba, indicacion_clinica, justificacion, "
                    + "prioridad, fecha_solicitud, estado, id_cita";

    private static final String COLUMNAS_INSERT =
            "dni_paciente, id_medico, id_tipo_prueba, indicacion_clinica, justificacion, "
                    + "prioridad, fecha_solicitud, estado, id_cita";

    private final FabricaConexiones conexiones;

    public SolicitudDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    @Override
    public Solicitud insertar(Solicitud solicitud) {
        String sql = "INSERT INTO solicitud (" + COLUMNAS_INSERT
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, solicitud.dniPaciente());
            ps.setString(2, solicitud.idMedico());
            ps.setInt(3, solicitud.idTipoPrueba());
            ps.setString(4, solicitud.indicacionClinica());
            ps.setString(5, solicitud.justificacion());
            ps.setString(6, solicitud.prioridad().name());
            ps.setObject(7, solicitud.fechaSolicitud());
            ps.setString(8, solicitud.estado().name());
            if (solicitud.idCita() == null) {
                ps.setNull(9, Types.BIGINT);
            } else {
                ps.setLong(9, solicitud.idCita());
            }
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return conId(solicitud, claves.getLong(1));
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al insertar la solicitud", e);
        }
    }

    @Override
    public Optional<Solicitud> buscarPorId(long id) {
        String sql = "SELECT " + COLUMNAS + " FROM solicitud WHERE id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leer(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar la solicitud", e);
        }
    }

    @Override
    public Optional<Solicitud> buscarPorCita(long idCita) {
        String sql = "SELECT " + COLUMNAS + " FROM solicitud WHERE id_cita = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idCita);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leer(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar la solicitud de la cita", e);
        }
    }

    @Override
    public List<Solicitud> buscar(String idMedico, FiltroSolicitudes filtro) {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNAS + " FROM solicitud WHERE id_medico = ?");
        List<Object> valores = new ArrayList<>();
        valores.add(idMedico);
        if (filtro.dniPaciente() != null) {
            sql.append(" AND dni_paciente = ?");
            valores.add(filtro.dniPaciente());
        }
        if (filtro.estado() != null) {
            sql.append(" AND estado = ?");
            valores.add(filtro.estado().name());
        }
        if (filtro.desde() != null) {
            sql.append(" AND fecha_solicitud >= ?");
            valores.add(filtro.desde().atStartOfDay());
        }
        if (filtro.hasta() != null) {
            sql.append(" AND fecha_solicitud < ?");
            valores.add(filtro.hasta().plusDays(1).atStartOfDay());
        }
        sql.append(" ORDER BY fecha_solicitud, id");
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < valores.size(); i++) {
                ps.setObject(i + 1, valores.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Solicitud> solicitudes = new ArrayList<>();
                while (rs.next()) {
                    solicitudes.add(leer(rs));
                }
                return solicitudes;
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar solicitudes", e);
        }
    }

    @Override
    public List<Solicitud> conCita(String idMedico, String dni) {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNAS + " FROM solicitud "
                + "WHERE id_medico = ? AND estado = 'CITADA' AND id_cita IS NOT NULL");
        if (dni != null) {
            sql.append(" AND dni_paciente = ?");
        }
        sql.append(" ORDER BY fecha_solicitud, id");
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            ps.setString(1, idMedico);
            if (dni != null) {
                ps.setString(2, dni);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Solicitud> solicitudes = new ArrayList<>();
                while (rs.next()) {
                    solicitudes.add(leer(rs));
                }
                return solicitudes;
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar las solicitudes con cita", e);
        }
    }

    @Override
    public boolean asignarCita(long idSolicitud, long idCita) {
        String sql = "UPDATE solicitud SET estado = 'CITADA', id_cita = ? "
                + "WHERE id = ? AND estado = 'PENDIENTE_DE_CITAR'";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idCita);
            ps.setLong(2, idSolicitud);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            if (esDuplicado(e)) {
                throw new SolicitudException(CodigoError.SOLICITUD_NO_MODIFICABLE);
            }
            throw new ErrorPersistencia("Error al asignar la cita a la solicitud", e);
        }
    }

    @Override
    public boolean marcarRealizada(long idSolicitud) {
        return actualizarEstado(idSolicitud,
                "UPDATE solicitud SET estado = 'REALIZADA' WHERE id = ? AND estado = 'CITADA'");
    }

    @Override
    public boolean marcarCancelada(long idSolicitud) {
        return actualizarEstado(idSolicitud, "UPDATE solicitud SET estado = 'CANCELADA' "
                + "WHERE id = ? AND estado IN ('PENDIENTE_DE_CITAR', 'CITADA')");
    }

    @Override
    public boolean desasignarCita(long idCita) {
        String sql = "UPDATE solicitud SET estado = 'PENDIENTE_DE_CITAR', id_cita = NULL "
                + "WHERE id_cita = ? AND estado = 'CITADA'";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idCita);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al liberar la solicitud de la cita", e);
        }
    }

    private boolean actualizarEstado(long idSolicitud, String sql) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idSolicitud);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al cambiar el estado de la solicitud", e);
        }
    }

    private static Solicitud conId(Solicitud s, long id) {
        return new Solicitud(id, s.dniPaciente(), s.idMedico(), s.idTipoPrueba(), s.indicacionClinica(),
                s.justificacion(), s.prioridad(), s.fechaSolicitud(), s.estado(), s.idCita());
    }

    private static Solicitud leer(ResultSet rs) throws SQLException {
        long cita = rs.getLong("id_cita");
        Long idCita = rs.wasNull() ? null : cita;
        return new Solicitud(
                rs.getLong("id"),
                rs.getString("dni_paciente"),
                rs.getString("id_medico"),
                rs.getInt("id_tipo_prueba"),
                rs.getString("indicacion_clinica"),
                rs.getString("justificacion"),
                Prioridad.valueOf(rs.getString("prioridad")),
                rs.getObject("fecha_solicitud", LocalDateTime.class),
                EstadoSolicitud.valueOf(rs.getString("estado")),
                idCita);
    }

    private static boolean esDuplicado(SQLException e) {
        String estado = e.getSQLState();
        return estado != null && estado.startsWith("23");
    }
}

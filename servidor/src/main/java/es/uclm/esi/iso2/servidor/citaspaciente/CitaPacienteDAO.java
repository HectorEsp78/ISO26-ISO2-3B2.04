package es.uclm.esi.iso2.servidor.citaspaciente;

import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acceso JDBC para CU01 integrado sobre la tabla {@code cita} de CU13 (DEC-092 y DEC-093).
 *
 * <p>Lee {@code cita} junto con {@code tipo_prueba} (especialidad), {@code recurso} (facultativo) y
 * la tabla auxiliar {@code cita_estado_paciente} para mapear los estados de CU13
 * ({@code PROGRAMADA}, {@code CANCELADA}, {@code REALIZADA}) a {@link EstadoCitaPaciente}, y
 * persiste las solicitudes de cambio en {@code solicitud_cambio}.</p>
 */
public class CitaPacienteDAO implements ICitaPacienteRepository {

    private static final int DURACION_POR_DEFECTO_MINUTOS = 30;
    private static final String MOTIVO_CANCELACION_PACIENTE = "Cancelada por el paciente";

    private static final String SELECT_BASE =
            "SELECT c.id, c.dni_paciente, c.inicio, COALESCE(t.nombre, ''), COALESCE(r.nombre, ''), "
            + "c.estado, cep.estado_paciente "
            + "FROM cita c "
            + "LEFT JOIN tipo_prueba t ON t.id = c.id_tipo_prueba "
            + "LEFT JOIN recurso r ON r.id = c.id_recurso "
            + "LEFT JOIN cita_estado_paciente cep ON cep.id_cita = c.id";

    private final FabricaConexiones conexiones;

    public CitaPacienteDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    @Override
    public List<CitaEntity> findByDniPacienteOrderByFechaHora(String dni) {
        String sql = SELECT_BASE + " WHERE c.dni_paciente = ? ORDER BY c.inicio ASC, c.id ASC";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, dni);
            List<CitaEntity> citas = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    citas.add(leerCita(rs));
                }
            }
            return citas;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar las citas del paciente", e);
        }
    }

    @Override
    public Optional<CitaEntity> findById(long idCita) {
        String sql = SELECT_BASE + " WHERE c.id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idCita);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leerCita(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar la cita del paciente", e);
        }
    }

    @Override
    public boolean actualizarEstado(long idCita, EstadoCitaPaciente nuevoEstado) {
        if (nuevoEstado == null) {
            return false;
        }
        return switch (nuevoEstado) {
            case CONFIRMADA, CAMBIO_SOLICITADO -> actualizarEstadoPaciente(idCita, nuevoEstado);
            case CANCELADA -> cancelarCitaEnTabla(idCita);
            case PENDIENTE, FINALIZADA -> false;
        };
    }

    @Override
    public boolean existeDisponibilidad(String especialidad, String facultativo, LocalDateTime fechaHora) {
        try (Connection c = conexiones.abrir()) {
            int duracion = duracionEspecialidad(c, especialidad);
            LocalDateTime finPropuesto = fechaHora.plusMinutes(duracion);
            String sql = "SELECT COUNT(*) FROM cita c "
                    + "INNER JOIN recurso r ON r.id = c.id_recurso "
                    + "WHERE c.estado = 'PROGRAMADA' AND r.nombre = ? AND c.inicio < ? AND c.fin > ?";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, facultativo);
                ps.setTimestamp(2, Timestamp.valueOf(finPropuesto));
                ps.setTimestamp(3, Timestamp.valueOf(fechaHora));
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() && rs.getInt(1) == 0;
                }
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al comprobar la disponibilidad en agenda", e);
        }
    }

    @Override
    public SolicitudCambioEntity guardarSolicitudCambio(SolicitudCambioEntity solicitud) {
        String sql = "INSERT INTO solicitud_cambio (id_cita, nueva_fecha_hora, motivo_cambio, fecha_solicitud) "
                + "VALUES (?, ?, ?, ?)";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, solicitud.getIdCita());
            ps.setTimestamp(2, Timestamp.valueOf(solicitud.getNuevaFechaHora()));
            String motivo = solicitud.getMotivoCambio();
            ps.setString(3, motivo == null || motivo.isEmpty() ? null : motivo);
            ps.setTimestamp(4, Timestamp.valueOf(solicitud.getFechaSolicitud()));
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return solicitud.conId(claves.getLong(1));
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al guardar la solicitud de cambio de cita", e);
        }
    }

    @Override
    public void liberarHueco(long idCita) {
        String sql = "DELETE FROM cita_estado_paciente WHERE id_cita = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idCita);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al liberar el estado auxiliar de la cita", e);
        }
    }

    // ---- Auxiliares transaccionales ----

    private boolean actualizarEstadoPaciente(long idCita, EstadoCitaPaciente nuevoEstado) {
        try (Connection c = conexiones.abrir()) {
            c.setAutoCommit(false);
            try {
                if (!esCitaProgramada(c, idCita)) {
                    c.rollback();
                    return false;
                }
                Timestamp ahora = Timestamp.valueOf(LocalDateTime.now());
                String updateSql = "UPDATE cita_estado_paciente SET estado_paciente = ?, fecha_actualizacion = ? "
                        + "WHERE id_cita = ?";
                int actualizadas;
                try (PreparedStatement ps = c.prepareStatement(updateSql)) {
                    ps.setString(1, nuevoEstado.name());
                    ps.setTimestamp(2, ahora);
                    ps.setLong(3, idCita);
                    actualizadas = ps.executeUpdate();
                }
                if (actualizadas == 0) {
                    String insertSql = "INSERT INTO cita_estado_paciente "
                            + "(id_cita, estado_paciente, fecha_actualizacion) VALUES (?, ?, ?)";
                    try (PreparedStatement ps = c.prepareStatement(insertSql)) {
                        ps.setLong(1, idCita);
                        ps.setString(2, nuevoEstado.name());
                        ps.setTimestamp(3, ahora);
                        ps.executeUpdate();
                    }
                }
                c.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al actualizar el estado de la cita del paciente", e);
        }
    }

    private boolean cancelarCitaEnTabla(long idCita) {
        try (Connection c = conexiones.abrir()) {
            c.setAutoCommit(false);
            try {
                String sql = "UPDATE cita SET estado = 'CANCELADA', motivo_cancelacion = ? "
                        + "WHERE id = ? AND estado = 'PROGRAMADA'";
                int actualizadas;
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, MOTIVO_CANCELACION_PACIENTE);
                    ps.setLong(2, idCita);
                    actualizadas = ps.executeUpdate();
                }
                if (actualizadas == 0) {
                    c.rollback();
                    return false;
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM cita_estado_paciente WHERE id_cita = ?")) {
                    ps.setLong(1, idCita);
                    ps.executeUpdate();
                }
                c.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al cancelar la cita del paciente", e);
        }
    }

    private static boolean esCitaProgramada(Connection c, long idCita) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT estado FROM cita WHERE id = ?")) {
            ps.setLong(1, idCita);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && "PROGRAMADA".equals(rs.getString(1));
            }
        }
    }

    @Override
    public int duracionMinutos(String especialidad) {
        try (Connection c = conexiones.abrir()) {
            return duracionEspecialidad(c, especialidad);
        } catch (SQLException e) {
            throw new ErrorPersistencia("No se pudo leer la duración de la prueba", e);
        }
    }

    private static int duracionEspecialidad(Connection c, String especialidad) throws SQLException {
        if (especialidad == null || especialidad.isBlank()) {
            return DURACION_POR_DEFECTO_MINUTOS;
        }
        try (PreparedStatement ps = c.prepareStatement("SELECT duracion_minutos FROM tipo_prueba WHERE nombre = ?")) {
            ps.setString(1, especialidad);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : DURACION_POR_DEFECTO_MINUTOS;
            }
        }
    }

    private static CitaEntity leerCita(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp(3);
        LocalDateTime fechaHora = ts == null ? null : ts.toLocalDateTime();
        EstadoCitaPaciente estado = mapearEstado(rs.getString(6), rs.getString(7));
        return new CitaEntity(
                rs.getLong(1),
                rs.getString(2),
                fechaHora,
                rs.getString(4),
                rs.getString(5),
                estado);
    }

    static EstadoCitaPaciente mapearEstado(String estadoCita, String estadoPaciente) {
        if ("CANCELADA".equals(estadoCita)) {
            return EstadoCitaPaciente.CANCELADA;
        }
        if ("REALIZADA".equals(estadoCita)) {
            return EstadoCitaPaciente.FINALIZADA;
        }
        if (estadoPaciente != null && !estadoPaciente.isBlank()) {
            return EstadoCitaPaciente.valueOf(estadoPaciente);
        }
        return EstadoCitaPaciente.PENDIENTE;
    }
}

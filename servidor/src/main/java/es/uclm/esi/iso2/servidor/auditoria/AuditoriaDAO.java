package es.uclm.esi.iso2.servidor.auditoria;

import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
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
 * DAO de CU19. Solo ejecuta {@code INSERT} y {@code SELECT} (RN-03 y RN-10).
 */
public class AuditoriaDAO implements IAuditoriaDAO {

    private static final String SELECT = "SELECT id, fecha_hora, id_usuario, rol, operacion, "
            + "descripcion_operacion, modulo, entidad, id_entidad, paciente, resultado, motivo, detalle, "
            + "acceso_clinico FROM auditoria";

    private static final String INSERT = "INSERT INTO auditoria (fecha_hora, id_usuario, rol, operacion, "
            + "descripcion_operacion, modulo, entidad, id_entidad, paciente, resultado, motivo, detalle, "
            + "acceso_clinico) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private final FabricaConexiones conexiones;

    public AuditoriaDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    @Override
    public long insertar(EventoAuditoria evento) {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, Timestamp.valueOf(evento.fechaHora()));
            ps.setString(2, evento.idUsuario());
            ps.setString(3, evento.rol().name());
            ps.setString(4, evento.operacion());
            ps.setString(5, evento.descripcionOperacion());
            ps.setString(6, evento.modulo());
            ps.setString(7, evento.entidad());
            ps.setString(8, evento.idEntidad());
            ps.setString(9, evento.paciente());
            ps.setString(10, evento.resultado().name());
            ps.setString(11, evento.motivo());
            ps.setString(12, evento.detalle());
            ps.setBoolean(13, evento.accesoClinico());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getLong(1);
                }
            }
            throw new ErrorPersistencia("La base de datos no devolvió el id del evento de auditoría", null);
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al insertar el evento de auditoría", e);
        }
    }

    @Override
    public List<EventoAuditoria> buscar(FiltroAuditoria filtro, int limite, int desplazamiento) {
        List<Object> valores = new ArrayList<>();
        String sql = SELECT + where(filtro, valores) + " ORDER BY fecha_hora DESC, id DESC LIMIT ? OFFSET ?";
        valores.add(limite);
        valores.add(desplazamiento);
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            enlazar(ps, valores);
            List<EventoAuditoria> eventos = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    eventos.add(evento(rs));
                }
            }
            return eventos;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar la auditoría", e);
        }
    }

    @Override
    public long contar(FiltroAuditoria filtro) {
        List<Object> valores = new ArrayList<>();
        String sql = "SELECT COUNT(*) FROM auditoria" + where(filtro, valores);
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            enlazar(ps, valores);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al contar los eventos de auditoría", e);
        }
    }

    @Override
    public boolean existeUsuario(String idUsuario) {
        String sql = "SELECT (SELECT COUNT(*) FROM usuario WHERE id = ?) "
                + "+ (SELECT COUNT(*) FROM auditoria WHERE id_usuario = ?)";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, idUsuario);
            ps.setString(2, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1) > 0;
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al comprobar el usuario del filtro de auditoría", e);
        }
    }

    @Override
    public Optional<EventoAuditoria> buscarPorId(long id) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(SELECT + " WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(evento(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar el evento de auditoría", e);
        }
    }

    private static String where(FiltroAuditoria filtro, List<Object> valores) {
        StringBuilder sql = new StringBuilder(" WHERE 1 = 1");
        if (filtro.desde() != null) {
            sql.append(" AND fecha_hora >= ?");
            valores.add(Timestamp.valueOf(filtro.desde().atStartOfDay()));
        }
        if (filtro.hasta() != null) {
            sql.append(" AND fecha_hora < ?");
            valores.add(Timestamp.valueOf(filtro.hasta().plusDays(1).atStartOfDay()));
        }
        if (!filtro.usuario().isEmpty()) {
            sql.append(" AND id_usuario = ?");
            valores.add(filtro.usuario());
        }
        if (!filtro.operacion().isEmpty()) {
            sql.append(" AND operacion = ?");
            valores.add(filtro.operacion());
        }
        if (!filtro.modulo().isEmpty()) {
            sql.append(" AND modulo = ?");
            valores.add(filtro.modulo());
        }
        if (!filtro.paciente().isEmpty()) {
            sql.append(" AND paciente = ?");
            valores.add(filtro.paciente());
        }
        if (filtro.resultado() != null) {
            sql.append(" AND resultado = ?");
            valores.add(filtro.resultado().name());
        }
        if (filtro.tipo() == TipoAuditoria.ACCESOS_CLINICOS) {
            sql.append(" AND acceso_clinico = TRUE");
        }
        return sql.toString();
    }

    private static void enlazar(PreparedStatement ps, List<Object> valores) throws SQLException {
        for (int i = 0; i < valores.size(); i++) {
            ps.setObject(i + 1, valores.get(i));
        }
    }

    private static EventoAuditoria evento(ResultSet rs) throws SQLException {
        return new EventoAuditoria(
                rs.getLong("id"),
                fecha(rs),
                rs.getString("id_usuario"),
                Rol.valueOf(rs.getString("rol")),
                rs.getString("operacion"),
                rs.getString("descripcion_operacion"),
                rs.getString("modulo"),
                rs.getString("entidad"),
                rs.getString("id_entidad"),
                rs.getString("paciente"),
                ResultadoEvento.valueOf(rs.getString("resultado")),
                rs.getString("motivo"),
                rs.getString("detalle"),
                rs.getBoolean("acceso_clinico"));
    }

    private static LocalDateTime fecha(ResultSet rs) throws SQLException {
        Timestamp t = rs.getTimestamp("fecha_hora");
        return t == null ? null : t.toLocalDateTime();
    }
}

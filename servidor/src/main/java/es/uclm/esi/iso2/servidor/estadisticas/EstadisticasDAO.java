package es.uclm.esi.iso2.servidor.estadisticas;

import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Lectura de los datos de las estadísticas del médico (DEC-130).
 *
 * <p>Lee las tablas de CU06 ({@code solicitud}), CU13 ({@code cita}) y CU10 ({@code prueba}) solo
 * con {@code SELECT} (RN-06). No pide el DNI ni el nombre del paciente. Las cuentas las hace
 * {@link CalculadoraEstadisticas}.</p>
 */
public class EstadisticasDAO implements IEstadisticasDAO {

    /**
     * Una fila por solicitud: la cita solo si no está cancelada y la prueba solo si está realizada.
     * {@code id_cita} y {@code id_solicitud} son únicos, así que los LEFT JOIN no repiten filas.
     */
    private static final String SOLICITUDES = "SELECT s.id_tipo_prueba, s.prioridad, s.estado, s.fecha_solicitud, "
            + "c.inicio, c.id_recurso, c.duracion_minutos, p.fecha_hora_realizacion "
            + "FROM solicitud s "
            + "LEFT JOIN cita c ON c.id = s.id_cita AND c.estado <> 'CANCELADA' "
            + "LEFT JOIN prueba p ON p.id_solicitud = s.id AND p.estado = 'REALIZADA' "
            + "WHERE s.fecha_solicitud >= ? AND s.fecha_solicitud < ?";

    private final FabricaConexiones conexiones;

    public EstadisticasDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    @Override
    public List<DatoSolicitudMedico> solicitudes(String idMedico, LocalDate desde, LocalDate hasta,
                                                 Integer idTipoPrueba) {
        String sql = SOLICITUDES + (idMedico == null ? "" : " AND s.id_medico = ?")
                + (idTipoPrueba == null ? "" : " AND s.id_tipo_prueba = ?");
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            ps.setObject(i++, desde.atStartOfDay());
            ps.setObject(i++, hasta.plusDays(1).atStartOfDay());
            if (idMedico != null) {
                ps.setString(i++, idMedico);
            }
            if (idTipoPrueba != null) {
                ps.setInt(i, idTipoPrueba);
            }
            List<DatoSolicitudMedico> filas = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(fila(rs));
                }
            }
            return filas;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar los datos de las estadísticas del médico", e);
        }
    }

    private static DatoSolicitudMedico fila(ResultSet rs) throws SQLException {
        LocalDateTime cita = rs.getObject(5, LocalDateTime.class);
        Integer idRecurso = cita == null ? null : rs.getInt(6);
        int minutos = cita == null ? 0 : rs.getInt(7);
        LocalDateTime realizacion = rs.getObject(8, LocalDateTime.class);
        return new DatoSolicitudMedico(rs.getInt(1), Prioridad.valueOf(rs.getString(2)),
                EstadoSolicitud.valueOf(rs.getString(3)), rs.getObject(4, LocalDateTime.class).toLocalDate(),
                cita == null ? null : cita.toLocalDate(), idRecurso, minutos,
                realizacion == null ? null : realizacion.toLocalDate());
    }
}

package es.uclm.esi.iso2.servidor.seguimientos;

import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementación JDBC de {@link ISeguimientoDAO} compatible con MySQL y H2 (DEC-092 y DEC-093).
 */
public class SeguimientoDAO implements ISeguimientoDAO {

    private static final String COLUMNAS = "id, dni_paciente, id_medico, id_tipo_prueba, indicacion_clinica, "
            + "justificacion, prioridad, intervalo_periodicidad, unidad_periodicidad, fecha_primera_revision, "
            + "fecha_proxima_revision, fecha_fin, max_revisiones, revisiones_generadas, fecha_prescripcion, "
            + "estado, motivo_finalizacion, fecha_finalizacion";

    private static final String ORDEN = " ORDER BY CASE WHEN estado = 'ACTIVO' THEN 0 ELSE 1 END, "
            + "CASE WHEN fecha_proxima_revision IS NULL THEN 1 ELSE 0 END, fecha_proxima_revision ASC, "
            + "fecha_finalizacion DESC, id DESC";

    private static final String INSERTAR = "INSERT INTO prescripcion_seguimiento "
            + "(dni_paciente, id_medico, id_tipo_prueba, indicacion_clinica, justificacion, prioridad, "
            + "intervalo_periodicidad, unidad_periodicidad, fecha_primera_revision, fecha_proxima_revision, "
            + "fecha_fin, max_revisiones, revisiones_generadas, fecha_prescripcion, estado, "
            + "motivo_finalizacion, fecha_finalizacion) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String BUSCAR_POR_ID = "SELECT " + COLUMNAS + " FROM prescripcion_seguimiento WHERE id = ?";

    private static final String BUSCAR_POR_PACIENTE = "SELECT " + COLUMNAS
            + " FROM prescripcion_seguimiento WHERE dni_paciente = ?" + ORDEN;

    private static final String BUSCAR_ACTIVOS_HASTA = "SELECT " + COLUMNAS
            + " FROM prescripcion_seguimiento WHERE estado = 'ACTIVO' "
            + "AND fecha_proxima_revision IS NOT NULL AND fecha_proxima_revision <= ? "
            + "ORDER BY fecha_proxima_revision ASC, id ASC";

    private static final String EXISTE_CICLO = "SELECT COUNT(*) FROM ciclo_seguimiento "
            + "WHERE id_seguimiento = ? AND numero_ciclo = ?";

    private static final String INSERTAR_CICLO = "INSERT INTO ciclo_seguimiento "
            + "(id_seguimiento, numero_ciclo, fecha_prevista, id_solicitud, fecha_generacion) "
            + "VALUES (?, ?, ?, ?, ?)";

    private static final String LISTAR_CICLOS = "SELECT id_seguimiento, numero_ciclo, fecha_prevista, "
            + "id_solicitud, fecha_generacion FROM ciclo_seguimiento "
            + "WHERE id_seguimiento = ? ORDER BY numero_ciclo ASC";

    private static final String ACTUALIZAR_AVANCE = "UPDATE prescripcion_seguimiento "
            + "SET revisiones_generadas = ?, fecha_proxima_revision = ?, estado = ?, "
            + "motivo_finalizacion = ?, fecha_finalizacion = ? "
            + "WHERE id = ? AND estado = 'ACTIVO'";

    private static final String MARCAR_FINALIZADO = "UPDATE prescripcion_seguimiento "
            + "SET estado = 'FINALIZADO', fecha_proxima_revision = NULL, "
            + "motivo_finalizacion = ?, fecha_finalizacion = ? "
            + "WHERE id = ? AND estado = 'ACTIVO'";

    private final FabricaConexiones conexiones;

    public SeguimientoDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    @Override
    public PrescripcionSeguimiento crear(PrescripcionSeguimiento s) {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, s.dniPaciente());
            ps.setString(2, s.idMedico());
            ps.setInt(3, s.idTipoPrueba());
            ps.setString(4, s.indicacionClinica());
            ps.setString(5, s.justificacion());
            ps.setString(6, s.prioridad().name());
            ps.setInt(7, s.intervaloPeriodicidad());
            ps.setString(8, s.unidadPeriodicidad().name());
            ps.setDate(9, Date.valueOf(s.fechaPrimeraRevision()));
            ponerFechaOpcional(ps, 10, s.fechaProximaRevision());
            ponerFechaOpcional(ps, 11, s.fechaFin());
            if (s.maxRevisiones() == null) {
                ps.setNull(12, Types.INTEGER);
            } else {
                ps.setInt(12, s.maxRevisiones());
            }
            ps.setInt(13, s.revisionesGeneradas());
            ps.setTimestamp(14, Timestamp.valueOf(s.fechaPrescripcion()));
            ps.setString(15, s.estado().name());
            ponerTextoOpcional(ps, 16, s.motivoFinalizacion());
            ponerFechaHoraOpcional(ps, 17, s.fechaFinalizacion());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new ErrorPersistencia("La base de datos no devolvió el identificador del seguimiento", null);
                }
                long id = claves.getLong(1);
                return new PrescripcionSeguimiento(
                        id, s.dniPaciente(), s.idMedico(), s.idTipoPrueba(), s.indicacionClinica(),
                        s.justificacion(), s.prioridad(), s.intervaloPeriodicidad(), s.unidadPeriodicidad(),
                        s.fechaPrimeraRevision(), s.fechaProximaRevision(), s.fechaFin(), s.maxRevisiones(),
                        s.revisionesGeneradas(), s.fechaPrescripcion(), s.estado(),
                        s.motivoFinalizacion(), s.fechaFinalizacion());
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al guardar la prescripción de seguimiento", e);
        }
    }

    @Override
    public List<PrescripcionSeguimiento> buscarPorMedico(String idMedico, FiltroSeguimientosDTO filtro) {
        FiltroSeguimientosDTO f = filtro == null ? FiltroSeguimientosDTO.SIN_FILTROS : filtro;
        StringBuilder sql = new StringBuilder("SELECT ").append(COLUMNAS)
                .append(" FROM prescripcion_seguimiento WHERE id_medico = ?");
        List<Object> params = new ArrayList<>();
        params.add(idMedico);

        if (f.dniPaciente() != null && !f.dniPaciente().isBlank()) {
            sql.append(" AND dni_paciente = ?");
            params.add(Paciente.normalizarDni(f.dniPaciente()));
        }
        if (f.idTipoPrueba() != null) {
            sql.append(" AND id_tipo_prueba = ?");
            params.add(f.idTipoPrueba());
        }
        if (f.estado() != null) {
            sql.append(" AND estado = ?");
            params.add(f.estado().name());
        }
        sql.append(ORDEN);

        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            return leerLista(ps);
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar las prescripciones de seguimiento", e);
        }
    }

    @Override
    public List<PrescripcionSeguimiento> buscarPorPaciente(String dniPaciente) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(BUSCAR_POR_PACIENTE)) {
            ps.setString(1, dniPaciente);
            return leerLista(ps);
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar los seguimientos del paciente", e);
        }
    }

    @Override
    public Optional<PrescripcionSeguimiento> buscarPorId(long id) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(BUSCAR_POR_ID)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leerSeguimiento(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar la prescripción de seguimiento", e);
        }
    }

    @Override
    public List<PrescripcionSeguimiento> buscarActivosHasta(LocalDate fechaLimite) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(BUSCAR_ACTIVOS_HASTA)) {
            ps.setDate(1, Date.valueOf(fechaLimite));
            return leerLista(ps);
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar los seguimientos activos pendientes de generación", e);
        }
    }

    @Override
    public boolean existeCiclo(long idSeguimiento, int numeroCiclo) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(EXISTE_CICLO)) {
            ps.setLong(1, idSeguimiento);
            ps.setInt(2, numeroCiclo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al comprobar el ciclo de seguimiento", e);
        }
    }

    @Override
    public void registrarCiclo(CicloSeguimiento ciclo) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(INSERTAR_CICLO)) {
            ps.setLong(1, ciclo.idSeguimiento());
            ps.setInt(2, ciclo.numeroCiclo());
            ps.setDate(3, Date.valueOf(ciclo.fechaPrevista()));
            ps.setLong(4, ciclo.idSolicitud());
            ps.setTimestamp(5, Timestamp.valueOf(ciclo.fechaGeneracion()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al registrar el ciclo de seguimiento", e);
        }
    }

    @Override
    public List<CicloSeguimiento> listarCiclos(long idSeguimiento) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(LISTAR_CICLOS)) {
            ps.setLong(1, idSeguimiento);
            List<CicloSeguimiento> ciclos = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ciclos.add(new CicloSeguimiento(
                            rs.getLong(1),
                            rs.getInt(2),
                            rs.getDate(3).toLocalDate(),
                            rs.getLong(4),
                            rs.getTimestamp(5).toLocalDateTime()));
                }
            }
            return ciclos;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al listar los ciclos del seguimiento", e);
        }
    }

    @Override
    public boolean actualizarAvance(long id, int revisionesGeneradas, LocalDate fechaProximaRevision,
            EstadoSeguimiento estado, String motivoFinalizacion, LocalDateTime fechaFinalizacion) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(ACTUALIZAR_AVANCE)) {
            ps.setInt(1, revisionesGeneradas);
            ponerFechaOpcional(ps, 2, fechaProximaRevision);
            ps.setString(3, estado.name());
            ponerTextoOpcional(ps, 4, motivoFinalizacion);
            ponerFechaHoraOpcional(ps, 5, fechaFinalizacion);
            ps.setLong(6, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al actualizar el avance del seguimiento", e);
        }
    }

    @Override
    public boolean marcarFinalizado(long id, String motivoFinalizacion, LocalDateTime fechaFinalizacion) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(MARCAR_FINALIZADO)) {
            ps.setString(1, motivoFinalizacion);
            ps.setTimestamp(2, Timestamp.valueOf(fechaFinalizacion));
            ps.setLong(3, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al finalizar el seguimiento", e);
        }
    }

    private static List<PrescripcionSeguimiento> leerLista(PreparedStatement ps) throws SQLException {
        List<PrescripcionSeguimiento> lista = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(leerSeguimiento(rs));
            }
        }
        return lista;
    }

    private static PrescripcionSeguimiento leerSeguimiento(ResultSet rs) throws SQLException {
        Date fProx = rs.getDate(11);
        Date fFin = rs.getDate(12);
        int maxRevRaw = rs.getInt(13);
        Integer maxRev = rs.wasNull() ? null : maxRevRaw;
        Timestamp fFinEst = rs.getTimestamp(18);
        return new PrescripcionSeguimiento(
                rs.getLong(1),
                rs.getString(2),
                rs.getString(3),
                rs.getInt(4),
                rs.getString(5),
                rs.getString(6),
                Prioridad.valueOf(rs.getString(7)),
                rs.getInt(8),
                UnidadPeriodicidad.valueOf(rs.getString(9)),
                rs.getDate(10).toLocalDate(),
                fProx == null ? null : fProx.toLocalDate(),
                fFin == null ? null : fFin.toLocalDate(),
                maxRev,
                rs.getInt(14),
                rs.getTimestamp(15).toLocalDateTime(),
                EstadoSeguimiento.valueOf(rs.getString(16)),
                rs.getString(17),
                fFinEst == null ? null : fFinEst.toLocalDateTime());
    }

    private static void ponerFechaOpcional(PreparedStatement ps, int idx, LocalDate f) throws SQLException {
        if (f == null) {
            ps.setNull(idx, Types.DATE);
        } else {
            ps.setDate(idx, Date.valueOf(f));
        }
    }

    private static void ponerFechaHoraOpcional(PreparedStatement ps, int idx, LocalDateTime fh) throws SQLException {
        if (fh == null) {
            ps.setNull(idx, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(idx, Timestamp.valueOf(fh));
        }
    }

    private static void ponerTextoOpcional(PreparedStatement ps, int idx, String texto) throws SQLException {
        if (texto == null || texto.isBlank()) {
            ps.setNull(idx, Types.VARCHAR);
        } else {
            ps.setString(idx, texto);
        }
    }

    @Override
    public boolean eliminar(long id) {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement("DELETE FROM prescripcion_seguimiento WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al eliminar la prescripción de seguimiento", e);
        }
    }
}

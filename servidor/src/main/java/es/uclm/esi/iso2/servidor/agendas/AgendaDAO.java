package es.uclm.esi.iso2.servidor.agendas;

import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.EstadoAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Acceso a las tablas {@code agenda}, {@code franja_agenda} y {@code recurso} con JDBC (DEC-121).
 */
public class AgendaDAO {

    private static final String COLUMNAS_AGENDA =
            "id, id_recurso, fecha, apertura, cierre, estado, observaciones";
    private static final String COLUMNAS_FRANJA =
            "id, id_agenda, inicio, fin, estado, motivo_bloqueo";

    private final FabricaConexiones conexiones;

    public AgendaDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    // ---- Consultas ----

    public Optional<Agenda> buscarPorRecursoYFecha(int idRecurso, LocalDate fecha) {
        String sql = "SELECT " + COLUMNAS_AGENDA + " FROM agenda WHERE id_recurso = ? AND fecha = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idRecurso);
            ps.setObject(2, fecha);
            Agenda agenda;
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                agenda = leerAgenda(rs);
            }
            return Optional.of(agenda.conFranjas(listarFranjas(c, agenda.id())));
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar la agenda", e);
        }
    }

    public Optional<Agenda> buscarPorId(long id) {
        String sql = "SELECT " + COLUMNAS_AGENDA + " FROM agenda WHERE id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            Agenda agenda;
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                agenda = leerAgenda(rs);
            }
            return Optional.of(agenda.conFranjas(listarFranjas(c, agenda.id())));
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar la agenda", e);
        }
    }

    /**
     * Agendas que cumplen los filtros, ordenadas por fecha. Un filtro {@code null} no se aplica.
     */
    public List<Agenda> buscar(Integer idRecurso, LocalDate desde, LocalDate hasta) {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNAS_AGENDA + " FROM agenda WHERE 1 = 1");
        List<Object> valores = new ArrayList<>();
        if (idRecurso != null) {
            sql.append(" AND id_recurso = ?");
            valores.add(idRecurso);
        }
        if (desde != null) {
            sql.append(" AND fecha >= ?");
            valores.add(desde);
        }
        if (hasta != null) {
            sql.append(" AND fecha <= ?");
            valores.add(hasta);
        }
        sql.append(" ORDER BY fecha, id");
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < valores.size(); i++) {
                ps.setObject(i + 1, valores.get(i));
            }
            List<Agenda> agendas = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    agendas.add(leerAgenda(rs));
                }
            }
            for (int i = 0; i < agendas.size(); i++) {
                Agenda agenda = agendas.get(i);
                agendas.set(i, agenda.conFranjas(listarFranjas(c, agenda.id())));
            }
            return agendas;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar agendas", e);
        }
    }

    public Optional<FranjaAgenda> buscarFranja(long idAgenda, long idFranja) {
        String sql = "SELECT " + COLUMNAS_FRANJA + " FROM franja_agenda WHERE id_agenda = ? AND id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idAgenda);
            ps.setLong(2, idFranja);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leerFranja(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar la franja", e);
        }
    }

    public boolean existeRecurso(int idRecurso) {
        String sql = "SELECT id FROM recurso WHERE id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idRecurso);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al comprobar el recurso", e);
        }
    }

    /**
     * Indica si una franja de la agenda se solapa con {@code [inicio, fin)}, sin contar la franja
     * indicada ({@code idFranjaExcluir}; {@code 0} para una franja nueva).
     */
    public boolean haySolape(long idAgenda, long idFranjaExcluir, LocalTime inicio, LocalTime fin) {
        try (Connection c = conexiones.abrir()) {
            return haySolape(c, idAgenda, idFranjaExcluir, inicio, fin);
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al comprobar el solape de la franja", e);
        }
    }

    // ---- Escritura ----

    /** Guarda una agenda nueva y la devuelve con su identificador. */
    public Agenda crear(Agenda agenda) {
        String sql = "INSERT INTO agenda (id_recurso, fecha, apertura, cierre, estado, observaciones) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, agenda.idRecurso());
            ps.setObject(2, agenda.fecha());
            ps.setObject(3, agenda.apertura());
            ps.setObject(4, agenda.cierre());
            ps.setString(5, agenda.estado().name());
            ps.setString(6, vacio(agenda.observaciones()));
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return new Agenda(claves.getLong(1), agenda.idRecurso(), agenda.fecha(), agenda.apertura(),
                        agenda.cierre(), agenda.estado(), agenda.observaciones(), agenda.franjas());
            }
        } catch (SQLException e) {
            if (esDuplicado(e)) {
                throw new AgendaException(CodigoError.AGENDA_YA_EXISTE);
            }
            throw new ErrorPersistencia("Error al crear la agenda", e);
        }
    }

    /** Cambia el estado de la agenda. */
    public boolean cambiarEstado(long id, EstadoAgenda estado) {
        String sql = "UPDATE agenda SET estado = ? WHERE id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, estado.name());
            ps.setLong(2, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al cambiar el estado de la agenda", e);
        }
    }

    /** Borra la agenda; sus franjas se borran en cascada. */
    public boolean borrar(long id) {
        String sql = "DELETE FROM agenda WHERE id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al borrar la agenda", e);
        }
    }

    /**
     * Añade una franja a la agenda. Bloquea la agenda y comprueba los solapes dentro de la misma
     * transacción, para que dos peticiones simultáneas no creen franjas solapadas.
     */
    public FranjaAgenda anadirFranja(long idAgenda, FranjaAgenda franja) {
        try (Connection c = conexiones.abrir()) {
            c.setAutoCommit(false);
            try {
                bloquear(c, idAgenda);
                if (haySolape(c, idAgenda, 0, franja.inicio(), franja.fin())) {
                    throw new AgendaException(CodigoError.FRANJA_SOLAPADA);
                }
                FranjaAgenda creada = insertarFranja(c, idAgenda, franja);
                c.commit();
                return creada;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al añadir la franja", e);
        }
    }

    /**
     * Modifica una franja. Bloquea la agenda y comprueba los solapes sin contar la propia franja.
     *
     * @return {@code true} si se ha modificado
     */
    public boolean modificarFranja(long idAgenda, FranjaAgenda franja) {
        try (Connection c = conexiones.abrir()) {
            c.setAutoCommit(false);
            try {
                bloquear(c, idAgenda);
                if (haySolape(c, idAgenda, franja.id(), franja.inicio(), franja.fin())) {
                    throw new AgendaException(CodigoError.FRANJA_SOLAPADA);
                }
                boolean modificada = actualizarFranja(c, idAgenda, franja);
                c.commit();
                return modificada;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al modificar la franja", e);
        }
    }

    // ---- Auxiliares ----

    private static void bloquear(Connection c, long idAgenda) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM agenda WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, idAgenda);
            ps.executeQuery().close();
        }
    }

    private static boolean haySolape(Connection c, long idAgenda, long idFranjaExcluir, LocalTime inicio,
            LocalTime fin) throws SQLException {
        String sql = "SELECT id FROM franja_agenda WHERE id_agenda = ? AND id <> ? AND inicio < ? AND fin > ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idAgenda);
            ps.setLong(2, idFranjaExcluir);
            ps.setObject(3, fin);
            ps.setObject(4, inicio);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static List<FranjaAgenda> listarFranjas(Connection c, long idAgenda) throws SQLException {
        String sql = "SELECT " + COLUMNAS_FRANJA + " FROM franja_agenda WHERE id_agenda = ? ORDER BY inicio, id";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idAgenda);
            List<FranjaAgenda> franjas = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    franjas.add(leerFranja(rs));
                }
            }
            return franjas;
        }
    }

    private static FranjaAgenda insertarFranja(Connection c, long idAgenda, FranjaAgenda franja)
            throws SQLException {
        String sql = "INSERT INTO franja_agenda (id_agenda, inicio, fin, estado, motivo_bloqueo) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, idAgenda);
            ps.setObject(2, franja.inicio());
            ps.setObject(3, franja.fin());
            ps.setString(4, franja.estado().name());
            ps.setString(5, vacio(franja.motivoBloqueo()));
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return new FranjaAgenda(claves.getLong(1), franja.inicio(), franja.fin(), franja.estado(),
                        franja.motivoBloqueo());
            }
        }
    }

    private static boolean actualizarFranja(Connection c, long idAgenda, FranjaAgenda franja)
            throws SQLException {
        String sql = "UPDATE franja_agenda SET inicio = ?, fin = ?, estado = ?, motivo_bloqueo = ? "
                + "WHERE id = ? AND id_agenda = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, franja.inicio());
            ps.setObject(2, franja.fin());
            ps.setString(3, franja.estado().name());
            ps.setString(4, vacio(franja.motivoBloqueo()));
            ps.setLong(5, franja.id());
            ps.setLong(6, idAgenda);
            return ps.executeUpdate() == 1;
        }
    }

    private static Agenda leerAgenda(ResultSet rs) throws SQLException {
        return new Agenda(
                rs.getLong("id"),
                rs.getInt("id_recurso"),
                rs.getObject("fecha", LocalDate.class),
                rs.getObject("apertura", LocalTime.class),
                rs.getObject("cierre", LocalTime.class),
                EstadoAgenda.valueOf(rs.getString("estado")),
                rs.getString("observaciones"),
                List.of());
    }

    private static FranjaAgenda leerFranja(ResultSet rs) throws SQLException {
        return new FranjaAgenda(
                rs.getLong("id"),
                rs.getObject("inicio", LocalTime.class),
                rs.getObject("fin", LocalTime.class),
                EstadoFranja.valueOf(rs.getString("estado")),
                rs.getString("motivo_bloqueo"));
    }

    private static String vacio(String texto) {
        return texto == null || texto.isEmpty() ? null : texto;
    }

    /** Una violación de la clave única de {@code (id_recurso, fecha)} (H2 o MySQL). */
    private static boolean esDuplicado(SQLException e) {
        String estado = e.getSQLState();
        String mensaje = e.getMessage() == null ? "" : e.getMessage().toLowerCase(Locale.ROOT);
        return estado != null && estado.startsWith("23")
                && (mensaje.contains("uk_agenda") || mensaje.contains("unique") || mensaje.contains("duplicate"));
    }
}

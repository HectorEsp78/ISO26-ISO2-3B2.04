package es.uclm.esi.iso2.servidor.listasespera;

import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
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
 * Acceso JDBC a la tabla {@code lista_espera} (CU15, compatible con MySQL y H2 en modo MySQL).
 */
public class ListaEsperaDAO implements IListaEsperaDAO {

    private static final String COLUMNAS =
            "id, id_solicitud, dni_paciente, id_tipo_prueba, prioridad, fecha_entrada, estado, "
                    + "motivo_cambio_prioridad, motivo_retirada, id_cita_asignada, fecha_resolucion, observaciones";

    private static final String COLUMNAS_INSERT =
            "id_solicitud, dni_paciente, id_tipo_prueba, prioridad, fecha_entrada, estado, "
                    + "motivo_cambio_prioridad, motivo_retirada, id_cita_asignada, fecha_resolucion, observaciones";

    private static final String ORDEN =
            " ORDER BY CASE prioridad WHEN 'URGENTE' THEN 1 WHEN 'PREFERENTE' THEN 2 ELSE 3 END, "
                    + "fecha_entrada ASC, id ASC";

    private final FabricaConexiones conexiones;

    public ListaEsperaDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    @Override
    public List<EntradaListaEspera> buscar(FiltroListaEsperaDTO filtro) {
        FiltroListaEsperaDTO f = filtro == null ? FiltroListaEsperaDTO.SIN_FILTROS : filtro;
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNAS + " FROM lista_espera WHERE 1 = 1");
        List<Object> valores = new ArrayList<>();
        if (f.idTipoPrueba() != null) {
            sql.append(" AND id_tipo_prueba = ?");
            valores.add(f.idTipoPrueba());
        }
        if (f.prioridad() != null) {
            sql.append(" AND prioridad = ?");
            valores.add(f.prioridad().name());
        }
        if (f.estado() != null) {
            sql.append(" AND estado = ?");
            valores.add(f.estado().name());
        }
        if (f.dniPaciente() != null && !f.dniPaciente().isBlank()) {
            sql.append(" AND dni_paciente = ?");
            valores.add(f.dniPaciente());
        }
        sql.append(ORDEN);
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < valores.size(); i++) {
                ps.setObject(i + 1, valores.get(i));
            }
            List<EntradaListaEspera> entradas = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    entradas.add(leer(rs));
                }
            }
            return entradas;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar entradas en la lista de espera", e);
        }
    }

    @Override
    public Optional<EntradaListaEspera> buscarPorId(long id) {
        String sql = "SELECT " + COLUMNAS + " FROM lista_espera WHERE id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leer(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar la entrada de lista de espera", e);
        }
    }

    @Override
    public boolean existeActivaPorSolicitud(long idSolicitud) {
        String sql = "SELECT COUNT(*) FROM lista_espera WHERE id_solicitud = ? AND estado = 'EN_ESPERA'";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idSolicitud);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al comprobar duplicados en la lista de espera", e);
        }
    }

    @Override
    public EntradaListaEspera crear(EntradaListaEspera entrada) {
        String sql = "INSERT INTO lista_espera (" + COLUMNAS_INSERT
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, entrada.idSolicitud());
            ps.setString(2, entrada.dniPaciente());
            ps.setInt(3, entrada.idTipoPrueba());
            ps.setString(4, entrada.prioridad().name());
            ps.setObject(5, entrada.fechaEntrada());
            ps.setString(6, entrada.estado().name());
            ps.setString(7, vacioANull(entrada.motivoCambioPrioridad()));
            ps.setString(8, vacioANull(entrada.motivoRetirada()));
            if (entrada.idCitaAsignada() == null) {
                ps.setNull(9, Types.BIGINT);
            } else {
                ps.setLong(9, entrada.idCitaAsignada());
            }
            if (entrada.fechaResolucion() == null) {
                ps.setNull(10, Types.TIMESTAMP);
            } else {
                ps.setObject(10, entrada.fechaResolucion());
            }
            ps.setString(11, vacioANull(entrada.observaciones()));
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return entrada.conId(claves.getLong(1));
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al crear la entrada en la lista de espera", e);
        }
    }

    @Override
    public boolean actualizarPrioridad(long id, Prioridad prioridad, String motivo) {
        String sql = "UPDATE lista_espera SET prioridad = ?, motivo_cambio_prioridad = ? "
                + "WHERE id = ? AND estado = 'EN_ESPERA'";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, prioridad.name());
            ps.setString(2, motivo);
            ps.setLong(3, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al actualizar la prioridad en la lista de espera", e);
        }
    }

    @Override
    public boolean marcarAsignada(long id, long idCita, LocalDateTime fechaResolucion) {
        String sql = "UPDATE lista_espera SET estado = 'ASIGNADA', id_cita_asignada = ?, fecha_resolucion = ? "
                + "WHERE id = ? AND estado = 'EN_ESPERA'";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idCita);
            ps.setObject(2, fechaResolucion);
            ps.setLong(3, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al marcar como asignada la entrada de lista de espera", e);
        }
    }

    @Override
    public boolean marcarRetirada(long id, String motivo, LocalDateTime fechaResolucion) {
        String sql = "UPDATE lista_espera SET estado = 'RETIRADA', motivo_retirada = ?, fecha_resolucion = ? "
                + "WHERE id = ? AND estado = 'EN_ESPERA'";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, motivo);
            ps.setObject(2, fechaResolucion);
            ps.setLong(3, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al retirar la entrada de la lista de espera", e);
        }
    }

    private static EntradaListaEspera leer(ResultSet rs) throws SQLException {
        long cita = rs.getLong("id_cita_asignada");
        Long idCita = rs.wasNull() ? null : cita;
        return new EntradaListaEspera(
                rs.getLong("id"),
                rs.getLong("id_solicitud"),
                rs.getString("dni_paciente"),
                rs.getInt("id_tipo_prueba"),
                Prioridad.valueOf(rs.getString("prioridad")),
                rs.getObject("fecha_entrada", LocalDateTime.class),
                EstadoListaEspera.valueOf(rs.getString("estado")),
                rs.getString("motivo_cambio_prioridad"),
                rs.getString("motivo_retirada"),
                idCita,
                rs.getObject("fecha_resolucion", LocalDateTime.class),
                rs.getString("observaciones"));
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isEmpty() ? null : texto;
    }
}

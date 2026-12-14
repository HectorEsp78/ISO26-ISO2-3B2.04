package es.uclm.esi.iso2.servidor.configuracion;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acceso a MySQL de CU17: lee y escribe {@code tipo_prueba} (que ya usan CU06, CU13 y CU14) y
 * {@code horario_centro} (DEC-151).
 */
public class ConfiguracionDAO {

    private static final String COLUMNAS =
            "id, nombre, duracion_minutos, preparacion, requiere_contraste, requiere_consentimiento, activo";

    private final FabricaConexiones conexiones;

    public ConfiguracionDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    // ---- Tipos de prueba ----

    public List<TipoPrueba> listarTipos() {
        String sql = "SELECT " + COLUMNAS + " FROM tipo_prueba ORDER BY nombre, id";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<TipoPrueba> tipos = new ArrayList<>();
            while (rs.next()) {
                tipos.add(leerTipo(rs));
            }
            return tipos;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al leer los tipos de prueba", e);
        }
    }

    public Optional<TipoPrueba> buscarTipo(int id) {
        String sql = "SELECT " + COLUMNAS + " FROM tipo_prueba WHERE id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leerTipo(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar el tipo de prueba", e);
        }
    }

    /** ¿Hay otro tipo (distinto de {@code exceptoId}) con ese nombre, sin distinguir mayúsculas? */
    public boolean existeNombre(String nombre, int exceptoId) {
        String sql = "SELECT COUNT(*) FROM tipo_prueba WHERE LOWER(nombre) = LOWER(?) AND id <> ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nombre);
            ps.setInt(2, exceptoId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al comprobar el nombre del tipo de prueba", e);
        }
    }

    /** Inserta el tipo (activo). Si dos altas coinciden, la restricción UNIQUE da {@code TIPO_PRUEBA_DUPLICADO}. */
    public TipoPrueba insertarTipo(String nombre, int duracionMinutos, String preparacion,
            boolean requiereContraste, boolean requiereConsentimiento) {
        String sql = "INSERT INTO tipo_prueba (nombre, duracion_minutos, preparacion, requiere_contraste, "
                + "requiere_consentimiento, activo) VALUES (?, ?, ?, ?, ?, TRUE)";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nombre);
            ps.setInt(2, duracionMinutos);
            ps.setString(3, preparacion.isEmpty() ? null : preparacion);
            ps.setBoolean(4, requiereContraste);
            ps.setBoolean(5, requiereConsentimiento);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return new TipoPrueba(claves.getInt(1), nombre, duracionMinutos, preparacion, requiereContraste,
                        requiereConsentimiento, true);
            }
        } catch (SQLException e) {
            throw traducir(e, "Error al guardar el tipo de prueba");
        }
    }

    /** Cambia los datos del tipo. @return {@code true} si existe */
    public boolean actualizarTipo(int id, String nombre, int duracionMinutos, String preparacion,
            boolean requiereContraste, boolean requiereConsentimiento) {
        String sql = "UPDATE tipo_prueba SET nombre = ?, duracion_minutos = ?, preparacion = ?, "
                + "requiere_contraste = ?, requiere_consentimiento = ? WHERE id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nombre);
            ps.setInt(2, duracionMinutos);
            ps.setString(3, preparacion.isEmpty() ? null : preparacion);
            ps.setBoolean(4, requiereContraste);
            ps.setBoolean(5, requiereConsentimiento);
            ps.setInt(6, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw traducir(e, "Error al modificar el tipo de prueba");
        }
    }

    /** Activa o desactiva el tipo. @return {@code true} si existe */
    public boolean actualizarEstado(int id, boolean activo) {
        String sql = "UPDATE tipo_prueba SET activo = ? WHERE id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al cambiar el estado del tipo de prueba", e);
        }
    }

    // ---- Horario del centro ----

    public List<TramoSemanal> listarHorario() {
        String sql = "SELECT dia_semana, apertura, cierre FROM horario_centro ORDER BY dia_semana, apertura";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<TramoSemanal> horario = new ArrayList<>();
            while (rs.next()) {
                horario.add(new TramoSemanal(rs.getInt(1), rs.getTime(2).toLocalTime(), rs.getTime(3).toLocalTime()));
            }
            return horario;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al leer el horario del centro", e);
        }
    }

    /** Sustituye los tramos del día en una transacción: o se guardan todos o no cambia nada. */
    public void reemplazarDia(int dia, List<TramoHorario> tramos) {
        try (Connection c = conexiones.abrir()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement borrar = c.prepareStatement("DELETE FROM horario_centro WHERE dia_semana = ?")) {
                    borrar.setInt(1, dia);
                    borrar.executeUpdate();
                }
                try (PreparedStatement insertar = c.prepareStatement(
                        "INSERT INTO horario_centro (dia_semana, apertura, cierre) VALUES (?, ?, ?)")) {
                    for (TramoHorario t : tramos) {
                        insertar.setInt(1, dia);
                        insertar.setTime(2, Time.valueOf(t.apertura()));
                        insertar.setTime(3, Time.valueOf(t.cierre()));
                        insertar.executeUpdate();
                    }
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al guardar el horario del día", e);
        }
    }

    // ---- Auxiliares ----

    private static TipoPrueba leerTipo(ResultSet rs) throws SQLException {
        return new TipoPrueba(rs.getInt("id"), rs.getString("nombre"), rs.getInt("duracion_minutos"),
                rs.getString("preparacion"), rs.getBoolean("requiere_contraste"),
                rs.getBoolean("requiere_consentimiento"), rs.getBoolean("activo"));
    }

    /** Un error de integridad (SQLState 23…) en un tipo de prueba solo puede ser el nombre repetido. */
    private static RuntimeException traducir(SQLException e, String mensaje) {
        String estado = e.getSQLState();
        if (estado != null && estado.startsWith("23")) {
            return new ConfiguracionException(CodigoError.TIPO_PRUEBA_DUPLICADO);
        }
        return new ErrorPersistencia(mensaje, e);
    }
}

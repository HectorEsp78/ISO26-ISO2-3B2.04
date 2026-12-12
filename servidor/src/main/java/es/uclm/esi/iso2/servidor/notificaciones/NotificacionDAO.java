package es.uclm.esi.iso2.servidor.notificaciones;

import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acceso JDBC a la tabla {@code notificacion} (DEC-106). Cada operación abre y cierra su propia
 * conexión. La restricción {@code UNIQUE (tipo, id_origen)} impide guardar dos veces el mismo aviso
 * (RN-03), aunque dos revisiones coincidan. Los cambios de estado son actualizaciones condicionadas
 * al estado anterior, para que un envío y una lectura simultáneos no se pisen.
 */
public class NotificacionDAO {

    private static final String COLUMNAS = "id, dni_paciente, tipo, id_origen, asunto, mensaje, estado, intentos, "
            + "fecha_creacion, fecha_envio, fecha_lectura";

    private final FabricaConexiones conexiones;

    public NotificacionDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    /**
     * Guarda la notificación si no hay otra del mismo tipo y origen; si ya existe, devuelve la existente
     * (sea cual sea su estado), sin cambiarla (RN-03).
     */
    public Notificacion obtenerOCrear(Notificacion nueva) {
        Optional<Notificacion> existente = buscarPorOrigen(nueva.tipo(), nueva.idOrigen());
        if (existente.isPresent()) {
            return existente.get();
        }
        String sql = "INSERT INTO notificacion (dni_paciente, tipo, id_origen, asunto, mensaje, estado, intentos, "
                + "fecha_creacion) VALUES (?, ?, ?, ?, ?, 'PENDIENTE', 0, ?)";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nueva.dniPaciente());
            ps.setString(2, nueva.tipo().name());
            ps.setLong(3, nueva.idOrigen());
            ps.setString(4, nueva.asunto());
            ps.setString(5, nueva.mensaje());
            ps.setObject(6, nueva.fechaCreacion());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return new Notificacion(claves.getLong(1), nueva.dniPaciente(), nueva.tipo(), nueva.idOrigen(),
                        nueva.asunto(), nueva.mensaje(), EstadoNotificacion.PENDIENTE, 0, nueva.fechaCreacion(),
                        null, null);
            }
        } catch (SQLException e) {
            // Dos revisiones a la vez: la otra guardó antes; se devuelve la suya (solo si de verdad existe).
            if (esViolacionDeIntegridad(e)) {
                Optional<Notificacion> otra = buscarPorOrigen(nueva.tipo(), nueva.idOrigen());
                if (otra.isPresent()) {
                    return otra.get();
                }
            }
            throw new ErrorPersistencia("Error al guardar la notificación", e);
        }
    }

    public Optional<Notificacion> buscarPorId(long id) {
        return buscarUna("SELECT " + COLUMNAS + " FROM notificacion WHERE id = ?", ps -> ps.setLong(1, id),
                "Error al buscar la notificación");
    }

    public Optional<Notificacion> buscarPorOrigen(TipoNotificacion tipo, long idOrigen) {
        return buscarUna("SELECT " + COLUMNAS + " FROM notificacion WHERE tipo = ? AND id_origen = ?", ps -> {
            ps.setString(1, tipo.name());
            ps.setLong(2, idOrigen);
        }, "Error al buscar la notificación");
    }

    /** Notificaciones del paciente, de la más reciente a la más antigua. */
    public List<Notificacion> buscarDelPaciente(String dni) {
        return buscarVarias("SELECT " + COLUMNAS + " FROM notificacion WHERE dni_paciente = ? "
                + "ORDER BY fecha_creacion DESC, id DESC", ps -> ps.setString(1, dni),
                "Error al listar las notificaciones del paciente");
    }

    /** Notificaciones {@code PENDIENTE} con menos de {@code maxIntentos} intentos, por orden de creación. */
    public List<Notificacion> buscarPendientes(int maxIntentos) {
        return buscarVarias("SELECT " + COLUMNAS + " FROM notificacion WHERE estado = 'PENDIENTE' "
                + "AND intentos < ? ORDER BY id", ps -> ps.setInt(1, maxIntentos),
                "Error al buscar las notificaciones pendientes");
    }

    /**
     * Marca la notificación como {@code ENVIADA} y cuenta el intento, solo si sigue {@code PENDIENTE}.
     *
     * @return si cambió alguna fila
     */
    public boolean registrarEnvio(long id, LocalDateTime fecha) {
        return actualizar("UPDATE notificacion SET estado = 'ENVIADA', intentos = intentos + 1, fecha_envio = ? "
                + "WHERE id = ? AND estado = 'PENDIENTE'", ps -> {
                    ps.setObject(1, fecha);
                    ps.setLong(2, id);
                }, "Error al registrar el envío");
    }

    /**
     * Cuenta un intento de envío fallido, solo si sigue {@code PENDIENTE}.
     *
     * @return si cambió alguna fila
     */
    public boolean registrarIntentoFallido(long id) {
        return actualizar("UPDATE notificacion SET intentos = intentos + 1 WHERE id = ? AND estado = 'PENDIENTE'",
                ps -> ps.setLong(1, id), "Error al registrar el intento fallido");
    }

    /**
     * Pasa la notificación a {@code LEIDA} con la fecha de lectura, solo si no lo estaba ya (así se
     * conserva la fecha de la primera lectura).
     *
     * @return si cambió alguna fila
     */
    public boolean marcarLeida(long id, LocalDateTime fecha) {
        return actualizar("UPDATE notificacion SET estado = 'LEIDA', fecha_lectura = ? "
                + "WHERE id = ? AND estado <> 'LEIDA'", ps -> {
                    ps.setObject(1, fecha);
                    ps.setLong(2, id);
                }, "Error al marcar la notificación como leída");
    }

    // ---- Auxiliares ----

    @FunctionalInterface
    private interface Parametros {
        void poner(PreparedStatement ps) throws SQLException;
    }

    private Optional<Notificacion> buscarUna(String sql, Parametros parametros, String error) {
        List<Notificacion> lista = buscarVarias(sql, parametros, error);
        return lista.isEmpty() ? Optional.empty() : Optional.of(lista.get(0));
    }

    private List<Notificacion> buscarVarias(String sql, Parametros parametros, String error) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            parametros.poner(ps);
            List<Notificacion> lista = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(leer(rs));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw new ErrorPersistencia(error, e);
        }
    }

    private boolean actualizar(String sql, Parametros parametros, String error) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            parametros.poner(ps);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new ErrorPersistencia(error, e);
        }
    }

    /** SQLState 23xxx: violación de una restricción de integridad (aquí, el UNIQUE de tipo y origen). */
    private static boolean esViolacionDeIntegridad(SQLException e) {
        String estado = e.getSQLState();
        return estado != null && estado.startsWith("23");
    }

    private static Notificacion leer(ResultSet rs) throws SQLException {
        return new Notificacion(
                rs.getLong("id"),
                rs.getString("dni_paciente"),
                TipoNotificacion.valueOf(rs.getString("tipo")),
                rs.getLong("id_origen"),
                rs.getString("asunto"),
                rs.getString("mensaje"),
                EstadoNotificacion.valueOf(rs.getString("estado")),
                rs.getInt("intentos"),
                rs.getObject("fecha_creacion", LocalDateTime.class),
                rs.getObject("fecha_envio", LocalDateTime.class),
                rs.getObject("fecha_lectura", LocalDateTime.class));
    }
}

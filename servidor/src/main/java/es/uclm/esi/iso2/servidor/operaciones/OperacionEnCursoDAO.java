package es.uclm.esi.iso2.servidor.operaciones;

import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOperaciones;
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
import java.util.Map;
import java.util.Optional;

/**
 * Acceso JDBC a la tabla {@code operacion_en_curso} (DEC-110). Cada operación abre y cierra su
 * propia conexión. Los datos se guardan en una sola columna con el mismo formato y escape que el
 * protocolo ({@code n;campo;valor…}), de modo que se pueden añadir datos sin cambiar la tabla (DEC-112).
 */
public class OperacionEnCursoDAO implements IOperacionEnCursoDAO {

    private static final String COLUMNAS = "id, id_usuario, tipo, datos, estado, resultado, creada, actualizada, caduca";

    private final FabricaConexiones conexiones;

    public OperacionEnCursoDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    @Override
    public OperacionEnCurso insertar(OperacionEnCurso o) {
        String sql = "INSERT INTO operacion_en_curso (id_usuario, tipo, datos, estado, resultado, creada, "
                + "actualizada, caduca) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, o.idUsuario());
            ps.setString(2, o.tipo().name());
            ps.setString(3, serializar(o.datos()));
            ps.setString(4, o.estado().name());
            ps.setString(5, o.resultado());
            ps.setObject(6, o.creada());
            ps.setObject(7, o.actualizada());
            ps.setObject(8, o.caduca());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return o.conId(claves.getLong(1));
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al guardar la operación en curso", e);
        }
    }

    @Override
    public Optional<OperacionEnCurso> buscarPorId(long id) {
        List<OperacionEnCurso> lista = buscar("SELECT " + COLUMNAS + " FROM operacion_en_curso WHERE id = ?",
                ps -> ps.setLong(1, id), "Error al buscar la operación en curso");
        return lista.isEmpty() ? Optional.empty() : Optional.of(lista.get(0));
    }

    @Override
    public List<OperacionEnCurso> listarEnCurso(String idUsuario, TipoOperacion tipo, LocalDateTime ahora) {
        String sql = "SELECT " + COLUMNAS + " FROM operacion_en_curso WHERE id_usuario = ? AND estado = 'EN_CURSO' "
                + "AND caduca > ?" + (tipo == null ? "" : " AND tipo = ?") + " ORDER BY actualizada DESC, id DESC";
        return buscar(sql, ps -> {
            ps.setString(1, idUsuario);
            ps.setObject(2, ahora);
            if (tipo != null) {
                ps.setString(3, tipo.name());
            }
        }, "Error al listar las operaciones en curso");
    }

    @Override
    public boolean actualizar(OperacionEnCurso o) {
        String sql = "UPDATE operacion_en_curso SET datos = ?, estado = ?, resultado = ?, actualizada = ?, "
                + "caduca = ? WHERE id = ? AND estado = 'EN_CURSO'";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, serializar(o.datos()));
            ps.setString(2, o.estado().name());
            ps.setString(3, o.resultado());
            ps.setObject(4, o.actualizada());
            ps.setObject(5, o.caduca());
            ps.setLong(6, o.id());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al actualizar la operación en curso", e);
        }
    }

    // ---- Auxiliares ----

    @FunctionalInterface
    private interface Parametros {
        void poner(PreparedStatement ps) throws SQLException;
    }

    private List<OperacionEnCurso> buscar(String sql, Parametros parametros, String error) {
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            parametros.poner(ps);
            List<OperacionEnCurso> lista = new ArrayList<>();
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

    static String serializar(Map<String, String> datos) {
        return Protocolo.componer(ProtocoloOperaciones.camposDatos(datos));
    }

    static Map<String, String> deserializar(String texto) {
        return ProtocoloOperaciones.datosDesdeCampos(Protocolo.descomponer(texto), 0);
    }

    private static OperacionEnCurso leer(ResultSet rs) throws SQLException {
        return new OperacionEnCurso(
                rs.getLong("id"),
                rs.getString("id_usuario"),
                TipoOperacion.valueOf(rs.getString("tipo")),
                deserializar(rs.getString("datos")),
                EstadoOperacion.valueOf(rs.getString("estado")),
                rs.getString("resultado"),
                rs.getObject("creada", LocalDateTime.class),
                rs.getObject("actualizada", LocalDateTime.class),
                rs.getObject("caduca", LocalDateTime.class));
    }
}

package es.uclm.esi.iso2.servidor.informes;

import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acceso JDBC a las tablas {@code informe} e {@code imagen} (DEC-072). Cada operación abre y cierra
 * su propia conexión. Editar y finalizar son actualizaciones condicionadas al estado
 * {@code BORRADOR}: si no cambian ninguna fila, el informe ya no era editable.
 */
public class InformeDAO {

    private static final String COLUMNAS_INFORME = "id, id_prueba, dni_paciente, id_medico, hallazgos, "
            + "conclusion, estado, fecha_creacion, fecha_finalizacion";
    private static final String COLUMNAS_IMAGEN = "id, id_prueba, nombre_fichero, formato, tamano, fecha_alta";

    private final FabricaConexiones conexiones;

    public InformeDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    // ---- Informes ----

    /**
     * Guarda un informe {@code BORRADOR}.
     *
     * @throws InformeException con {@code INFORME_YA_EXISTE} y el id del existente si la prueba ya
     *                          tiene informe (restricción UNIQUE, RN-03)
     */
    public Informe insertar(long idPrueba, String dni, String idMedico, String hallazgos, String conclusion,
            LocalDateTime fechaCreacion) {
        String sql = "INSERT INTO informe (id_prueba, dni_paciente, id_medico, hallazgos, conclusion, estado, "
                + "fecha_creacion) VALUES (?, ?, ?, ?, ?, 'BORRADOR', ?)";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, idPrueba);
            ps.setString(2, dni);
            ps.setString(3, idMedico);
            ps.setString(4, hallazgos);
            ps.setString(5, conclusion);
            ps.setObject(6, fechaCreacion);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return new Informe(claves.getLong(1), idPrueba, dni, idMedico, hallazgos, conclusion,
                        EstadoInforme.BORRADOR, fechaCreacion, null);
            }
        } catch (SQLException e) {
            // Un error de integridad es un duplicado solo si de verdad hay ya un informe de esa prueba
            // (así no depende del texto del mensaje de cada base de datos).
            if (esViolacionDeIntegridad(e)) {
                Optional<Informe> existente = buscarPorPrueba(idPrueba);
                if (existente.isPresent()) {
                    throw new InformeException(CodigoError.INFORME_YA_EXISTE, String.valueOf(existente.get().id()));
                }
            }
            throw new ErrorPersistencia("Error al guardar el informe", e);
        }
    }

    public Optional<Informe> buscarPorId(long id) {
        return buscarUno("id", id);
    }

    public Optional<Informe> buscarPorPrueba(long idPrueba) {
        return buscarUno("id_prueba", idPrueba);
    }

    /** Cambia los textos solo si el informe sigue en {@code BORRADOR}; devuelve si cambió alguna fila. */
    public boolean actualizarTextosSiBorrador(long id, String hallazgos, String conclusion) {
        String sql = "UPDATE informe SET hallazgos = ?, conclusion = ? WHERE id = ? AND estado = 'BORRADOR'";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, hallazgos);
            ps.setString(2, conclusion);
            ps.setLong(3, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al editar el informe", e);
        }
    }

    /** Pasa el informe a {@code FINALIZADO} solo si sigue en {@code BORRADOR}; devuelve si cambió alguna fila. */
    public boolean finalizarSiBorrador(long id, LocalDateTime fecha) {
        String sql = "UPDATE informe SET estado = 'FINALIZADO', fecha_finalizacion = ? "
                + "WHERE id = ? AND estado = 'BORRADOR'";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, fecha);
            ps.setLong(2, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al finalizar el informe", e);
        }
    }

    /**
     * Informes del médico que cumplen los filtros, del más reciente al más antiguo. Un filtro
     * {@code null} no se aplica; {@code desde} y {@code hasta} incluyen el día completo.
     */
    public List<Informe> buscar(String idMedico, String dni, Long idPrueba, LocalDate desde, LocalDate hasta,
            EstadoInforme estado) {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNAS_INFORME + " FROM informe WHERE id_medico = ?");
        List<Object> valores = new ArrayList<>();
        valores.add(idMedico);
        if (dni != null) {
            sql.append(" AND dni_paciente = ?");
            valores.add(dni);
        }
        if (idPrueba != null) {
            sql.append(" AND id_prueba = ?");
            valores.add(idPrueba);
        }
        if (desde != null) {
            sql.append(" AND fecha_creacion >= ?");
            valores.add(desde.atStartOfDay());
        }
        if (hasta != null) {
            sql.append(" AND fecha_creacion < ?");
            valores.add(hasta.plusDays(1).atStartOfDay());
        }
        if (estado != null) {
            sql.append(" AND estado = ?");
            valores.add(estado.name());
        }
        sql.append(" ORDER BY fecha_creacion DESC, id DESC");
        List<Informe> informes = new ArrayList<>();
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < valores.size(); i++) {
                ps.setObject(i + 1, valores.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    informes.add(leerInforme(rs));
                }
            }
            return informes;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar informes", e);
        }
    }

    // ---- Imágenes ----

    public ImagenDiagnostica insertarImagen(long idPrueba, String nombre, FormatoImagen formato, int tamano,
            LocalDateTime fechaAlta) {
        String sql = "INSERT INTO imagen (id_prueba, nombre_fichero, formato, tamano, fecha_alta) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, idPrueba);
            ps.setString(2, nombre);
            ps.setString(3, formato.name());
            ps.setInt(4, tamano);
            ps.setObject(5, fechaAlta);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return new ImagenDiagnostica(claves.getLong(1), idPrueba, nombre, formato, tamano, fechaAlta);
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al guardar la imagen", e);
        }
    }

    public void borrarImagen(long id) {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement("DELETE FROM imagen WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al borrar la imagen", e);
        }
    }

    public Optional<ImagenDiagnostica> buscarImagen(long id) {
        String sql = "SELECT " + COLUMNAS_IMAGEN + " FROM imagen WHERE id = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leerImagen(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar la imagen", e);
        }
    }

    /** Imágenes de la prueba, en orden de alta. */
    public List<ImagenDiagnostica> listarImagenes(long idPrueba) {
        String sql = "SELECT " + COLUMNAS_IMAGEN + " FROM imagen WHERE id_prueba = ? ORDER BY id";
        List<ImagenDiagnostica> imagenes = new ArrayList<>();
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idPrueba);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    imagenes.add(leerImagen(rs));
                }
            }
            return imagenes;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al listar las imágenes", e);
        }
    }

    // ---- Auxiliares ----

    private Optional<Informe> buscarUno(String columna, long valor) {
        String sql = "SELECT " + COLUMNAS_INFORME + " FROM informe WHERE " + columna + " = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, valor);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leerInforme(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al buscar el informe", e);
        }
    }

    /** SQLState 23xxx: violación de una restricción de integridad (aquí, el UNIQUE de id_prueba). */
    private static boolean esViolacionDeIntegridad(SQLException e) {
        String estado = e.getSQLState();
        return estado != null && estado.startsWith("23");
    }

    private static Informe leerInforme(ResultSet rs) throws SQLException {
        return new Informe(
                rs.getLong("id"),
                rs.getLong("id_prueba"),
                rs.getString("dni_paciente"),
                rs.getString("id_medico"),
                rs.getString("hallazgos"),
                rs.getString("conclusion"),
                EstadoInforme.valueOf(rs.getString("estado")),
                rs.getObject("fecha_creacion", LocalDateTime.class),
                rs.getObject("fecha_finalizacion", LocalDateTime.class));
    }

    private static ImagenDiagnostica leerImagen(ResultSet rs) throws SQLException {
        return new ImagenDiagnostica(
                rs.getLong("id"),
                rs.getLong("id_prueba"),
                rs.getString("nombre_fichero"),
                FormatoImagen.valueOf(rs.getString("formato")),
                rs.getInt("tamano"),
                rs.getObject("fecha_alta", LocalDateTime.class));
    }
}

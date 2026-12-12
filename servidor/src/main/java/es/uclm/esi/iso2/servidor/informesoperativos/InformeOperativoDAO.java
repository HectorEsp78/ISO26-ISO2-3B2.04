package es.uclm.esi.iso2.servidor.informesoperativos;

import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Lectura de los datos de los informes operativos (DEC-126).
 *
 * <p>Lee las tablas de CU14 ({@code agenda} y {@code franja_agenda}), CU13 ({@code cita}), CU15
 * ({@code lista_espera}) y CU06 ({@code solicitud}) solo con {@code SELECT} (RN-02). Nunca pide el
 * DNI ni el nombre del paciente (RN-11). Las cuentas las hace {@link CalculadoraInformes}.</p>
 */
public class InformeOperativoDAO implements IInformeOperativoDAO {

    private static final String FRANJAS = "SELECT a.id_recurso, a.id, a.fecha, f.inicio, f.fin, f.estado "
            + "FROM agenda a LEFT JOIN franja_agenda f ON f.id_agenda = a.id "
            + "WHERE a.fecha >= ? AND a.fecha < ?";

    private static final String CITAS = "SELECT id_recurso, inicio, fin FROM cita "
            + "WHERE inicio >= ? AND inicio < ? AND estado <> 'CANCELADA'";

    private static final String ESPERAS = "SELECT l.id_tipo_prueba, l.prioridad, l.estado, l.fecha_entrada, "
            + "l.fecha_resolucion FROM lista_espera l JOIN solicitud s ON s.id = l.id_solicitud "
            + "WHERE l.fecha_entrada >= ? AND l.fecha_entrada < ? "
            + "AND ((l.estado = 'ASIGNADA' AND l.fecha_resolucion IS NOT NULL) "
            + "OR (l.estado = 'EN_ESPERA' AND s.estado = 'PENDIENTE_DE_CITAR'))";

    private static final String MOTIVOS = "SELECT id_tipo_prueba, estado, motivo_cancelacion FROM cita "
            + "WHERE inicio >= ? AND inicio < ?";

    private final FabricaConexiones conexiones;

    public InformeOperativoDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    @Override
    public List<DatoFranja> franjas(LocalDate desde, LocalDate hasta, Integer idRecurso) {
        return consultar(FRANJAS, "a.id_recurso", desde, hasta.plusDays(1), idRecurso, InformeOperativoDAO::franja);
    }

    @Override
    public List<DatoCita> citasNoCanceladas(LocalDate desde, LocalDate hasta, Integer idRecurso) {
        return consultar(CITAS, "id_recurso", desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay(), idRecurso,
                rs -> new DatoCita(rs.getInt(1), rs.getObject(2, LocalDateTime.class),
                        rs.getObject(3, LocalDateTime.class)));
    }

    @Override
    public List<DatoEspera> entradasEspera(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return consultar(ESPERAS, "l.id_tipo_prueba", desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay(),
                idTipoPrueba, InformeOperativoDAO::espera);
    }

    @Override
    public List<DatoCancelacion> motivosCitas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return consultar(MOTIVOS, "id_tipo_prueba", desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay(),
                idTipoPrueba,
                rs -> new DatoCancelacion(rs.getInt(1), "CANCELADA".equals(rs.getString(2)), rs.getString(3)));
    }

    /**
     * Ejecuta una consulta cuyos dos primeros parámetros son el periodo, con el final sin incluir.
     *
     * @param columnaFiltro columna a la que se aplica el filtro; es siempre un texto de esta clase
     * @param filtro        valor del filtro, o {@code null} para no restringir
     */
    private <T> List<T> consultar(String consulta, String columnaFiltro, Object inicio, Object fin, Integer filtro,
                                  LectorFila<T> lector) {
        String sql = filtro == null ? consulta : consulta + " AND " + columnaFiltro + " = ?";
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, inicio);
            ps.setObject(2, fin);
            if (filtro != null) {
                ps.setInt(3, filtro);
            }
            List<T> filas = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(lector.leer(rs));
                }
            }
            return filas;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar los datos de los informes operativos", e);
        }
    }

    private static DatoFranja franja(ResultSet rs) throws SQLException {
        int idRecurso = rs.getInt(1);
        long idAgenda = rs.getLong(2);
        LocalDate fecha = rs.getObject(3, LocalDate.class);
        LocalTime inicio = rs.getObject(4, LocalTime.class);
        if (inicio == null) {
            return new DatoFranja(idRecurso, idAgenda, null, null, false);
        }
        return new DatoFranja(idRecurso, idAgenda, fecha.atTime(inicio),
                fecha.atTime(rs.getObject(5, LocalTime.class)), "DISPONIBLE".equals(rs.getString(6)));
    }

    private static DatoEspera espera(ResultSet rs) throws SQLException {
        LocalDate resolucion = "ASIGNADA".equals(rs.getString(3))
                ? rs.getObject(5, LocalDateTime.class).toLocalDate()
                : null;
        return new DatoEspera(rs.getInt(1), Prioridad.valueOf(rs.getString(2)),
                rs.getObject(4, LocalDateTime.class).toLocalDate(), resolucion);
    }

    /** Convierte la fila actual en un objeto. */
    @FunctionalInterface
    private interface LectorFila<T> {
        T leer(ResultSet rs) throws SQLException;
    }
}

package es.uclm.esi.iso2.servidor.estadisticasglobales;

import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Consulta del uso por médico de CU21 (DEC-134). Lee la tabla {@code solicitud} (CU06) solo con
 * {@code SELECT} y cuenta en la base de datos (RN-07). No pide el DNI ni el nombre del paciente.
 */
public class UsoMedicosDAO implements IUsoMedicosDAO {

    /** Una fila por médico y estado, ordenadas por médico. */
    private static final String USO_MEDICOS = "SELECT s.id_medico, s.estado, COUNT(*) "
            + "FROM solicitud s "
            + "WHERE s.fecha_solicitud >= ? AND s.fecha_solicitud < ?";
    private static final String AGRUPAR = " GROUP BY s.id_medico, s.estado ORDER BY s.id_medico";

    private final FabricaConexiones conexiones;

    public UsoMedicosDAO(FabricaConexiones conexiones) {
        this.conexiones = conexiones;
    }

    @Override
    public List<LineaUsoMedico> usoMedicos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        String sql = USO_MEDICOS + (idTipoPrueba == null ? "" : " AND s.id_tipo_prueba = ?") + AGRUPAR;
        try (Connection c = conexiones.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, desde.atStartOfDay());
            ps.setObject(2, hasta.plusDays(1).atStartOfDay());
            if (idTipoPrueba != null) {
                ps.setInt(3, idTipoPrueba);
            }
            // Por médico: pendientes, citadas, realizadas y canceladas, que es el orden de EstadoSolicitud.
            Map<String, int[]> cuentas = new LinkedHashMap<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int[] cuenta = cuentas.computeIfAbsent(rs.getString(1), m -> new int[4]);
                    cuenta[EstadoSolicitud.valueOf(rs.getString(2)).ordinal()] = rs.getInt(3);
                }
            }
            List<LineaUsoMedico> lineas = new ArrayList<>();
            cuentas.forEach((medico, n) -> lineas.add(new LineaUsoMedico(medico, n[0], n[1], n[2], n[3])));
            return lineas;
        } catch (SQLException e) {
            throw new ErrorPersistencia("Error al consultar el uso por médico de las estadísticas globales", e);
        }
    }
}

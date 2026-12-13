package es.uclm.esi.iso2.servidor.estadisticasglobales;

import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;

import java.time.LocalDate;
import java.util.List;

/**
 * Consulta de solo lectura del uso por médico de CU21 (DEC-134).
 */
public interface IUsoMedicosDAO {

    /**
     * Solicitudes hechas en el periodo, contadas por médico y estado y ordenadas por médico (RN-02 y RN-06).
     *
     * @param desde        primer día, completo
     * @param hasta        último día, completo
     * @param idTipoPrueba tipo de prueba, o {@code null} para no restringir
     */
    List<LineaUsoMedico> usoMedicos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);
}

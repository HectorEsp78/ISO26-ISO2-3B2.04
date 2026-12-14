package es.uclm.esi.iso2.servidor.estadisticas;

import java.time.LocalDate;
import java.util.List;

/**
 * Consulta de solo lectura de CU11 (DEC-130).
 */
public interface IEstadisticasDAO {

    /**
     * Solicitudes hechas en el periodo, en cualquier estado (RN-01 y RN-02).
     *
     * @param idMedico     médico solicitante; {@code null} para las de todos los médicos (lo usa CU21)
     * @param desde        primer día, completo
     * @param hasta        último día, completo
     * @param idTipoPrueba tipo de prueba, o {@code null} para no restringir
     */
    List<DatoSolicitudMedico> solicitudes(String idMedico, LocalDate desde, LocalDate hasta, Integer idTipoPrueba);
}

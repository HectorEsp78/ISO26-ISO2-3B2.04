package es.uclm.esi.iso2.servidor.estadisticasglobales;

import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;

import java.time.LocalDate;
import java.util.List;

/**
 * Contrato del servicio de CU21 «Generar estadísticas globales» (DEC-134). Solo lee datos: las cuatro
 * estadísticas son de las solicitudes de todos los médicos del periodo y no llevan datos de pacientes.
 *
 * <p>Todas validan el periodo y el tipo de prueba y lanzan
 * {@link es.uclm.esi.iso2.servidor.estadisticas.EstadisticasException} con {@code CAMPO_OBLIGATORIO} o
 * {@code CAMPO_NO_VALIDO} y el nombre del campo (FA-01 a FA-03). Un periodo sin solicitudes da una lista
 * vacía, no un error (FA-04).</p>
 */
public interface IEstadisticasGlobalesService {

    /** Solicitudes por tipo de prueba y estado, con su adherencia (flujo 6.1). */
    List<LineaSolicitudesMedico> solicitudes(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);

    /** Tiempos de espera por tipo de prueba y prioridad (flujo 6.2). */
    List<LineaEsperasMedico> esperas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);

    /** Citas y tiempo reservado por recurso (flujo 6.3). */
    List<LineaUsoRecurso> recursos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);

    /** Solicitudes por médico y estado, con su adherencia, ordenadas por médico (flujo 6.4). */
    List<LineaUsoMedico> medicos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);
}

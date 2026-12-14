package es.uclm.esi.iso2.servidor.estadisticas;

import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;

import java.time.LocalDate;
import java.util.List;

/**
 * Operaciones de CU11 «Consultar estadísticas» (DEC-130). Son de solo lectura y solo usan las
 * solicitudes del médico que las pide (RN-01).
 *
 * <p>En las tres, {@code desde} y {@code hasta} son obligatorias e incluyen el día completo, y el
 * tipo de prueba {@code null} no restringe. Los errores se lanzan como {@link EstadisticasException}:
 * {@code CAMPO_OBLIGATORIO} si falta el médico o una fecha (FA-01) y {@code CAMPO_NO_VALIDO} si el
 * médico no es válido, el periodo está invertido (FA-02) o el tipo de prueba no existe (FA-03).</p>
 */
public interface IEstadisticasService {

    /** Flujo 6.1: solicitudes por tipo de prueba y estado, con su adherencia. */
    List<LineaSolicitudesMedico> solicitudes(String idMedico, LocalDate desde, LocalDate hasta,
                                             Integer idTipoPrueba);

    /** Flujo 6.2: tiempos de espera por tipo de prueba y prioridad. */
    List<LineaEsperasMedico> esperas(String idMedico, LocalDate desde, LocalDate hasta, Integer idTipoPrueba);

    /** Flujo 6.3: uso de los recursos por las citas de sus solicitudes. */
    List<LineaUsoRecurso> recursos(String idMedico, LocalDate desde, LocalDate hasta, Integer idTipoPrueba);
}

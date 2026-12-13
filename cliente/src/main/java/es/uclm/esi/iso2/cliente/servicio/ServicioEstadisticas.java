package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.time.LocalDate;
import java.util.List;

/**
 * Operaciones de CU11 que el cliente pide al servidor (DEC-131). Lanzan
 * {@link ExcepcionServicioEstadisticas} si el servidor las rechaza o no se puede contactar con él.
 * En las tres, {@code idTipoPrueba} es opcional ({@code null} = todos).
 */
public interface ServicioEstadisticas {

    /** Tipos de prueba para el filtro, también los inactivos. */
    List<TipoPrueba> listarTiposPrueba();

    /** Flujo 6.1: solicitudes por tipo de prueba y estado, sin la línea del total. */
    List<LineaSolicitudesMedico> solicitudes(String idMedico, LocalDate desde, LocalDate hasta, Integer idTipoPrueba);

    /** Flujo 6.2: tiempos de espera por tipo de prueba y prioridad. */
    List<LineaEsperasMedico> esperas(String idMedico, LocalDate desde, LocalDate hasta, Integer idTipoPrueba);

    /** Flujo 6.3: uso de los recursos por las citas de sus solicitudes. */
    List<LineaUsoRecurso> recursos(String idMedico, LocalDate desde, LocalDate hasta, Integer idTipoPrueba);
}

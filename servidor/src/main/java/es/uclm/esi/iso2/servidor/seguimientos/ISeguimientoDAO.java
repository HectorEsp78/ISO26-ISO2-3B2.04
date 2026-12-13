package es.uclm.esi.iso2.servidor.seguimientos;

import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Persistencia de prescripciones de seguimiento y ciclos generados (CU07).
 */
public interface ISeguimientoDAO {

    PrescripcionSeguimiento crear(PrescripcionSeguimiento seguimiento);

    List<PrescripcionSeguimiento> buscarPorMedico(String idMedico, FiltroSeguimientosDTO filtro);

    List<PrescripcionSeguimiento> buscarPorPaciente(String dniPaciente);

    Optional<PrescripcionSeguimiento> buscarPorId(long id);

    List<PrescripcionSeguimiento> buscarActivosHasta(LocalDate fechaLimite);

    boolean existeCiclo(long idSeguimiento, int numeroCiclo);

    void registrarCiclo(CicloSeguimiento ciclo);

    List<CicloSeguimiento> listarCiclos(long idSeguimiento);

    boolean actualizarAvance(long id, int revisionesGeneradas, LocalDate fechaProximaRevision,
            EstadoSeguimiento estado, String motivoFinalizacion, LocalDateTime fechaFinalizacion);

    boolean marcarFinalizado(long id, String motivoFinalizacion, LocalDateTime fechaFinalizacion);

    /** Elimina un seguimiento y sus ciclos; se usa para deshacer una prescripción que no ha podido completarse. */
    boolean eliminar(long id);
}

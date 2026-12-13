package es.uclm.esi.iso2.servidor.seguimientos;

import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.SeguimientoPaciente;

import java.util.List;

/**
 * Consulta de seguimientos del paciente (CU05, DEC-143 a DEC-146).
 */
public interface IConsultaSeguimientosService {

    /** Listado de seguimientos del paciente, ordenado según DEC-145. */
    List<SeguimientoPaciente> listar(String dniPaciente);

    /** Detalle de un seguimiento que pertenece al paciente. */
    DetalleSeguimientoPaciente obtener(String dniPaciente, long idSeguimiento);
}

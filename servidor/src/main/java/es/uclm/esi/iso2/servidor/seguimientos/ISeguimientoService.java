package es.uclm.esi.iso2.servidor.seguimientos;

import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;

import java.util.List;

/**
 * Contrato de servicio en el servidor para CU07 «Prescribir prueba de seguimiento».
 * Expone además {@link #listarSeguimientosPaciente(String)} para facilitar la integración con CU05.
 */
public interface ISeguimientoService {

    PrescripcionSeguimiento prescribirSeguimiento(PrescribirSeguimientoRequestDTO req);

    List<PrescripcionSeguimiento> buscarSeguimientos(String idMedico, FiltroSeguimientosDTO filtro);

    DetalleSeguimientoDTO obtenerDetalle(String idMedico, long idSeguimiento);

    PrescripcionSeguimiento finalizarSeguimiento(FinalizarSeguimientoRequestDTO req);

    /** Revisión periódica (temporizador): genera solicitudes PENDIENTE_DE_CITAR para seguimientos elegibles. */
    int revisarSeguimientos();

    /** Consulta de seguimientos de un paciente (reutilizable por CU05). */
    List<PrescripcionSeguimiento> listarSeguimientosPaciente(String dniPaciente);
}

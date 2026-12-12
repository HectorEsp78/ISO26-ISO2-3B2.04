package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.util.List;

/**
 * Contrato de servicio del cliente para CU07 «Prescribir prueba de seguimiento».
 */
public interface IServicioSeguimientos {

    List<TipoPrueba> listarTiposPruebaActivos();

    PrescripcionSeguimiento prescribirSeguimiento(PrescribirSeguimientoRequestDTO req);

    List<PrescripcionSeguimiento> buscarSeguimientos(String idMedico, FiltroSeguimientosDTO filtro);

    DetalleSeguimientoDTO obtenerDetalle(String idMedico, long idSeguimiento);

    PrescripcionSeguimiento finalizarSeguimiento(FinalizarSeguimientoRequestDTO req);
}

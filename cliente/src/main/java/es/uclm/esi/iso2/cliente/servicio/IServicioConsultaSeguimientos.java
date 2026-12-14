package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.SeguimientoPaciente;

import java.util.List;

/**
 * Operaciones de CU05 que el cliente pide al servidor (DEC-144). Llevan el DNI/NIE del paciente
 * (identificación provisional hasta CU23, DEC-099) y lanzan
 * {@link ExcepcionServicioConsultaSeguimientos} si el servidor las rechaza o no se puede contactar
 * con él.
 */
public interface IServicioConsultaSeguimientos {

    /** Flujo 6.1: seguimientos del paciente. */
    List<SeguimientoPaciente> listar(String dni);

    /** Flujo 6.2: detalle de un seguimiento del paciente. */
    DetalleSeguimientoPaciente obtener(String dni, long idSeguimiento);
}

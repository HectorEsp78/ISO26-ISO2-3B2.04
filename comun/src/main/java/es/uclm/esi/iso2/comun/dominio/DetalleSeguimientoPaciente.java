package es.uclm.esi.iso2.comun.dominio;

import java.util.List;

/**
 * Detalle de un seguimiento del paciente: la información del seguimiento y sus revisiones
 * generadas (CU05, DEC-143 a DEC-146).
 */
public record DetalleSeguimientoPaciente(SeguimientoPaciente seguimiento, List<RevisionSeguimiento> revisiones) {

    public DetalleSeguimientoPaciente {
        revisiones = revisiones == null ? List.of() : List.copyOf(revisiones);
    }
}

package es.uclm.esi.iso2.servidor.seguimientos;

import es.uclm.esi.iso2.comun.dominio.RevisionSeguimiento;

import java.time.LocalDate;
import java.util.List;

/**
 * Datos de un seguimiento que necesita el servicio de CU05: nombre del tipo de prueba,
 * última realización y revisiones generadas (DEC-143 a DEC-146).
 */
public record DatosConsultaSeguimiento(String tipoPrueba, LocalDate ultimaRealizacion,
        List<RevisionSeguimiento> revisiones) {

    public DatosConsultaSeguimiento {
        tipoPrueba = tipoPrueba == null ? "" : tipoPrueba;
        revisiones = revisiones == null ? List.of() : List.copyOf(revisiones);
    }
}

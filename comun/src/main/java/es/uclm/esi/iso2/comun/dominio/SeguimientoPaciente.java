package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDate;

/**
 * Seguimiento de una prueba tal como se muestra al paciente (CU05, DEC-143 a DEC-146).
 *
 * <p>Agrupa la prescripción de CU07 con los datos derivados que calcula el servidor: el nombre
 * del tipo de prueba, la fecha de próxima revisión que se muestra, la última realización, el
 * estado de la revisión vigente y, si la hay, la cita de esa revisión.</p>
 */
public record SeguimientoPaciente(
        PrescripcionSeguimiento prescripcion,
        String tipoPrueba,
        LocalDate fechaProximaRevisionMostrada,
        LocalDate fechaUltimaRealizacion,
        EstadoRevisionSeguimiento estadoRevision,
        CitaProximaRevision citaProximaRevision) {

    public SeguimientoPaciente {
        tipoPrueba = tipoPrueba == null ? "" : tipoPrueba;
        estadoRevision = estadoRevision == null ? EstadoRevisionSeguimiento.NO_GENERADA : estadoRevision;
    }

    /** Identificador del seguimiento (el de la prescripción de CU07). */
    public long id() {
        return prescripcion.id();
    }

    public String dniPaciente() {
        return prescripcion.dniPaciente();
    }
}

package es.uclm.esi.iso2.servidor.seguimientos;

import es.uclm.esi.iso2.comun.dominio.RevisionSeguimiento;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Acceso a datos de CU05. Solo ejecuta {@code SELECT} sobre las tablas de seguimiento,
 * solicitud, cita, prueba y tipo de prueba (RN-03, DEC-143).
 */
public interface IConsultaSeguimientosDAO {

    /** Tipo de prueba, última realización y revisiones de un seguimiento. */
    DatosConsultaSeguimiento datosSeguimiento(long idSeguimiento);

    /** Revisiones (ciclos con solicitud y cita) de un seguimiento, ordenadas por número de ciclo. */
    List<RevisionSeguimiento> listarRevisiones(long idSeguimiento);

    /** Fecha de la última prueba {@code REALIZADA} del seguimiento, si hay alguna. */
    Optional<LocalDate> ultimaRealizacion(long idSeguimiento);

    /** Nombre del tipo de prueba, o cadena vacía si no existe. */
    String nombreTipoPrueba(int idTipoPrueba);
}

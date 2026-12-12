package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.time.LocalDate;
import java.util.List;

/**
 * Operaciones de CU16 que el cliente pide al servidor (DEC-127). Lanzan
 * {@link ExcepcionServicioInformesOperativos} si el servidor las rechaza o no se puede contactar
 * con él.
 */
public interface ServicioInformesOperativos {

    /** Recursos para el filtro del informe de ocupación. */
    List<Recurso> listarRecursos();

    /** Tipos de prueba para el filtro de los otros dos informes, también los inactivos. */
    List<TipoPrueba> listarTiposPrueba();

    /** Flujo 6.1: una línea por recurso; {@code idRecurso} es opcional ({@code null} = todos). */
    List<LineaOcupacion> ocupacion(LocalDate desde, LocalDate hasta, Integer idRecurso);

    /** Flujo 6.2: una línea por tipo de prueba y prioridad; {@code idTipoPrueba} es opcional. */
    List<LineaEsperas> esperas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);

    /** Flujo 6.3: una línea por tipo de prueba, sin el total; {@code idTipoPrueba} es opcional. */
    List<LineaCancelaciones> cancelaciones(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);
}

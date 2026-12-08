package es.uclm.esi.iso2.servidor.historial;

import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;

import java.time.LocalDate;
import java.util.List;

/**
 * Operaciones de CU03 «Consultar historial de pruebas» (DEC-100). Son de solo lectura y reciben
 * el DNI/NIE del paciente que consulta, que lo identifica hasta que exista CU23 (DEC-099). Los
 * errores se lanzan como {@link HistorialException}.
 */
public interface IHistorialService {

    /**
     * Flujo 6.1: pruebas realizadas del paciente, de la más reciente a la más antigua.
     *
     * @param desde primer día que se incluye, o {@code null} para no limitar
     * @param hasta último día que se incluye, o {@code null} para no limitar
     */
    List<PruebaHistorial> consultarHistorial(String dni, LocalDate desde, LocalDate hasta);

    /**
     * Flujo 6.2: detalle de una prueba del historial, con el informe si está finalizado.
     *
     * @throws HistorialException con {@code PRUEBA_NO_ENCONTRADA} si no existe, no está realizada o
     *                            es de otro paciente (no se dice cuál de las tres, DEC-102)
     */
    DetallePruebaHistorial consultarPrueba(String dni, long idPrueba);
}

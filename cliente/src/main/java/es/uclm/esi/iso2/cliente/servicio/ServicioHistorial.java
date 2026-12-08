package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;

import java.time.LocalDate;
import java.util.List;

/**
 * Operaciones de CU03 que el cliente pide al servidor (DEC-101). Llevan el DNI/NIE del paciente
 * (identificación provisional hasta CU23, DEC-099) y lanzan {@link ExcepcionServicioHistorial} si
 * el servidor las rechaza o no se puede contactar con él.
 */
public interface ServicioHistorial {

    /** Flujo 6.1: pruebas realizadas del paciente; las fechas son opcionales ({@code null}). */
    List<PruebaHistorial> consultar(String dni, LocalDate desde, LocalDate hasta);

    /** Flujo 6.2: detalle de una prueba del historial. */
    DetallePruebaHistorial obtener(String dni, long idPrueba);
}

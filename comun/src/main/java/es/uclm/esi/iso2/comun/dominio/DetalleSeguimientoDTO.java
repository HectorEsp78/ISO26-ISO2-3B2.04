package es.uclm.esi.iso2.comun.dominio;

import java.util.List;

/**
 * Detalle completo de un seguimiento junto con los ciclos y solicitudes generadas (CU07, flujo 6.2).
 */
public record DetalleSeguimientoDTO(
        PrescripcionSeguimiento prescripcion,
        List<CicloSeguimiento> ciclos) {

    public DetalleSeguimientoDTO {
        ciclos = ciclos == null ? List.of() : List.copyOf(ciclos);
    }
}

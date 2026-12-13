package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ServicioInformesOperativosEnMemoriaPruebasCU16Test {

    private static final LocalDate DESDE = LocalDate.of(2027, 1, 1);
    private static final LocalDate HASTA = LocalDate.of(2027, 1, 31);

    private final ServicioInformesOperativosEnMemoria servicio =
            ServicioInformesOperativosEnMemoria.conDatosDeEjemplo();

    @Test
    @DisplayName("CP-CU16-130: periodo sin muestras -> ocupación con líneas a cero (DEC-127); esperas y cancelaciones vacías")
    void periodoSinMuestras() {
        List<LineaOcupacion> ocupacion = servicio.ocupacion(DESDE, HASTA, null);
        assertEquals(servicio.listarRecursos().size(), ocupacion.size());
        assertTrue(ocupacion.stream().allMatch(l -> l.minutosDisponibles() == 0 && l.minutosOcupados() == 0
                && l.citasFueraDeAgenda() == 0));
        assertTrue(servicio.esperas(DESDE, HASTA, null).isEmpty());
        assertTrue(servicio.cancelaciones(DESDE, HASTA, null).isEmpty());
    }

    @Test
    @DisplayName("CP-CU16-130: filtro inexistente -> CAMPO_NO_VALIDO")
    void filtroInexistente() {
        ExcepcionServicioInformesOperativos ocupacion = assertThrows(ExcepcionServicioInformesOperativos.class,
                () -> servicio.ocupacion(DESDE, HASTA, 999));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, ocupacion.codigo());

        ExcepcionServicioInformesOperativos esperas = assertThrows(ExcepcionServicioInformesOperativos.class,
                () -> servicio.esperas(DESDE, HASTA, 999));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, esperas.codigo());

        ExcepcionServicioInformesOperativos cancelaciones = assertThrows(ExcepcionServicioInformesOperativos.class,
                () -> servicio.cancelaciones(DESDE, HASTA, 999));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, cancelaciones.codigo());
    }
}

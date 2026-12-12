package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas del servicio de CU11 en memoria (modo sin servidor, DEC-059). */
class ServicioEstadisticasEnMemoriaTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    private final ServicioEstadisticasEnMemoria servicio = ServicioEstadisticasEnMemoria.conDatosDeEjemplo("medico1");

    @Test
    @DisplayName("CP-CU11-59: todo diciembre → suma los días de cada tipo de prueba")
    void sumaDelPeriodo() {
        List<LineaSolicitudesMedico> lineas = servicio.solicitudes("medico1", DESDE, HASTA, null);

        assertEquals(2, lineas.size());
        assertEquals(new LineaSolicitudesMedico(1, "Radiografía de tórax", 3, 3, 5, 1), lineas.get(0));
    }

    @Test
    @DisplayName("CP-CU11-60: solo el 9/12 y filtro por tipo → solo esa muestra")
    void periodoYFiltro() {
        LocalDate dia = LocalDate.of(2026, 12, 9);

        List<LineaEsperasMedico> esperas = servicio.esperas("medico1", dia, dia, 1);
        List<LineaUsoRecurso> recursos = servicio.recursos("medico1", dia, dia, 4);

        assertEquals(1, esperas.size());
        assertEquals(new DatosEspera(2, 10, 5), esperas.get(0).sinCitar());
        assertTrue(recursos.isEmpty());
    }

    @Test
    @DisplayName("CP-CU11-61: las esperas suman número y días y se quedan con la máxima")
    void sumaDeEsperas() {
        LineaEsperasMedico rx = servicio.esperas("medico1", DESDE, HASTA, 1).get(0);

        assertEquals(new DatosEspera(8, 23, 6), rx.hastaCita());
        assertEquals(new DatosEspera(3, 22, 12), rx.sinCitar());
    }

    @Test
    @DisplayName("CP-CU11-62: otro médico → sin datos; tipo inexistente o periodo invertido → error de campo")
    void validaciones() {
        assertTrue(servicio.recursos("medico2", DESDE, HASTA, null).isEmpty());

        ExcepcionServicioEstadisticas tipo = assertThrows(ExcepcionServicioEstadisticas.class,
                () -> servicio.recursos("medico1", DESDE, HASTA, 99));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, tipo.codigo());
        assertEquals("idTipoPrueba", tipo.detalle());

        ExcepcionServicioEstadisticas periodo = assertThrows(ExcepcionServicioEstadisticas.class,
                () -> servicio.solicitudes("medico1", HASTA, DESDE, null));
        assertEquals("hasta", periodo.detalle());
        assertEquals(3, servicio.listarTiposPrueba().size());
    }
}

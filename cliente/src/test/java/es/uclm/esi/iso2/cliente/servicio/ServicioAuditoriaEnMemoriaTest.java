package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ServicioAuditoriaEnMemoriaTest {

    private final ServicioAuditoriaEnMemoria servicio = ServicioAuditoriaEnMemoria.conDatosDeEjemplo();

    private static FiltroAuditoria filtro(LocalDate desde, LocalDate hasta, String usuario, String operacion,
            String modulo, String paciente, ResultadoEvento resultado, TipoAuditoria tipo) {
        return new FiltroAuditoria(desde, hasta, usuario, operacion, modulo, paciente, resultado, tipo);
    }

    @Test
    @DisplayName("CP-CU19-49: los datos de ejemplo permiten consultar y obtener")
    void consultarYObtener() {
        PaginaEventos pagina = servicio.consultar(filtro(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                "", "", "", "", null, TipoAuditoria.ACTIVIDADES), 1, 50);

        assertEquals(4, pagina.total());
        assertEquals(List.of(4L, 3L, 2L, 1L), pagina.eventos().stream().map(EventoAuditoria::id).toList());
        assertEquals("CONSULTAR_HISTORIAL", servicio.obtener(2).operacion());
        assertEquals(ResultadoEvento.FALLO, servicio.obtener(3).resultado());
    }

    @Test
    @DisplayName("CP-CU19-50: los filtros y la paginación se aplican sobre los datos de ejemplo")
    void filtrosYPaginacion() {
        assertEquals(2, servicio.consultar(filtro(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 15),
                "", "", "", "", null, TipoAuditoria.ACTIVIDADES), 1, 50).total());
        assertEquals(2, servicio.consultar(filtro(null, null, "admin1", "", "", "", null,
                TipoAuditoria.ACTIVIDADES), 1, 50).total());
        assertEquals(1, servicio.consultar(filtro(null, null, "", "ASIGNAR_CITA", "", "", null,
                TipoAuditoria.ACTIVIDADES), 1, 50).total());
        assertEquals(1, servicio.consultar(filtro(null, null, "", "", "CU19", "", null,
                TipoAuditoria.ACTIVIDADES), 1, 50).total());
        assertEquals(3, servicio.consultar(filtro(null, null, "", "", "", "12345678Z", null,
                TipoAuditoria.ACTIVIDADES), 1, 50).total());
        assertEquals(1, servicio.consultar(filtro(null, null, "", "", "", "", ResultadoEvento.DENEGADO,
                TipoAuditoria.ACTIVIDADES), 1, 50).total());
        assertEquals(2, servicio.consultar(filtro(null, null, "", "", "", "", null,
                TipoAuditoria.ACCESOS_CLINICOS), 1, 50).total());

        PaginaEventos primera = servicio.consultar(filtro(null, null, "", "", "", "", null,
                TipoAuditoria.ACTIVIDADES), 1, 2);
        PaginaEventos segunda = servicio.consultar(filtro(null, null, "", "", "", "", null,
                TipoAuditoria.ACTIVIDADES), 2, 2);
        PaginaEventos tercera = servicio.consultar(filtro(null, null, "", "", "", "", null,
                TipoAuditoria.ACTIVIDADES), 3, 2);

        assertEquals(4, primera.total());
        assertEquals(2, primera.totalPaginas());
        assertEquals(List.of(4L, 3L), primera.eventos().stream().map(EventoAuditoria::id).toList());
        assertEquals(List.of(2L, 1L), segunda.eventos().stream().map(EventoAuditoria::id).toList());
        assertEquals(List.of(), tercera.eventos());
        assertEquals(4, tercera.total());
    }

    @Test
    @DisplayName("La página y el tamaño no válidos y el evento inexistente producen errores del protocolo")
    void errores() {
        assertEquals(CodigoError.CAMPO_NO_VALIDO, assertThrows(ExcepcionServicioAuditoria.class,
                () -> servicio.consultar(null, 0, 50)).codigo());
        assertEquals(CodigoError.CAMPO_NO_VALIDO, assertThrows(ExcepcionServicioAuditoria.class,
                () -> servicio.consultar(null, 1, 0)).codigo());
        assertEquals(CodigoError.EVENTO_NO_ENCONTRADO, assertThrows(ExcepcionServicioAuditoria.class,
                () -> servicio.obtener(99)).codigo());
    }
}

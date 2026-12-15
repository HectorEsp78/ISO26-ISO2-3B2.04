package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas cruzadas de CU19 (DEC-052 y DEC-096): el modo memoria filtra y pagina como el servidor. */
class ServicioAuditoriaEnMemoriaPruebasCU19Test {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 10);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 12);

    private List<EventoAuditoria> eventos;

    @BeforeEach
    void preparar() {
        eventos = new ArrayList<>();
    }

    private void anadir(long id, LocalDateTime fecha) {
        eventos.add(new EventoAuditoria(id, fecha, "medico1", Rol.MEDICO, "CREAR_SOLICITUD", "", "CU06",
                "SOLICITUD", "1", "12345678Z", ResultadoEvento.EXITO, "", "", true));
    }

    private PaginaEventos consultar(int pagina) {
        FiltroAuditoria filtro =
                new FiltroAuditoria(DESDE, HASTA, "", "", "", "", null, TipoAuditoria.ACTIVIDADES);
        return new ServicioAuditoriaEnMemoria(eventos).consultar(filtro, pagina, 50);
    }

    @Test
    @DisplayName("CP-CU19-115: el primer y el último día entran en el periodo, del más reciente al más antiguo")
    void limitesDelPeriodo() {
        // Preparar
        anadir(1, DESDE.atStartOfDay());
        anadir(2, HASTA.atTime(23, 59, 59));
        // Ejecutar
        PaginaEventos pagina = consultar(1);
        // Comprobar
        assertEquals(List.of(2L, 1L), pagina.eventos().stream().map(EventoAuditoria::id).toList());
    }

    @Test
    @DisplayName("CP-CU19-116: con 51 eventos, la segunda página tiene uno y el total es 51")
    void segundaPagina() {
        // Preparar
        for (int i = 1; i <= 51; i++) {
            anadir(i, DESDE.atTime(8, 0).plusMinutes(i));
        }
        // Ejecutar
        PaginaEventos pagina = consultar(2);
        // Comprobar
        assertEquals(1, pagina.eventos().size());
        assertEquals(1, pagina.eventos().get(0).id());
        assertEquals(51, pagina.total());
    }
}

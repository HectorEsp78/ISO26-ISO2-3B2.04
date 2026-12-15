package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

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

import org.junit.jupiter.api.Test;

class ProtocoloAuditoriaTest {

    private static final EventoAuditoria EVENTO = new EventoAuditoria(7,
            LocalDateTime.of(2026, 12, 15, 10, 30, 5), "admin1", Rol.ADMINISTRADOR,
            "CONSULTAR_HISTORIAL", "Consultar historial", "CU03", "PACIENTE", "12345678Z",
            "12345678Z", ResultadoEvento.EXITO, "", "", true);

    @Test
    void unEventoViajaConSusCatorceCamposYVuelveIgual() {
        List<String> campos = ProtocoloAuditoria.camposEvento(EVENTO);
        assertEquals(14, campos.size());
        assertEquals(EVENTO, ProtocoloAuditoria.eventoDesdeCampos(campos, 0));
    }

    @Test
    void losCamposOpcionalesNulosViajanVacios() {
        EventoAuditoria vacio = new EventoAuditoria(1, null, null, Rol.DESCONOCIDO, null, null, null,
                null, null, null, ResultadoEvento.FALLO, null, null, false);
        List<String> campos = ProtocoloAuditoria.camposEvento(vacio);
        assertEquals(List.of("1", "", "", "DESCONOCIDO", "", "", "", "", "", "", "FALLO", "", "", "false"),
                campos);
        EventoAuditoria leido = ProtocoloAuditoria.eventoDesdeCampos(campos, 0);
        assertEquals("", leido.idUsuario());
        assertEquals(Rol.DESCONOCIDO, leido.rol());
        assertEquals("", leido.operacion());
        assertEquals(ResultadoEvento.FALLO, leido.resultado());
    }

    @Test
    void unEventoMalFormadoSeRechaza() {
        List<String> campos = new ArrayList<>(ProtocoloAuditoria.camposEvento(EVENTO));
        campos.set(3, "NO_EXISTE");
        assertThrows(IllegalArgumentException.class, () -> ProtocoloAuditoria.eventoDesdeCampos(campos, 0));

        List<String> booleanoMalo = new ArrayList<>(ProtocoloAuditoria.camposEvento(EVENTO));
        booleanoMalo.set(13, "si");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloAuditoria.eventoDesdeCampos(booleanoMalo, 0));

        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloAuditoria.eventoDesdeCampos(ProtocoloAuditoria.camposEvento(EVENTO), 1));
    }

    @Test
    void unaPaginaViajaComoCabeceraYEventos() {
        PaginaEventos pagina = new PaginaEventos(List.of(EVENTO), 21, 2, 10);
        List<String> campos = Protocolo.descomponer(ProtocoloAuditoria.respuestaPagina(pagina));
        assertEquals("OK", campos.get(0));
        assertEquals(pagina, ProtocoloAuditoria.paginaDesdeCampos(campos.subList(1, campos.size())));
    }

    @Test
    void unaPaginaVaciaTambienViaja() {
        PaginaEventos pagina = PaginaEventos.vacia(1, 5);
        List<String> campos = Protocolo.descomponer(ProtocoloAuditoria.respuestaPagina(pagina));
        PaginaEventos leida = ProtocoloAuditoria.paginaDesdeCampos(campos.subList(1, campos.size()));
        assertEquals(0, leida.total());
        assertEquals(List.of(), leida.eventos());
        assertEquals(0, leida.totalPaginas());
    }

    @Test
    void elDetalleDeUnEventoViajaSinCabecera() {
        List<String> campos = Protocolo.descomponer(ProtocoloAuditoria.respuestaEvento(EVENTO));
        assertEquals(15, campos.size());
        assertEquals(EVENTO, ProtocoloAuditoria.eventoDesdeCampos(campos, 1));
    }

    @Test
    void laConsultaActividadesViajaConSusOchoArgumentos() {
        FiltroAuditoria filtro = new FiltroAuditoria(LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31), "admin1", "ALTA_PACIENTE", "", "12345678Z",
                ResultadoEvento.FALLO, TipoAuditoria.ACCESOS_CLINICOS);
        String peticion = ProtocoloAuditoria.peticionConsultarActividades(filtro, 2, 25);
        assertEquals("CONSULTAR_ACTIVIDADES;2026-01-01;2026-12-31;admin1;ALTA_PACIENTE;12345678Z;FALLO;2;25",
                peticion);

        ProtocoloAuditoria.Consulta consulta =
                ProtocoloAuditoria.consultaDesdeArgumentos(Protocolo.descomponer(peticion).subList(1, 9));
        assertEquals(filtro.conTipo(TipoAuditoria.ACTIVIDADES), consulta.filtro());
        assertEquals(2, consulta.pagina());
        assertEquals(25, consulta.tamano());
    }

    @Test
    void laConsultaAccesosClinicosSeConstruyeIgual() {
        FiltroAuditoria filtro = ValidadorFiltros.filtro("CU03");
        String peticion = ProtocoloAuditoria.peticionConsultarAccesosClinicos(filtro, 1, 50);
        assertEquals("CONSULTAR_ACCESOS_CLINICOS;2026-01-01;2026-12-31;;CU03;;;1;50", peticion);
        ProtocoloAuditoria.Consulta consulta =
                ProtocoloAuditoria.consultaDesdeArgumentos(Protocolo.descomponer(peticion).subList(1, 9));
        assertEquals("", consulta.filtro().operacion());
        assertEquals("CU03", consulta.filtro().modulo());
    }

    @Test
    void losCamposOpcionalesDeLaConsultaSeAceptanVacios() {
        ProtocoloAuditoria.Consulta consulta = ProtocoloAuditoria.consultaDesdeArgumentos(
                List.of("2026-01-01", "2026-12-31", "", "", "", "", "1", "10"));
        assertNull(consulta.filtro().resultado());
        assertEquals("", consulta.filtro().operacion());
        assertEquals("", consulta.filtro().modulo());
        assertNull(ProtocoloAuditoria.consultaDesdeArgumentos(
                List.of("", "", "", "", "", "", "1", "10")).filtro().desde());
    }

    @Test
    void losArgumentosDeConsultaNoValidosSeRechazan() {
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloAuditoria.consultaDesdeArgumentos(List.of("2026-01-01")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloAuditoria.consultaDesdeArgumentos(
                        List.of("2026-13-01", "2026-12-31", "", "", "", "", "1", "10")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloAuditoria.consultaDesdeArgumentos(
                        List.of("2026-01-01", "2026-12-31", "", "", "", "OTRO", "1", "10")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloAuditoria.consultaDesdeArgumentos(
                        List.of("2026-01-01", "2026-12-31", "", "", "", "", "x", "10")));
    }

    @Test
    void laPeticionDeDetalleLlevaElIdentificador() {
        assertEquals("OBTENER_EVENTO;7", ProtocoloAuditoria.peticionObtener(7));
    }

    @Test
    void unaPaginaConCabeceraIncoherenteSeRechaza() {
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloAuditoria.paginaDesdeCampos(List.of("1", "1", "10", "7")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloAuditoria.paginaDesdeCampos(List.of("x", "1", "10")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloAuditoria.paginaDesdeCampos(List.of("0", "0", "10")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloAuditoria.paginaDesdeCampos(List.of("1", "1")));
    }

    private static final class ValidadorFiltros {
        private static FiltroAuditoria filtro(String modulo) {
            return new FiltroAuditoria(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                    "", "", modulo, "", null, TipoAuditoria.ACCESOS_CLINICOS);
        }
    }
}

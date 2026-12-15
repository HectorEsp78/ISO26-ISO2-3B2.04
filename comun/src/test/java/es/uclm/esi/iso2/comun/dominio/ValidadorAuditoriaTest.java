package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class ValidadorAuditoriaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 15);

    private static FiltroAuditoria filtro(LocalDate desde, LocalDate hasta, String usuario) {
        return new FiltroAuditoria(desde, hasta, usuario, "", "", "", null, TipoAuditoria.ACTIVIDADES);
    }

    @Test
    void losFiltrosPorDefectoCubrenLosUltimosTreintaDias() {
        FiltroAuditoria filtro = ValidadorAuditoria.porDefecto(HOY);
        assertEquals(HOY.minusDays(30), filtro.desde());
        assertEquals(HOY, filtro.hasta());
        assertEquals(TipoAuditoria.ACTIVIDADES, filtro.tipo());
        assertEquals("", filtro.usuario());
    }

    @Test
    void faltanLasFechasObligatorias() {
        var sinDesde = ValidadorAuditoria.validarFiltros(filtro(null, HOY, ""));
        assertEquals(new ErrorCampo("desde", CodigoError.CAMPO_OBLIGATORIO), sinDesde.orElseThrow());

        var sinHasta = ValidadorAuditoria.validarFiltros(filtro(HOY, null, ""));
        assertEquals(new ErrorCampo("hasta", CodigoError.CAMPO_OBLIGATORIO), sinHasta.orElseThrow());
    }

    @Test
    void elPeriodoNoPuedeTerminarAntesDeEmpezar() {
        var error = ValidadorAuditoria.validarFiltros(filtro(HOY, HOY.minusDays(1), ""));
        assertEquals(new ErrorCampo("hasta", CodigoError.CAMPO_NO_VALIDO), error.orElseThrow());
    }

    @Test
    void elUsuarioNoPuedeSuperarLaLongitudMaxima() {
        String largo = "u".repeat(ValidadorAuditoria.LONGITUD_MAXIMA_USUARIO + 1);
        var error = ValidadorAuditoria.validarFiltros(filtro(HOY.minusDays(1), HOY, largo));
        assertEquals(new ErrorCampo("usuario", CodigoError.CAMPO_NO_VALIDO), error.orElseThrow());
        assertTrue(ValidadorAuditoria.validarFiltros(filtro(HOY, HOY, "admin1")).isEmpty());
        assertFalse(ValidadorAuditoria.validarFiltros(filtro(HOY, HOY, "u".repeat(20))).isPresent());
    }

    @Test
    void unFiltroNuloSeRechazaComoFaltaDeDesde() {
        var error = ValidadorAuditoria.validarFiltros(null);
        assertEquals(new ErrorCampo("desde", CodigoError.CAMPO_OBLIGATORIO), error.orElseThrow());
    }
}

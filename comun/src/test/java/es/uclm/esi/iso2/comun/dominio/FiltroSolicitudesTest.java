package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class FiltroSolicitudesTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 11, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 11, 30);

    static FiltroSolicitudes conFiltros() {
        return new FiltroSolicitudes("12345678Z", EstadoSolicitud.PENDIENTE_DE_CITAR, DESDE, HASTA);
    }

    @Test
    void sinFiltrosNoExcluyeNada() {
        assertNull(FiltroSolicitudes.SIN_FILTROS.dniPaciente());
        assertNull(FiltroSolicitudes.SIN_FILTROS.estado());
        assertNull(FiltroSolicitudes.SIN_FILTROS.desde());
        assertNull(FiltroSolicitudes.SIN_FILTROS.hasta());
    }

    @Test
    void accesoALosCampos() {
        FiltroSolicitudes f = conFiltros();
        assertEquals("12345678Z", f.dniPaciente());
        assertEquals(EstadoSolicitud.PENDIENTE_DE_CITAR, f.estado());
        assertEquals(DESDE, f.desde());
        assertEquals(HASTA, f.hasta());
    }

    @Test
    void igualdadYHashCode() {
        assertEquals(conFiltros(), conFiltros());
        assertEquals(conFiltros().hashCode(), conFiltros().hashCode());
    }

    @Test
    void cadaCampoParticipaEnLaIgualdad() {
        FiltroSolicitudes base = conFiltros();
        assertNotEquals(base, new FiltroSolicitudes("X1234567L", base.estado(), base.desde(), base.hasta()));
        assertNotEquals(base, new FiltroSolicitudes(base.dniPaciente(), EstadoSolicitud.CITADA,
                base.desde(), base.hasta()));
        assertNotEquals(base, new FiltroSolicitudes(base.dniPaciente(), base.estado(),
                DESDE.plusDays(1), base.hasta()));
        assertNotEquals(base, new FiltroSolicitudes(base.dniPaciente(), base.estado(),
                base.desde(), HASTA.minusDays(1)));
    }
}

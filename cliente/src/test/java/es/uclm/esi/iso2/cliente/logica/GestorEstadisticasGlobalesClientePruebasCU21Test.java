package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioEstadisticas;
import es.uclm.esi.iso2.cliente.servicio.ServicioEstadisticasGlobales;
import es.uclm.esi.iso2.cliente.servicio.ServicioEstadisticasGlobalesEnMemoria;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas cruzadas (DEC-052) de {@link GestorEstadisticasGlobalesCliente} para CU21.
 * Complementa {@code GestorEstadisticasGlobalesClienteTest} (CP-CU21-47..55).
 */
class GestorEstadisticasGlobalesClientePruebasCU21Test {

    /** Doble que falla si el gestor intenta invocarlo pese a una validación local fallida. */
    private static final class ServicioProhibido implements ServicioEstadisticasGlobales {
        int llamadas;

        @Override
        public List<TipoPrueba> listarTiposPrueba() {
            llamadas++;
            throw new AssertionError("No debía llamarse a listarTiposPrueba");
        }

        @Override
        public List<LineaSolicitudesMedico> solicitudes(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            llamadas++;
            throw new AssertionError("No debía llamarse a solicitudes");
        }

        @Override
        public List<LineaEsperasMedico> esperas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            llamadas++;
            throw new AssertionError("No debía llamarse a esperas");
        }

        @Override
        public List<LineaUsoRecurso> recursos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            llamadas++;
            throw new AssertionError("No debía llamarse a recursos");
        }

        @Override
        public List<LineaUsoMedico> medicos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            llamadas++;
            throw new AssertionError("No debía llamarse a medicos");
        }
    }

    /** Doble que siempre lanza un error de servicio controlado. */
    private static final class ServicioConError implements ServicioEstadisticasGlobales {
        private final CodigoError codigo;
        private final String detalle;

        ServicioConError(CodigoError codigo, String detalle) {
            this.codigo = codigo;
            this.detalle = detalle;
        }

        private ExcepcionServicioEstadisticas fallo() {
            return new ExcepcionServicioEstadisticas(codigo, detalle, null);
        }

        @Override
        public List<TipoPrueba> listarTiposPrueba() {
            throw fallo();
        }

        @Override
        public List<LineaSolicitudesMedico> solicitudes(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            throw fallo();
        }

        @Override
        public List<LineaEsperasMedico> esperas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            throw fallo();
        }

        @Override
        public List<LineaUsoRecurso> recursos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            throw fallo();
        }

        @Override
        public List<LineaUsoMedico> medicos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            throw fallo();
        }
    }

    @Test
    @DisplayName("CP-CU21-74: periodo de 1 día (desde == hasta) con filtro por tipo devuelve líneas y Total (CA-06)")
    void periodoUnDiaConFiltro() {
        GestorEstadisticasGlobalesCliente gestor = new GestorEstadisticasGlobalesCliente(
                ServicioEstadisticasGlobalesEnMemoria.conDatosDeEjemplo());

        ResultadoEstadisticas<List<LineaUsoMedico>> r = gestor.medicos("09/12/2026", "09/12/2026", 1);

        assertTrue(r.exito());
        assertEquals(List.of(
                new LineaUsoMedico("medico1", 2, 1, 0, 0),
                new LineaUsoMedico("Total", 2, 1, 0, 0)), r.valor());
        assertTrue(r.valor().get(0).adherencia().isEmpty());
        assertEquals(MensajesEstadisticas.USO_MEDICOS, r.mensaje());
    }

    @ParameterizedTest(name = "CP-CU21-75: desde vacío/nulo [{0}] -> CAMPO_OBLIGATORIO en desde")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("CP-CU21-75: desde nulo, vacío o espacios falla en validación local sin llamar al servicio (FA-01)")
    void desdeVacioONulo(String desde) {
        ServicioProhibido stub = new ServicioProhibido();
        GestorEstadisticasGlobalesCliente gestor = new GestorEstadisticasGlobalesCliente(stub);

        ResultadoEstadisticas<List<LineaSolicitudesMedico>> r = gestor.solicitudes(desde, "31/12/2026", null);

        assertFalse(r.exito());
        assertFalse(r.sinConexion());
        assertEquals("desde", r.campoConError());
        assertEquals(0, stub.llamadas);
    }

    @ParameterizedTest(name = "CP-CU21-76: fecha inválida [{0}] rechazada localmente")
    @ValueSource(strings = {"29/02/2026", "31/04/2026", "2026-12-01"})
    @DisplayName("CP-CU21-76: fechas límite inexistentes o formato ISO en desde y hasta se rechazan sin llamar al servicio (FA-01)")
    void fechasLimiteInexistentesOFormatoIso(String fechaInvalida) {
        ServicioProhibido stub = new ServicioProhibido();
        GestorEstadisticasGlobalesCliente gestor = new GestorEstadisticasGlobalesCliente(stub);

        ResultadoEstadisticas<List<LineaSolicitudesMedico>> rDesde = gestor.solicitudes(fechaInvalida, "31/12/2026", null);
        ResultadoEstadisticas<List<LineaUsoMedico>> rHasta = gestor.medicos("01/12/2026", fechaInvalida, null);

        assertFalse(rDesde.exito());
        assertEquals("desde", rDesde.campoConError());
        assertFalse(rHasta.exito());
        assertEquals("hasta", rHasta.campoConError());
        assertEquals(0, stub.llamadas);
    }

    @Test
    @DisplayName("CP-CU21-77: hasta 1 día anterior a desde en las 4 operaciones falla en hasta sin llamar al servicio (FA-02)")
    void hastaUnDiaAnteriorEnCuatroOperaciones() {
        ServicioProhibido stub = new ServicioProhibido();
        GestorEstadisticasGlobalesCliente gestor = new GestorEstadisticasGlobalesCliente(stub);

        assertEquals("hasta", gestor.solicitudes("10/12/2026", "09/12/2026", null).campoConError());
        assertEquals("hasta", gestor.esperas("10/12/2026", "09/12/2026", null).campoConError());
        assertEquals("hasta", gestor.recursos("10/12/2026", "09/12/2026", null).campoConError());
        assertEquals("hasta", gestor.medicos("10/12/2026", "09/12/2026", null).campoConError());
        assertEquals(0, stub.llamadas);
    }

    @Test
    @DisplayName("CP-CU21-78: ERROR_INTERNO del servicio devuelve fallo general sin campo marcado ni sinConexion")
    void errorInternoEnCuatroOperaciones() {
        GestorEstadisticasGlobalesCliente gestor = new GestorEstadisticasGlobalesCliente(
                new ServicioConError(CodigoError.ERROR_INTERNO, null));

        ResultadoEstadisticas<?>[] resultados = {
                gestor.solicitudes("01/12/2026", "31/12/2026", null),
                gestor.esperas("01/12/2026", "31/12/2026", null),
                gestor.recursos("01/12/2026", "31/12/2026", null),
                gestor.medicos("01/12/2026", "31/12/2026", null)
        };

        for (ResultadoEstadisticas<?> r : resultados) {
            assertFalse(r.exito());
            assertFalse(r.sinConexion());
            assertNull(r.campoConError());
            assertFalse(r.mensaje().isBlank());
        }
    }
}

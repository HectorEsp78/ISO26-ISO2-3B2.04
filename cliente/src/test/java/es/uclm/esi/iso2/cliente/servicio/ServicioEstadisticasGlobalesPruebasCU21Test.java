package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas cruzadas (DEC-052) de {@link ServicioEstadisticasGlobalesEnMemoria} y
 * {@link FabricaServicioEstadisticas#crearGlobales} para CU21.
 * Complementa {@code ServicioEstadisticasGlobalesEnMemoriaTest} (CP-CU21-41..44) y
 * {@code FabricaServicioEstadisticasTest} (CP-CU21-45..46).
 */
class ServicioEstadisticasGlobalesPruebasCU21Test {

    @Test
    @DisplayName("CP-CU21-79: ServicioEstadisticasGlobalesEnMemoria valida hasta nulo, tipo inexistente y periodo vacío en 1 día")
    void enMemoriaHastaNuloTipoInexistenteYPeriodoVacio() {
        ServicioEstadisticasGlobalesEnMemoria servicio = ServicioEstadisticasGlobalesEnMemoria.conDatosDeEjemplo();
        LocalDate diaSinDatos = LocalDate.of(2026, 12, 15);

        assertTrue(servicio.solicitudes(diaSinDatos, diaSinDatos, null).isEmpty());
        assertTrue(servicio.esperas(diaSinDatos, diaSinDatos, null).isEmpty());
        assertTrue(servicio.recursos(diaSinDatos, diaSinDatos, null).isEmpty());
        assertTrue(servicio.medicos(diaSinDatos, diaSinDatos, null).isEmpty());

        ExcepcionServicioEstadisticas sinHasta = assertThrows(ExcepcionServicioEstadisticas.class,
                () -> servicio.medicos(LocalDate.of(2026, 12, 1), null, null));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, sinHasta.codigo());
        assertEquals("hasta", sinHasta.detalle());

        ExcepcionServicioEstadisticas tipoInvalido = assertThrows(ExcepcionServicioEstadisticas.class,
                () -> servicio.recursos(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), 0));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, tipoInvalido.codigo());
        assertEquals("idTipoPrueba", tipoInvalido.detalle());
    }

    @ParameterizedTest(name = "CP-CU21-80: crearGlobales con puerto límite válido {0}")
    @ValueSource(strings = {"1", "65535"})
    @DisplayName("CP-CU21-80: FabricaServicioEstadisticas.crearGlobales acepta puertos límite 1 y 65535")
    void fabricaPuertosLimiteValidos(String puerto) {
        Map<String, String> props = Map.of(
                "radiodiagnostico.modo", "socket",
                "radiodiagnostico.host", "127.0.0.1",
                "radiodiagnostico.puerto", puerto);

        ServicioEstadisticasGlobalesSocket s =
                (ServicioEstadisticasGlobalesSocket) FabricaServicioEstadisticas.crearGlobales(props::get);

        assertEquals("127.0.0.1", s.host());
        assertEquals(Integer.parseInt(puerto), s.puerto());
    }

    @ParameterizedTest(name = "CP-CU21-80: crearGlobales con puerto límite inválido {0}")
    @ValueSource(strings = {"-1", "0", "65536"})
    @DisplayName("CP-CU21-80: FabricaServicioEstadisticas.crearGlobales rechaza puertos fuera de [1, 65535]")
    void fabricaPuertosLimiteInvalidos(String puerto) {
        Map<String, String> props = Map.of(
                "radiodiagnostico.modo", "socket",
                "radiodiagnostico.puerto", puerto);

        assertThrows(IllegalArgumentException.class, () -> FabricaServicioEstadisticas.crearGlobales(props::get));
    }
}

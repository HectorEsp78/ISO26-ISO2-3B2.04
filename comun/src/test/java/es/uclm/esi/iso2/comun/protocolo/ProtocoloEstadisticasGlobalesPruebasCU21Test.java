package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Pruebas cruzadas (DEC-052) de {@link ProtocoloEstadisticasGlobales} para CU21.
 * Complementa {@code ProtocoloEstadisticasGlobalesTest} (CP-CU21-06..10).
 */
class ProtocoloEstadisticasGlobalesPruebasCU21Test {

    @ParameterizedTest(name = "CP-CU21-57: operación {0} con periodo de 1 día y filtro {1}")
    @MethodSource("operacionesGlobales")
    @DisplayName("CP-CU21-57: peticiones de las 4 operaciones globales con periodo de 1 día y filtro nulo o válido")
    void peticionesCuatroOperacionesPeriodoUnDia(String operacion, Integer idTipo, String sufijoEsperado) {
        LocalDate dia = LocalDate.of(2026, 12, 10);

        String mensaje = ProtocoloEstadisticasGlobales.peticion(operacion, dia, dia, idTipo);

        assertEquals(operacion + ";2026-12-10;2026-12-10;" + sufijoEsperado, mensaje);
    }

    private static Stream<Arguments> operacionesGlobales() {
        return Stream.of(
                Arguments.of(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_SOLICITUDES, 1, "1"),
                Arguments.of(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_ESPERAS, null, ""),
                Arguments.of(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_RECURSOS, 2, "2"),
                Arguments.of(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_MEDICOS, null, "")
        );
    }

    @Test
    @DisplayName("CP-CU21-58: ida y vuelta de medicos conserva barra invertida y caracteres escapables en idMedico")
    void idaYVueltaCaracteresEscapables() {
        List<LineaUsoMedico> entrada = List.of(
                new LineaUsoMedico("med\\A;1", 0, 1, 2, 0),
                new LineaUsoMedico("med\nB", 3, 0, 0, 1)
        );

        String respuesta = ProtocoloEstadisticasGlobales.respuestaMedicos(entrada);
        List<String> partes = Protocolo.descomponer(respuesta);

        assertEquals(Protocolo.OK, partes.get(0));
        assertEquals(entrada, ProtocoloEstadisticasGlobales.medicosDesdeCampos(partes.subList(1, partes.size())));
    }

    @Test
    @DisplayName("CP-CU21-59: medicosDesdeCampos con lista vacía, n no numérico o n negativo lanza IllegalArgumentException")
    void medicosCamposVaciosONInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloEstadisticasGlobales.medicosDesdeCampos(List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloEstadisticasGlobales.medicosDesdeCampos(List.of("abc")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloEstadisticasGlobales.medicosDesdeCampos(List.of("-1")));
    }

    @ParameterizedTest(name = "CP-CU21-60: campos inválidos {0}")
    @MethodSource("contadoresInvalidos")
    @DisplayName("CP-CU21-60: medicosDesdeCampos rechaza contadores no numéricos o negativos en cualquier estado")
    void medicosContadoresInvalidos(String descripcion, List<String> campos) {
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloEstadisticasGlobales.medicosDesdeCampos(campos), descripcion);
    }

    private static Stream<Arguments> contadoresInvalidos() {
        return Stream.of(
                Arguments.of("pendientes no numérico", List.of("1", "m1", "x", "0", "0", "0")),
                Arguments.of("pendientes negativo", List.of("1", "m1", "-1", "0", "0", "0")),
                Arguments.of("citadas negativo", List.of("1", "m1", "0", "-1", "0", "0")),
                Arguments.of("realizadas negativo", List.of("1", "m1", "0", "0", "-1", "0")),
                Arguments.of("canceladas negativo", List.of("1", "m1", "0", "0", "0", "-1")),
                Arguments.of("sobra un campo", List.of("1", "m1", "0", "0", "0", "0", "extra"))
        );
    }
}

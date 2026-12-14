package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.GrupoMotivo;
import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ProtocoloInformesOperativosPruebasCU16Test {

    @Test
    @DisplayName("CP-CU16-92: ida y vuelta conserva \\, ;, salto de línea y retorno de carro")
    void escape() {
        String nombre = "Sala \\ 1; turno\nmañana\r";
        String respuesta = ProtocoloInformesOperativos.respuestaOcupacion(
                List.of(new LineaOcupacion(1, nombre, 1, 120, 30, 0)));
        List<String> campos = Protocolo.descomponer(respuesta);
        LineaOcupacion leida = ProtocoloInformesOperativos
                .ocupacionDesdeCampos(campos.subList(1, campos.size())).get(0);
        assertEquals(nombre, leida.recurso());
    }

    static Stream<List<String>> numeroDeLineasInvalido() {
        return Stream.of(
                List.of("-1"),
                List.of("x"),
                List.of("1", "1", "Sala", "1", "120", "30"),
                List.of("0", "1"));
    }

    @ParameterizedTest(name = "CP-CU16-93: {0} -> IllegalArgumentException")
    @MethodSource("numeroDeLineasInvalido")
    void numeroDeLineasInvalido(List<String> campos) {
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloInformesOperativos.ocupacionDesdeCampos(campos));
    }

    static Stream<List<String>> numerosInvalidos() {
        return Stream.of(
                List.of("1", "1", "Sala", "x", "120", "30", "0"),
                List.of("1", "1", "Sala", "1", "120", "-1", "0"),
                List.of("1", "1", "TAC", "x", "0", "0", "0", "0"));
    }

    @ParameterizedTest(name = "CP-CU16-94: {0} -> IllegalArgumentException")
    @MethodSource("numerosInvalidos")
    void numerosInvalidos(List<String> campos) {
        assertThrows(IllegalArgumentException.class, () -> {
            if (campos.size() == 7) {
                ProtocoloInformesOperativos.ocupacionDesdeCampos(campos);
            } else {
                ProtocoloInformesOperativos.cancelacionesDesdeCampos(campos);
            }
        });
    }

    @Test
    @DisplayName("CP-CU16-95: prioridad inexistente y línea truncada -> IllegalArgumentException")
    void enumInvalidoYLineaTruncada() {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloInformesOperativos.esperasDesdeCampos(
                List.of("1", "1", "TAC", "NO_EXISTE", "0", "0", "0", "0", "0", "0")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloInformesOperativos.cancelacionesDesdeCampos(
                List.of("1", "1", "TAC", "10", "0", "0", "0")));
    }

    @Test
    @DisplayName("CP-CU16-96: los grupos de motivo ausentes llegan a 0 y se conserva el orden")
    void gruposDeMotivo() {
        LineaCancelaciones original = new LineaCancelaciones(1, "TAC", 3,
                Map.of(GrupoMotivo.PACIENTE, 2));
        String respuesta = ProtocoloInformesOperativos.respuestaCancelaciones(List.of(original));
        List<String> campos = Protocolo.descomponer(respuesta);
        LineaCancelaciones leida = ProtocoloInformesOperativos
                .cancelacionesDesdeCampos(campos.subList(1, campos.size())).get(0);
        assertEquals(2, leida.porMotivo().get(GrupoMotivo.PACIENTE));
        for (GrupoMotivo grupo : GrupoMotivo.values()) {
            assertTrue(leida.porMotivo().containsKey(grupo));
        }
        assertEquals(0, leida.porMotivo().get(GrupoMotivo.MEDICO));
        assertEquals(0, leida.porMotivo().get(GrupoMotivo.BAJA_PACIENTE));
        assertEquals(0, leida.porMotivo().get(GrupoMotivo.OTROS));
    }
}

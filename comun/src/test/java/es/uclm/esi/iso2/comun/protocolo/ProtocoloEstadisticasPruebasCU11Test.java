package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.Prioridad;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU11 (DEC-052 y DEC-096) sobre {@link ProtocoloEstadisticas} (DEC-131):
 * peticiones con campos vacíos o con caracteres de escape, respuestas sin líneas y lectura de
 * respuestas mal formadas, cada defecto aislado. Complementan a {@code ProtocoloEstadisticasTest}
 * (CP-CU11-15 a 21).
 */
class ProtocoloEstadisticasPruebasCU11Test {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);
    private static final List<String> OPERACIONES = List.of(ProtocoloEstadisticas.ESTADISTICAS_SOLICITUDES,
            ProtocoloEstadisticas.ESTADISTICAS_ESPERAS, ProtocoloEstadisticas.ESTADISTICAS_RECURSOS);

    /** Los lectores de las tres respuestas, para probar lo mismo en cada una. */
    private static final List<Function<List<String>, ?>> LECTORES = List.of(
            ProtocoloEstadisticas::solicitudesDesdeCampos, ProtocoloEstadisticas::esperasDesdeCampos,
            ProtocoloEstadisticas::recursosDesdeCampos);

    private static void assertRechaza(List<String> campos, String descripcion) {
        for (Function<List<String>, ?> lector : LECTORES) {
            assertThrows(IllegalArgumentException.class, () -> lector.apply(campos), descripcion);
        }
    }

    @Test
    @DisplayName("CP-CU11-81: petición sin fechas ni tipo → los tres últimos campos van vacíos")
    void cp81PeticionConCamposVacios() {
        for (String operacion : OPERACIONES) {
            assertEquals(operacion + ";medico1;;;", ProtocoloEstadisticas.peticion(operacion, "medico1", null, null, null));
        }
    }

    @Test
    @DisplayName("CP-CU11-82: un médico con «;» y «\\» se escapa y se recupera igual, con los 5 campos de la petición")
    void cp82MedicoConCaracteresDeEscape() {
        String medico = "me;d\\ico";

        String peticion = ProtocoloEstadisticas.peticion(ProtocoloEstadisticas.ESTADISTICAS_SOLICITUDES, medico,
                DESDE, HASTA, 4);

        assertEquals(List.of("ESTADISTICAS_SOLICITUDES", medico, "2026-12-01", "2026-12-31", "4"),
                Protocolo.descomponer(peticion));
        assertEquals("ESTADISTICAS_SOLICITUDES;me\\;d\\\\ico;2026-12-01;2026-12-31;4", peticion);
    }

    @Test
    @DisplayName("CP-CU11-83: las tres respuestas sin líneas son «OK;0» y se leen como listas vacías")
    void cp83RespuestasSinLineas() {
        assertEquals("OK;0", ProtocoloEstadisticas.respuestaSolicitudes(List.of()));
        assertEquals("OK;0", ProtocoloEstadisticas.respuestaEsperas(List.of()));
        assertEquals("OK;0", ProtocoloEstadisticas.respuestaRecursos(List.of()));
        List<String> datos = Respuesta.leer("OK;0").datos();
        assertEquals(List.of("0"), datos);
        assertTrue(ProtocoloEstadisticas.solicitudesDesdeCampos(datos).isEmpty());
        assertTrue(ProtocoloEstadisticas.esperasDesdeCampos(datos).isEmpty());
        assertTrue(ProtocoloEstadisticas.recursosDesdeCampos(datos).isEmpty());
    }

    @Test
    @DisplayName("CP-CU11-84: número de líneas vacío, no numérico, negativo o que no cuadra con los campos → IllegalArgumentException")
    void cp84NumeroDeLineasNoValido() {
        assertRechaza(List.of(), "sin ningún campo");
        assertRechaza(List.of(""), "n vacío");
        assertRechaza(List.of("x"), "n no numérico");
        assertRechaza(List.of("-1"), "n negativo");
        assertRechaza(List.of("1"), "n = 1 y ningún campo de línea");
        assertRechaza(List.of("0", "sobra"), "n = 0 con un campo de más");
    }

    @Test
    @DisplayName("CP-CU11-85: un número fuera de int, decimal o negativo en una línea → IllegalArgumentException")
    void cp85NumeroDeLineaNoValido() {
        for (String malo : new String[] {"2147483648", "1.5", "-1", ""}) {
            assertThrows(IllegalArgumentException.class,
                    () -> ProtocoloEstadisticas.solicitudesDesdeCampos(List.of("1", "1", "TAC", malo, "0", "0", "0")),
                    "pendientes = [" + malo + "]");
        }
        // Los días y los minutos son long: 2147483648 es válido, lo que no lo es es un decimal, un negativo o vacío
        for (String malo : new String[] {"1.5", "-1", ""}) {
            assertThrows(IllegalArgumentException.class,
                    () -> ProtocoloEstadisticas.recursosDesdeCampos(List.of("1", "1", "TAC 1", "2", malo)),
                    "minutos = [" + malo + "]");
            assertThrows(IllegalArgumentException.class,
                    () -> ProtocoloEstadisticas.esperasDesdeCampos(esperaCon("URGENTE", "1", malo, "3")),
                    "totalDias = [" + malo + "]");
        }
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloEstadisticas.recursosDesdeCampos(List.of("1", "1", "TAC 1", "2", "9223372036854775808")),
                "minutos mayor que long");
    }

    @Test
    @DisplayName("CP-CU11-86: prioridad en minúsculas o vacía → IllegalArgumentException")
    void cp86PrioridadNoValida() {
        for (String prioridad : new String[] {"urgente", "Urgente", ""}) {
            assertThrows(IllegalArgumentException.class,
                    () -> ProtocoloEstadisticas.esperasDesdeCampos(esperaCon(prioridad, "1", "3", "3")),
                    "prioridad = [" + prioridad + "]");
        }
        assertEquals(Prioridad.URGENTE,
                ProtocoloEstadisticas.esperasDesdeCampos(esperaCon("URGENTE", "1", "3", "3")).get(0).prioridad());
    }

    @Test
    @DisplayName("CP-CU11-87: días y minutos mayores que int se conservan en la ida y vuelta")
    void cp87NumerosMayoresQueInt() {
        long enorme = 3_000_000_000L;
        LineaEsperasMedico espera = new LineaEsperasMedico(1, "TAC", Prioridad.URGENTE,
                new DatosEspera(2, enorme, enorme), new DatosEspera(0, 0, 0), new DatosEspera(1, 5, 5));
        LineaUsoRecurso recurso = new LineaUsoRecurso(1, "TAC 1", 2, 5_000_000_000L);

        List<LineaEsperasMedico> esperas = ProtocoloEstadisticas
                .esperasDesdeCampos(Respuesta.leer(ProtocoloEstadisticas.respuestaEsperas(List.of(espera))).datos());
        List<LineaUsoRecurso> recursos = ProtocoloEstadisticas
                .recursosDesdeCampos(Respuesta.leer(ProtocoloEstadisticas.respuestaRecursos(List.of(recurso))).datos());

        assertEquals(List.of(espera), esperas);
        assertEquals(List.of(recurso), recursos);
    }

    @Test
    @DisplayName("CP-CU11-88: una línea con un campo de menos o de más que el formato → IllegalArgumentException")
    void cp88LineaConNumeroDeCamposIncorrecto() {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloEstadisticas
                .esperasDesdeCampos(List.of("1", "1", "TAC", "URGENTE", "1", "3", "3", "0", "0", "0", "0", "0")),
                "esperas con 11 campos");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloEstadisticas.recursosDesdeCampos(List.of("1", "1", "TAC 1", "2")),
                "recursos con 3 campos");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloEstadisticas.solicitudesDesdeCampos(List.of("1", "1", "TAC", "0", "0", "0", "0", "0")),
                "solicitudes con 7 campos");
    }

    /** Una línea de esperas con 12 campos: solo cambian la prioridad y los tres números de «hasta la cita». */
    private static List<String> esperaCon(String prioridad, String numero, String totalDias, String maximoDias) {
        return List.of("1", "1", "TAC", prioridad, numero, totalDias, maximoDias, "0", "0", "0", "0", "0", "0");
    }
}

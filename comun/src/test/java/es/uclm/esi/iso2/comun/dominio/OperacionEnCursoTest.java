package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas del modelo de CU22: operación en curso, tipos y resúmenes. */
class OperacionEnCursoTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 10, 10, 0);

    private static OperacionEnCurso alta(Map<String, String> datos) {
        return new OperacionEnCurso(3, "recepcion1", TipoOperacion.ALTA_PACIENTE, datos, null, null, T, T,
                T.plusHours(24));
    }

    @Test
    @DisplayName("CP-CU22-45 Sin estado ni resultado, la operación está EN_CURSO con resultado vacío")
    void valoresPorDefecto() {
        OperacionEnCurso o = alta(null);

        assertEquals(EstadoOperacion.EN_CURSO, o.estado());
        assertEquals("", o.resultado());
        assertTrue(o.datos().isEmpty());
        assertTrue(o.enCurso());
    }

    @Test
    @DisplayName("CP-CU22-46 Los datos son una copia que no se puede modificar y conserva el orden")
    void datosInmutables() {
        Map<String, String> original = new LinkedHashMap<>();
        original.put("nombre", "Ana");
        original.put("dni", "12345678Z");
        OperacionEnCurso o = alta(original);
        original.put("telefono", "600123456");

        assertEquals("[nombre, dni]", o.datos().keySet().toString());
        assertThrows(UnsupportedOperationException.class, () -> o.datos().put("x", "y"));
        assertEquals("Ana", o.valor("nombre"));
        assertEquals("", o.valor("sexo"));
    }

    @Test
    @DisplayName("CP-CU22-47 Caduca justo en su fecha de caducidad")
    void caducidad() {
        OperacionEnCurso o = alta(Map.of("dni", "1"));

        assertFalse(o.caducada(T.plusHours(24).minusSeconds(1)));
        assertTrue(o.caducada(T.plusHours(24)));
        assertTrue(o.caducada(T.plusDays(2)));
    }

    @Test
    @DisplayName("CP-CU22-48 conDatos, conEstado y conId cambian solo lo que dicen")
    void copias() {
        OperacionEnCurso o = alta(Map.of("dni", "1"));
        LocalDateTime despues = T.plusHours(3);

        OperacionEnCurso datos = o.conDatos(Map.of("dni", "2"), despues, despues.plusHours(24));
        assertEquals(Map.of("dni", "2"), datos.datos());
        assertEquals(T, datos.creada());
        assertEquals(despues, datos.actualizada());
        assertEquals(despues.plusHours(24), datos.caduca());

        OperacionEnCurso estado = o.conEstado(EstadoOperacion.CONFIRMADA, "Hecho", despues);
        assertEquals(EstadoOperacion.CONFIRMADA, estado.estado());
        assertEquals("Hecho", estado.resultado());
        assertEquals(o.caduca(), estado.caduca());
        assertFalse(estado.enCurso());

        assertEquals(9L, o.conId(9).id());
        assertEquals(o.datos(), o.conId(9).datos());
    }

    @Test
    @DisplayName("CP-CU22-49 El resumen identifica cada tipo con lo que ya se ha escrito")
    void resumen() {
        assertEquals("12345678Z Ana López", TipoOperacion.ALTA_PACIENTE.resumir(
                Map.of("dni", "12345678Z", "nombre", "Ana", "apellidos", "López")));
        assertEquals("", TipoOperacion.ALTA_PACIENTE.resumir(Map.of()));
        assertEquals("12345678Z 2026-12-10T09:30", TipoOperacion.PROGRAMAR_CITA.resumir(
                Map.of("dni", "12345678Z", "inicio", "2026-12-10T09:30")));
        assertEquals("1 cita", TipoOperacion.REPROGRAMAR_CITAS.resumir(Map.of("citas", "15,2,,")));
        assertEquals("2 citas", TipoOperacion.REPROGRAMAR_CITAS.resumir(Map.of("citas", "15,2,,\n\n16,,,5")));
        assertEquals("", TipoOperacion.REPROGRAMAR_CITAS.resumir(Map.of()));
        assertEquals(TipoOperacion.ALTA_PACIENTE, alta(Map.of("dni", "1")).resumen().tipo());
        assertEquals(3L, alta(Map.of("dni", "1")).resumen().id());
    }

    @Test
    @DisplayName("CP-CU22-50 Cada tipo conoce sus datos y solo esos")
    void camposDelTipo() {
        assertTrue(TipoOperacion.ALTA_PACIENTE.admiteCampo("tarjetaSanitaria"));
        assertFalse(TipoOperacion.ALTA_PACIENTE.admiteCampo("inicio"));
        assertTrue(TipoOperacion.PROGRAMAR_CITA.admiteCampo("duracion"));
        assertTrue(TipoOperacion.REPROGRAMAR_CITAS.admiteCampo("citas"));
        assertTrue(TipoOperacion.REPROGRAMAR_CITAS.campos().get(0).multilinea());
        assertFalse(TipoOperacion.ALTA_PACIENTE.campos().get(0).multilinea());
        assertEquals(9, TipoOperacion.ALTA_PACIENTE.campos().size());
        for (TipoOperacion tipo : TipoOperacion.values()) {
            assertFalse(tipo.descripcion().isBlank());
        }
    }
}

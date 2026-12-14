package es.uclm.esi.iso2.servidor.opiniones;

import static es.uclm.esi.iso2.servidor.opiniones.BaseDatosOpinion.DE_BAJA;
import static es.uclm.esi.iso2.servidor.opiniones.BaseDatosOpinion.NO_EXISTE;
import static es.uclm.esi.iso2.servidor.opiniones.BaseDatosOpinion.OTRO_PACIENTE;
import static es.uclm.esi.iso2.servidor.opiniones.BaseDatosOpinion.PACIENTE;
import static es.uclm.esi.iso2.servidor.opiniones.BaseDatosOpinion.SIN_PRUEBAS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Reglas de CU04 con una base de datos H2 y la comprobación de pacientes simulada. */
class OpinionServiceTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 1, 10, 15, 30);

    private IOpinionService servicio;

    @BeforeEach
    void preparar() {
        FabricaConexiones conexiones = BaseDatosOpinion.nueva();
        Clock reloj = Clock.fixed(Instant.parse("2026-12-01T10:15:30.789Z"), ZoneOffset.UTC);
        servicio = new OpinionService(new OpinionDAO(conexiones), BaseDatosOpinion.PACIENTES, reloj);
    }

    private static OpinionException error(Runnable operacion) {
        return assertThrows(OpinionException.class, operacion::run);
    }

    private static void assertError(OpinionException e, CodigoError codigo, String detalle) {
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    // ---- Flujo 6.1: pruebas valorables ----

    @Test
    @DisplayName("Lista las pruebas realizadas del paciente, la más reciente primero, sin las canceladas ni las de otros")
    void listarPruebas() {
        List<PruebaValorable> pruebas = servicio.listarPruebasValorables(PACIENTE);

        assertEquals(List.of(2L, 1L), pruebas.stream().map(PruebaValorable::idPrueba).toList());
        assertEquals("Ecografía abdominal", pruebas.get(0).tipoPrueba());
        assertEquals(LocalDateTime.of(2026, 11, 15, 10, 30), pruebas.get(0).fechaHoraRealizacion());
        assertFalse(pruebas.get(0).valorada());
    }

    @Test
    @DisplayName("Una prueba aparece como valorada cuando ya tiene encuesta")
    void listarMarcaLasValoradas() {
        servicio.registrarEncuesta(PACIENTE, 1, 5, 4, 3, "");

        List<PruebaValorable> pruebas = servicio.listarPruebasValorables(PACIENTE);

        assertFalse(pruebas.get(0).valorada());
        assertTrue(pruebas.get(1).valorada());
    }

    @Test
    @DisplayName("La encuesta de otro paciente no marca como valoradas las pruebas de este")
    void listarNoMezclaPacientes() {
        servicio.registrarEncuesta(OTRO_PACIENTE, 4, 1, 1, 1, "");

        assertEquals(List.of(), servicio.listarPruebasValorables(SIN_PRUEBAS));
        assertEquals(1, servicio.listarPruebasValorables(OTRO_PACIENTE).size());
        assertTrue(servicio.listarPruebasValorables(OTRO_PACIENTE).get(0).valorada());
        assertFalse(servicio.listarPruebasValorables(PACIENTE).get(0).valorada());
    }

    @Test
    @DisplayName("Paciente sin pruebas → lista vacía; el DNI en minúsculas se normaliza")
    void listarSinPruebas() {
        assertEquals(List.of(), servicio.listarPruebasValorables(SIN_PRUEBAS));
        assertEquals(2, servicio.listarPruebasValorables(" 12345678z ").size());
    }

    @Test
    @DisplayName("Listar: DNI vacío o mal escrito, paciente no registrado y paciente de baja")
    void listarErrores() {
        assertError(error(() -> servicio.listarPruebasValorables("")), CodigoError.CAMPO_OBLIGATORIO, "dni");
        assertError(error(() -> servicio.listarPruebasValorables("12345678A")), CodigoError.CAMPO_NO_VALIDO, "dni");
        assertError(error(() -> servicio.listarPruebasValorables(NO_EXISTE)), CodigoError.PACIENTE_NO_ENCONTRADO, null);
        assertError(error(() -> servicio.listarPruebasValorables(DE_BAJA)), CodigoError.PACIENTE_DE_BAJA, null);
    }

    // ---- Flujo 6.2: incidencias ----

    @Test
    @DisplayName("Registra una incidencia sobre el servicio, sin prueba, con el texto sin espacios sobrantes y la hora del servidor")
    void incidenciaSinPrueba() {
        IncidenciaPaciente i = servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.ESPERA, null,
                "  Esperé dos horas.  ");

        assertTrue(i.id() > 0);
        assertEquals(CategoriaIncidencia.ESPERA, i.categoria());
        assertNull(i.idPrueba());
        assertEquals("Esperé dos horas.", i.descripcion());
        assertEquals(AHORA, i.fechaHora());
    }

    @Test
    @DisplayName("Registra una incidencia sobre una prueba realizada del paciente; cada una tiene su identificador")
    void incidenciaConPrueba() {
        IncidenciaPaciente primera = servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.INSTALACIONES, 1L,
                "La sala estaba fría");
        IncidenciaPaciente segunda = servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.OTRA, 2L, "Otra cosa");

        assertEquals(1L, primera.idPrueba());
        assertEquals(2L, segunda.idPrueba());
        assertTrue(segunda.id() > primera.id());
    }

    @Test
    @DisplayName("Incidencia: descripción de 500 caracteres sí; de 501, vacía o en blanco no")
    void incidenciaLongitud() {
        assertEquals(500, servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.OTRA, null,
                "a".repeat(500)).descripcion().length());
        assertError(error(() -> servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.OTRA, null,
                "a".repeat(501))), CodigoError.CAMPO_NO_VALIDO, "descripcion");
        assertError(error(() -> servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.OTRA, null, "   ")),
                CodigoError.CAMPO_OBLIGATORIO, "descripcion");
        assertError(error(() -> servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.OTRA, null, null)),
                CodigoError.CAMPO_OBLIGATORIO, "descripcion");
    }

    @Test
    @DisplayName("Incidencia: sin categoría → CAMPO_OBLIGATORIO en categoria")
    void incidenciaSinCategoria() {
        assertError(error(() -> servicio.registrarIncidencia(PACIENTE, null, null, "Algo")),
                CodigoError.CAMPO_OBLIGATORIO, "categoria");
    }

    @Test
    @DisplayName("Incidencia: los datos mal escritos se avisan antes que el paciente (NC-CU03-01)")
    void incidenciaValidaAntesQueElPaciente() {
        assertError(error(() -> servicio.registrarIncidencia(NO_EXISTE, null, null, "Algo")),
                CodigoError.CAMPO_OBLIGATORIO, "categoria");
        assertError(error(() -> servicio.registrarIncidencia(DE_BAJA, CategoriaIncidencia.OTRA, null, "")),
                CodigoError.CAMPO_OBLIGATORIO, "descripcion");
        assertError(error(() -> servicio.registrarIncidencia("", null, null, "")), CodigoError.CAMPO_OBLIGATORIO, "dni");
    }

    @Test
    @DisplayName("Incidencia: paciente no registrado y paciente de baja")
    void incidenciaPaciente() {
        assertError(error(() -> servicio.registrarIncidencia(NO_EXISTE, CategoriaIncidencia.OTRA, null, "Algo")),
                CodigoError.PACIENTE_NO_ENCONTRADO, null);
        assertError(error(() -> servicio.registrarIncidencia(DE_BAJA, CategoriaIncidencia.OTRA, null, "Algo")),
                CodigoError.PACIENTE_DE_BAJA, null);
    }

    @Test
    @DisplayName("Incidencia: una prueba inexistente, cancelada o de otro paciente es PRUEBA_NO_ENCONTRADA (DEC-102)")
    void incidenciaPruebaNoPropia() {
        for (long id : new long[] {99, 3, 4}) {
            assertError(error(() -> servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.OTRA, id, "Algo")),
                    CodigoError.PRUEBA_NO_ENCONTRADA, null);
        }
    }

    // ---- Flujo 6.3: encuestas ----

    @Test
    @DisplayName("Registra la encuesta de una prueba con sus tres valoraciones, el comentario y la hora del servidor")
    void encuestaCorrecta() {
        EncuestaSatisfaccion e = servicio.registrarEncuesta(PACIENTE, 1, 5, 3, 1, "  Todo bien  ");

        assertTrue(e.id() > 0);
        assertEquals(1L, e.idPrueba());
        assertEquals(5, e.trato());
        assertEquals(3, e.espera());
        assertEquals(1, e.instalaciones());
        assertEquals("Todo bien", e.comentario());
        assertEquals(AHORA, e.fechaHora());
    }

    @Test
    @DisplayName("Encuesta sin comentario (null o vacío) → comentario vacío; las valoraciones 1 y 5 son válidas")
    void encuestaSinComentario() {
        assertEquals("", servicio.registrarEncuesta(PACIENTE, 1, 1, 1, 1, null).comentario());
        assertEquals("", servicio.registrarEncuesta(PACIENTE, 2, 5, 5, 5, "").comentario());
    }

    @Test
    @DisplayName("Encuesta: valoración fuera de 1 a 5 o sin elegir, y comentario de más de 500 caracteres")
    void encuestaValidacion() {
        assertError(error(() -> servicio.registrarEncuesta(PACIENTE, 1, 0, 3, 3, "")), CodigoError.CAMPO_NO_VALIDO, "trato");
        assertError(error(() -> servicio.registrarEncuesta(PACIENTE, 1, 3, 6, 3, "")), CodigoError.CAMPO_NO_VALIDO, "espera");
        assertError(error(() -> servicio.registrarEncuesta(PACIENTE, 1, 3, 3, -1, "")),
                CodigoError.CAMPO_NO_VALIDO, "instalaciones");
        assertError(error(() -> servicio.registrarEncuesta(PACIENTE, 1, null, 3, 3, "")),
                CodigoError.CAMPO_OBLIGATORIO, "trato");
        assertError(error(() -> servicio.registrarEncuesta(PACIENTE, 1, 3, 3, 3, "a".repeat(501))),
                CodigoError.CAMPO_NO_VALIDO, "comentario");
        assertEquals(500, servicio.registrarEncuesta(PACIENTE, 1, 3, 3, 3, "a".repeat(500)).comentario().length());
    }

    @Test
    @DisplayName("Encuesta: los datos mal escritos se avisan antes que el paciente y que la prueba")
    void encuestaValidaAntesQueElPaciente() {
        assertError(error(() -> servicio.registrarEncuesta(NO_EXISTE, 99, 9, 3, 3, "")), CodigoError.CAMPO_NO_VALIDO, "trato");
        assertError(error(() -> servicio.registrarEncuesta("12345678A", 1, 3, 3, 3, "")), CodigoError.CAMPO_NO_VALIDO, "dni");
    }

    @Test
    @DisplayName("Encuesta: paciente no registrado y paciente de baja")
    void encuestaPaciente() {
        assertError(error(() -> servicio.registrarEncuesta(NO_EXISTE, 1, 3, 3, 3, "")),
                CodigoError.PACIENTE_NO_ENCONTRADO, null);
        assertError(error(() -> servicio.registrarEncuesta(DE_BAJA, 1, 3, 3, 3, "")), CodigoError.PACIENTE_DE_BAJA, null);
    }

    @Test
    @DisplayName("Encuesta: una prueba inexistente, cancelada o de otro paciente es PRUEBA_NO_ENCONTRADA y no se guarda")
    void encuestaPruebaNoPropia() {
        for (long id : new long[] {99, 3, 4}) {
            assertError(error(() -> servicio.registrarEncuesta(PACIENTE, id, 3, 3, 3, "")),
                    CodigoError.PRUEBA_NO_ENCONTRADA, null);
        }
        // la prueba 4 es de otro paciente: sigue sin valorar para su dueño
        assertFalse(servicio.listarPruebasValorables(OTRO_PACIENTE).get(0).valorada());
    }

    @Test
    @DisplayName("Encuesta: solo una por prueba; la segunda es ENCUESTA_YA_EXISTE y no cambia la primera")
    void encuestaDuplicada() {
        servicio.registrarEncuesta(PACIENTE, 1, 5, 5, 5, "Primera");

        assertError(error(() -> servicio.registrarEncuesta(PACIENTE, 1, 1, 1, 1, "Segunda")),
                CodigoError.ENCUESTA_YA_EXISTE, null);
        // otra prueba del mismo paciente sí se puede valorar
        assertEquals(2L, servicio.registrarEncuesta(PACIENTE, 2, 4, 4, 4, "").idPrueba());
    }
}

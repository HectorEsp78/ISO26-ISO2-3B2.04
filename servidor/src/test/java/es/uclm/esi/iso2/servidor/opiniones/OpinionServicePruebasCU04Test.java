package es.uclm.esi.iso2.servidor.opiniones;

import static es.uclm.esi.iso2.servidor.opiniones.BaseDatosOpinion.DE_BAJA;
import static es.uclm.esi.iso2.servidor.opiniones.BaseDatosOpinion.NO_EXISTE;
import static es.uclm.esi.iso2.servidor.opiniones.BaseDatosOpinion.OTRO_PACIENTE;
import static es.uclm.esi.iso2.servidor.opiniones.BaseDatosOpinion.PACIENTE;
import static es.uclm.esi.iso2.servidor.opiniones.BaseDatosOpinion.SIN_PRUEBAS;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOpinion;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * Pruebas cruzadas de CU04 «Registrar incidencias y encuestas» (DEC-052), hechas por Álvaro sobre
 * el código de Alberto. Casos CP-CU04-01 a CP-CU04-38 del plan aprobado: el servicio con una base
 * de datos H2 (la de {@link BaseDatosOpinion}) y la comprobación de pacientes simulada.
 */
class OpinionServicePruebasCU04Test {

    /** El reloj marca 10:15:30,789; el servidor debe guardar 10:15:30 (sin fracciones, RN-07). */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 1, 10, 15, 30);
    private static final String DESCRIPCION = "La sala de espera estaba muy fría";

    private FabricaConexiones conexiones;
    private OpinionDAO dao;
    private IOpinionService servicio;

    @BeforeEach
    void preparar() {
        conexiones = BaseDatosOpinion.nueva();
        dao = new OpinionDAO(conexiones);
        servicio = nuevoServicio();
    }

    private IOpinionService nuevoServicio() {
        Clock reloj = Clock.fixed(Instant.parse("2026-12-01T10:15:30.789Z"), ZoneOffset.UTC);
        return new OpinionService(new OpinionDAO(conexiones), BaseDatosOpinion.PACIENTES, reloj);
    }

    // ---- Auxiliares ----

    private static void assertError(CodigoError codigo, String detalle, Executable operacion) {
        OpinionException e = assertThrows(OpinionException.class, operacion);
        assertEquals(codigo, e.codigo(), "código");
        assertEquals(detalle, e.detalle(), "campo");
    }

    private int contar(String tabla) throws SQLException {
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tabla)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private List<Long> ids(List<PruebaValorable> pruebas) {
        return pruebas.stream().map(PruebaValorable::idPrueba).toList();
    }

    // ---- 2.1 Casos válidos ----

    @Test
    @DisplayName("CP-CU04-01: lista solo las pruebas realizadas del paciente, la más reciente primero")
    void cp01ListarPruebasRealizadas() {
        List<PruebaValorable> pruebas = servicio.listarPruebasValorables(PACIENTE);

        assertEquals(List.of(2L, 1L), ids(pruebas), "sin la 3 (cancelada) ni la 4 (de otro paciente)");
        assertEquals("Ecografía abdominal", pruebas.get(0).tipoPrueba());
        assertEquals(LocalDateTime.of(2026, 11, 15, 10, 30), pruebas.get(0).fechaHoraRealizacion());
        assertFalse(pruebas.get(0).valorada());
        assertFalse(pruebas.get(1).valorada());
    }

    @Test
    @DisplayName("CP-CU04-02: DNI en minúsculas; la prueba con encuesta sale como valorada")
    void cp02ListarMarcaValoradas() {
        servicio.registrarEncuesta(PACIENTE, 1, 5, 4, 3, "");

        List<PruebaValorable> pruebas = servicio.listarPruebasValorables("12345678z");

        assertEquals(List.of(2L, 1L), ids(pruebas));
        assertFalse(pruebas.get(0).valorada(), "la 2 sigue pendiente");
        assertTrue(pruebas.get(1).valorada(), "la 1 ya está valorada");
    }

    @Test
    @DisplayName("CP-CU04-03: paciente activo sin pruebas → lista vacía, sin error (FA-07)")
    void cp03ListarSinPruebas() {
        assertTrue(servicio.listarPruebasValorables(SIN_PRUEBAS).isEmpty());
    }

    @Test
    @DisplayName("CP-CU04-04: con un NIE se listan sus pruebas")
    void cp04ListarConNie() {
        assertEquals(List.of(4L), ids(servicio.listarPruebasValorables(OTRO_PACIENTE)));
    }

    @Test
    @DisplayName("CP-CU04-05: incidencia ATENCION sin prueba, texto recortado y hora del servidor sin fracciones")
    void cp05IncidenciaSinPrueba() throws SQLException {
        IncidenciaPaciente i = servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.ATENCION, null,
                "  Me atendieron tarde  ");

        assertTrue(i.id() > 0);
        assertEquals(CategoriaIncidencia.ATENCION, i.categoria());
        assertNull(i.idPrueba());
        assertEquals("Me atendieron tarde", i.descripcion());
        assertEquals(AHORA, i.fechaHora());
        assertEquals(1, contar("incidencia_paciente"));
    }

    @Test
    @DisplayName("CP-CU04-06: incidencia ADMINISTRATIVA sobre una prueba propia con descripción de 1 carácter")
    void cp06IncidenciaConPruebaUnCaracter() {
        IncidenciaPaciente i = servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.ADMINISTRATIVA, 2L, "x");

        assertEquals(2L, i.idPrueba());
        assertEquals("x", i.descripcion());
    }

    @Test
    @DisplayName("CP-CU04-07: incidencia ESPERA con descripción de 500 caracteres (límite)")
    void cp07Incidencia500() {
        String texto = "a".repeat(500);

        assertEquals(texto, servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.ESPERA, null, texto)
                .descripcion());
    }

    @Test
    @DisplayName("CP-CU04-08: incidencia INSTALACIONES con 500 caracteres y espacios a los lados (no cuentan)")
    void cp08Incidencia500ConEspacios() {
        String texto = "b".repeat(500);

        IncidenciaPaciente i = servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.INSTALACIONES, 1L,
                "   " + texto + "   ");

        assertEquals(texto, i.descripcion());
    }

    @Test
    @DisplayName("CP-CU04-09: paciente sin pruebas puede registrar una incidencia OTRA sobre el servicio (FA-07)")
    void cp09IncidenciaPacienteSinPruebas() {
        IncidenciaPaciente i = servicio.registrarIncidencia(SIN_PRUEBAS, CategoriaIncidencia.OTRA, null, DESCRIPCION);

        assertEquals(CategoriaIncidencia.OTRA, i.categoria());
    }

    @Test
    @DisplayName("CP-CU04-10: encuesta 3,3,3 con comentario; la prueba pasa a valorada")
    void cp10EncuestaNormal() {
        EncuestaSatisfaccion e = servicio.registrarEncuesta(PACIENTE, 2, 3, 3, 3, "  Todo bien  ");

        assertTrue(e.id() > 0);
        assertEquals(2L, e.idPrueba());
        assertEquals(3, e.trato());
        assertEquals(3, e.espera());
        assertEquals(3, e.instalaciones());
        assertEquals("Todo bien", e.comentario());
        assertEquals(AHORA, e.fechaHora());
        assertTrue(servicio.listarPruebasValorables(PACIENTE).get(0).valorada());
    }

    @Test
    @DisplayName("CP-CU04-11: encuesta con valoraciones mínimas (1) y sin comentario → comentario vacío")
    void cp11EncuestaMinimos() {
        EncuestaSatisfaccion e = servicio.registrarEncuesta(PACIENTE, 1, 1, 1, 1, null);

        assertEquals(1, e.trato());
        assertEquals("", e.comentario());
    }

    @Test
    @DisplayName("CP-CU04-12: encuesta con valoraciones máximas (5) y comentario de 500 caracteres")
    void cp12EncuestaMaximos() {
        String comentario = "c".repeat(500);

        EncuestaSatisfaccion e = servicio.registrarEncuesta(PACIENTE, 2, 5, 5, 5, comentario);

        assertEquals(5, e.instalaciones());
        assertEquals(comentario, e.comentario());
    }

    @Test
    @DisplayName("CP-CU04-13: tras reiniciar el servidor los datos siguen (encuesta valorada y no repetible)")
    void cp13Persistencia() throws SQLException {
        servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.ESPERA, 1L, DESCRIPCION);
        servicio.registrarEncuesta(PACIENTE, 1, 4, 4, 4, "");

        IOpinionService reiniciado = nuevoServicio();

        assertTrue(reiniciado.listarPruebasValorables(PACIENTE).get(1).valorada());
        assertError(CodigoError.ENCUESTA_YA_EXISTE, null,
                () -> reiniciado.registrarEncuesta(PACIENTE, 1, 1, 1, 1, ""));
        assertEquals(1, contar("incidencia_paciente"));
        assertEquals(1, contar("encuesta_satisfaccion"));
    }

    // ---- 2.2 Casos inválidos: listar ----

    @Test
    @DisplayName("CP-CU04-14: listar con DNI nulo o vacío → CAMPO_OBLIGATORIO;dni")
    void cp14ListarDniVacio() {
        assertAll(
                () -> assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloOpinion.CAMPO_DNI,
                        () -> servicio.listarPruebasValorables(null)),
                () -> assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloOpinion.CAMPO_DNI,
                        () -> servicio.listarPruebasValorables("")));
    }

    @Test
    @DisplayName("CP-CU04-15: listar con DNI de letra incorrecta → CAMPO_NO_VALIDO;dni")
    void cp15ListarDniMal() {
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloOpinion.CAMPO_DNI,
                () -> servicio.listarPruebasValorables("12345678A"));
    }

    @Test
    @DisplayName("CP-CU04-16: listar de un paciente no registrado → PACIENTE_NO_ENCONTRADO (FA-02)")
    void cp16ListarNoRegistrado() {
        assertError(CodigoError.PACIENTE_NO_ENCONTRADO, null, () -> servicio.listarPruebasValorables(NO_EXISTE));
    }

    @Test
    @DisplayName("CP-CU04-17: listar de un paciente de baja → PACIENTE_DE_BAJA (FA-03)")
    void cp17ListarDeBaja() {
        assertError(CodigoError.PACIENTE_DE_BAJA, null, () -> servicio.listarPruebasValorables(DE_BAJA));
    }

    // ---- 2.2 Casos inválidos: incidencia ----

    @Test
    @DisplayName("CP-CU04-18: incidencia con DNI vacío → CAMPO_OBLIGATORIO;dni y no se guarda nada")
    void cp18IncidenciaDniVacio() throws SQLException {
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloOpinion.CAMPO_DNI,
                () -> servicio.registrarIncidencia("", CategoriaIncidencia.ATENCION, null, DESCRIPCION));
        assertEquals(0, contar("incidencia_paciente"));
    }

    @Test
    @DisplayName("CP-CU04-19: incidencia sin categoría → CAMPO_OBLIGATORIO;categoria")
    void cp19IncidenciaSinCategoria() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloOpinion.CAMPO_CATEGORIA,
                () -> servicio.registrarIncidencia(PACIENTE, null, null, DESCRIPCION));
    }

    @Test
    @DisplayName("CP-CU04-20: descripción nula, vacía o solo espacios → CAMPO_OBLIGATORIO;descripcion")
    void cp20IncidenciaDescripcionVacia() {
        for (String texto : new String[] {null, "", "    "}) {
            assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloOpinion.CAMPO_DESCRIPCION,
                    () -> servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.OTRA, null, texto));
        }
    }

    @Test
    @DisplayName("CP-CU04-21: descripción de 501 caracteres → CAMPO_NO_VALIDO;descripcion")
    void cp21IncidenciaDescripcion501() {
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloOpinion.CAMPO_DESCRIPCION,
                () -> servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.OTRA, null, "d".repeat(501)));
    }

    @Test
    @DisplayName("CP-CU04-22: incidencia sobre una prueba que no existe → PRUEBA_NO_ENCONTRADA y no se guarda")
    void cp22IncidenciaPruebaInexistente() throws SQLException {
        assertError(CodigoError.PRUEBA_NO_ENCONTRADA, null,
                () -> servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.ESPERA, 99L, DESCRIPCION));
        assertEquals(0, contar("incidencia_paciente"));
    }

    @Test
    @DisplayName("CP-CU04-23: incidencia sobre una prueba propia CANCELADA → PRUEBA_NO_ENCONTRADA")
    void cp23IncidenciaPruebaCancelada() {
        assertError(CodigoError.PRUEBA_NO_ENCONTRADA, null,
                () -> servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.ESPERA, 3L, DESCRIPCION));
    }

    @Test
    @DisplayName("CP-CU04-24: incidencia sobre una prueba de otro paciente → el mismo PRUEBA_NO_ENCONTRADA (DEC-102)")
    void cp24IncidenciaPruebaAjena() {
        assertError(CodigoError.PRUEBA_NO_ENCONTRADA, null,
                () -> servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.ESPERA, 4L, DESCRIPCION));
    }

    @Test
    @DisplayName("CP-CU04-25: incidencia de un paciente no registrado → PACIENTE_NO_ENCONTRADO")
    void cp25IncidenciaNoRegistrado() {
        assertError(CodigoError.PACIENTE_NO_ENCONTRADO, null,
                () -> servicio.registrarIncidencia(NO_EXISTE, CategoriaIncidencia.OTRA, null, DESCRIPCION));
    }

    @Test
    @DisplayName("CP-CU04-26: incidencia de un paciente de baja → PACIENTE_DE_BAJA")
    void cp26IncidenciaDeBaja() {
        assertError(CodigoError.PACIENTE_DE_BAJA, null,
                () -> servicio.registrarIncidencia(DE_BAJA, CategoriaIncidencia.OTRA, null, DESCRIPCION));
    }

    @Test
    @DisplayName("CP-CU04-27: paciente no registrado y descripción vacía → gana el error de campo (RN-08)")
    void cp27IncidenciaCampoAntesQuePaciente() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloOpinion.CAMPO_DESCRIPCION,
                () -> servicio.registrarIncidencia(NO_EXISTE, CategoriaIncidencia.OTRA, null, " "));
    }

    @Test
    @DisplayName("CP-CU04-28: prueba ajena y descripción de 501 → gana el error de campo (RN-08)")
    void cp28IncidenciaCampoAntesQuePrueba() {
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloOpinion.CAMPO_DESCRIPCION,
                () -> servicio.registrarIncidencia(PACIENTE, CategoriaIncidencia.OTRA, 4L, "d".repeat(501)));
    }

    // ---- 2.2 Casos inválidos: encuesta ----

    @Test
    @DisplayName("CP-CU04-29: encuesta sin valorar el trato → CAMPO_OBLIGATORIO;trato")
    void cp29EncuestaTratoNulo() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloOpinion.CAMPO_TRATO,
                () -> servicio.registrarEncuesta(PACIENTE, 2, null, 3, 3, ""));
    }

    @Test
    @DisplayName("CP-CU04-30: espera = 0 (mínimo - 1) → CAMPO_NO_VALIDO;espera")
    void cp30EncuestaEsperaCero() {
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloOpinion.CAMPO_ESPERA,
                () -> servicio.registrarEncuesta(PACIENTE, 2, 3, 0, 3, ""));
    }

    @Test
    @DisplayName("CP-CU04-31: instalaciones = 6 (máximo + 1) → CAMPO_NO_VALIDO;instalaciones")
    void cp31EncuestaInstalacionesSeis() {
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloOpinion.CAMPO_INSTALACIONES,
                () -> servicio.registrarEncuesta(PACIENTE, 2, 3, 3, 6, ""));
    }

    @Test
    @DisplayName("CP-CU04-32: comentario de 501 caracteres → CAMPO_NO_VALIDO;comentario")
    void cp32EncuestaComentario501() {
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloOpinion.CAMPO_COMENTARIO,
                () -> servicio.registrarEncuesta(PACIENTE, 2, 3, 3, 3, "c".repeat(501)));
    }

    @Test
    @DisplayName("CP-CU04-33: encuesta de prueba inexistente, cancelada o ajena → PRUEBA_NO_ENCONTRADA y nada guardado")
    void cp33EncuestaPruebaNoPropia() throws SQLException {
        for (long prueba : new long[] {99, 3, 4}) {
            assertError(CodigoError.PRUEBA_NO_ENCONTRADA, null,
                    () -> servicio.registrarEncuesta(PACIENTE, prueba, 3, 3, 3, ""));
        }
        assertEquals(0, contar("encuesta_satisfaccion"));
    }

    @Test
    @DisplayName("CP-CU04-34: segunda encuesta de la misma prueba → ENCUESTA_YA_EXISTE y la primera no cambia (FA-05)")
    void cp34EncuestaRepetida() throws SQLException {
        servicio.registrarEncuesta(PACIENTE, 1, 5, 4, 3, "Primera");

        assertError(CodigoError.ENCUESTA_YA_EXISTE, null,
                () -> servicio.registrarEncuesta(PACIENTE, 1, 1, 1, 1, "Segunda"));

        try (Connection c = conexiones.abrir(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT trato, espera, instalaciones, comentario FROM encuesta_satisfaccion WHERE id_prueba = 1")) {
            assertTrue(rs.next());
            assertEquals(5, rs.getInt(1));
            assertEquals(4, rs.getInt(2));
            assertEquals(3, rs.getInt(3));
            assertEquals("Primera", rs.getString(4));
            assertFalse(rs.next(), "solo hay una encuesta");
        }
    }

    @Test
    @DisplayName("CP-CU04-35: dos envíos a la vez: el segundo INSERT lo frena el UNIQUE → ENCUESTA_YA_EXISTE (FA-06)")
    void cp35EncuestaEnviosSimultaneos() throws SQLException {
        // Las dos peticiones han pasado ya la comprobación de «existeEncuesta» y llegan a guardar.
        dao.guardarEncuesta(PACIENTE, 1, 5, 5, 5, "", AHORA);

        OpinionException e = assertThrows(OpinionException.class,
                () -> dao.guardarEncuesta(PACIENTE, 1, 2, 2, 2, "", AHORA));

        assertEquals(CodigoError.ENCUESTA_YA_EXISTE, e.codigo());
        assertEquals(1, contar("encuesta_satisfaccion"));
    }

    @Test
    @DisplayName("CP-CU04-36: encuesta de paciente no registrado o de baja → PACIENTE_NO_ENCONTRADO / PACIENTE_DE_BAJA")
    void cp36EncuestaPacienteNoValido() {
        assertAll(
                () -> assertError(CodigoError.PACIENTE_NO_ENCONTRADO, null,
                        () -> servicio.registrarEncuesta(NO_EXISTE, 1, 3, 3, 3, "")),
                () -> assertError(CodigoError.PACIENTE_DE_BAJA, null,
                        () -> servicio.registrarEncuesta(DE_BAJA, 1, 3, 3, 3, "")));
    }

    @Test
    @DisplayName("CP-CU04-37: valorar una prueba ajena que ya tiene encuesta → PRUEBA_NO_ENCONTRADA, no ENCUESTA_YA_EXISTE")
    void cp37EncuestaPruebaAjenaValorada() {
        servicio.registrarEncuesta(OTRO_PACIENTE, 4, 4, 4, 4, "");

        assertError(CodigoError.PRUEBA_NO_ENCONTRADA, null,
                () -> servicio.registrarEncuesta(PACIENTE, 4, 3, 3, 3, ""));
    }

    @Test
    @DisplayName("CP-CU04-38: DNI mal escrito y trato = 9 → el primer error es el del DNI (RN-08)")
    void cp38EncuestaDniAntesQueValoraciones() {
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloOpinion.CAMPO_DNI,
                () -> servicio.registrarEncuesta("1234", 2, 9, 3, 3, ""));
        assertNotEquals(0, servicio.listarPruebasValorables(PACIENTE).size());
    }
}

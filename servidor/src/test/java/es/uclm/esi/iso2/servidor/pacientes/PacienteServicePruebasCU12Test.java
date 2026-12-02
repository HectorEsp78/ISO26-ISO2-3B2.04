package es.uclm.esi.iso2.servidor.pacientes;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.CampoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.ValidadorPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Pruebas cruzadas del CU12 (DEC-052, DEC-096) diseñadas con la skill {@code pruebas-cu}:
 * clases de equivalencia, valores límite y combinación Each Use con aislamiento de inválidas.
 *
 * <p>Casos {@code CP-CU12-01} a {@code CP-CU12-11} y {@code CP-CU12-14} a {@code CP-CU12-56}.
 * Cada test usa una base de datos H2 nueva en memoria con el esquema de MySQL (DEC-093) y la
 * fecha de hoy fija en 2026-12-02.</p>
 */
class PacienteServicePruebasCU12Test {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

    private FabricaConexiones conexiones;
    private PacienteDAO dao;
    private ValidadorPaciente validador;
    private PacienteService servicio;
    /** Llamadas a la cancelación de citas, como «dni|motivo». */
    private List<String> cancelaciones;

    @BeforeEach
    void setUp() {
        conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        dao = new PacienteDAO(conexiones);
        validador = new ValidadorPaciente(HOY);
        cancelaciones = new ArrayList<>();
        servicio = new PacienteService(dao, validador, (dni, motivo) -> {
            cancelaciones.add(dni + "|" + motivo);
            return 0;
        });
    }

    @AfterEach
    void tearDown() {
        servicio = null;
        dao = null;
        conexiones = null;
        cancelaciones = null;
    }

    // ------------------------------------------------------------------ datos de prueba

    /** Paciente nominal P0. */
    private static Paciente p0() {
        return new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "611222333", "maria.perez@example.com", "C/ Toledo 3, Ciudad Real",
                EstadoPaciente.ACTIVO);
    }

    /** Segundo paciente nominal P1. */
    private static Paciente p1() {
        return new Paciente("87654321X", "BBBB000000000001", "Juan", "López Ruiz", "1980-03-02",
                Paciente.HOMBRE, "722333444", "", "", EstadoPaciente.ACTIVO);
    }

    /** P0 con un único campo cambiado (aislamiento de la clase inválida). */
    private static Paciente p0Con(CampoPaciente campo, String valor) {
        Paciente p = p0();
        return new Paciente(
                campo == CampoPaciente.DNI ? valor : p.dni(),
                campo == CampoPaciente.TARJETA_SANITARIA ? valor : p.tarjetaSanitaria(),
                campo == CampoPaciente.NOMBRE ? valor : p.nombre(),
                campo == CampoPaciente.APELLIDOS ? valor : p.apellidos(),
                campo == CampoPaciente.FECHA_NACIMIENTO ? valor : p.fechaNacimiento(),
                campo == CampoPaciente.SEXO ? valor : p.sexo(),
                campo == CampoPaciente.TELEFONO ? valor : p.telefono(),
                campo == CampoPaciente.CORREO ? valor : p.correo(),
                campo == CampoPaciente.DIRECCION ? valor : p.direccion(),
                p.estado());
    }

    private static String repetir(char c, int veces) {
        return String.valueOf(c).repeat(veces);
    }

    /** Correo de la longitud indicada: «aaa…@example.com». */
    private static String correoDeLongitud(int longitud) {
        String dominio = "@example.com";
        return repetir('a', longitud - dominio.length()) + dominio;
    }

    private static void assertRechazo(CodigoError codigo, CampoPaciente campo, Runnable operacion) {
        PacienteException e = assertThrows(PacienteException.class, operacion::run);
        assertEquals(codigo, e.codigo());
        assertEquals(campo, e.campo());
    }

    private void assertNoRegistrado(String dni) {
        assertRechazo(CodigoError.PACIENTE_NO_ENCONTRADO, null, () -> servicio.buscar(dni));
    }

    // ============================================================ 2.1 casos válidos (Each Use)

    @Test
    @DisplayName("CP-CU12-01: Alta de P0 con datos nominales: queda activo y se encuentra por su DNI (CA-01)")
    void cp01AltaNominal() {
        Paciente guardado = servicio.alta(p0());

        assertEquals(EstadoPaciente.ACTIVO, guardado.estado());
        assertEquals(p0(), servicio.buscar("12345678Z"));
    }

    @Test
    @DisplayName("CP-CU12-02: Alta con NIE X, tarjeta en minúsculas, guion y apóstrofo, opcionales vacíos y estado BAJA")
    void cp02AltaNieXOpcionalesVacios() {
        Paciente entrada = new Paciente("X1234567L", "abcd123456789012", "Ana-Belén D'Ors", "B", "",
                Paciente.HOMBRE, "722333444", "", "", EstadoPaciente.BAJA);

        servicio.alta(entrada);

        Paciente guardado = servicio.buscar("X1234567L");
        assertEquals(EstadoPaciente.ACTIVO, guardado.estado());
        assertEquals("ABCD123456789012", guardado.tarjetaSanitaria());
        assertEquals("Ana-Belén D'Ors", guardado.nombre());
        assertEquals("", guardado.fechaNacimiento());
    }

    @Test
    @DisplayName("CP-CU12-03: Alta con NIE Z y valores límite válidos (1 y 100 car., 1900-01-01, correo 100, dirección 200)")
    void cp03AltaLimitesValidos() {
        Paciente entrada = new Paciente("Z1234567R", "CCCC000000000003", "A", repetir('b', 100), "1900-01-01",
                "", "833444555", correoDeLongitud(100), repetir('x', 200), EstadoPaciente.ACTIVO);

        servicio.alta(entrada);

        Paciente guardado = servicio.buscar("Z1234567R");
        assertEquals(EstadoPaciente.ACTIVO, guardado.estado());
        assertEquals(100, guardado.apellidos().length());
        assertEquals(100, guardado.correo().length());
        assertEquals(200, guardado.direccion().length());
        assertEquals("1900-01-01", guardado.fechaNacimiento());
    }

    @Test
    @DisplayName("CP-CU12-04: Alta con DNI en minúsculas y espacios, nombre de 50 car., fecha de hoy y sexo en minúsculas")
    void cp04AltaNormalizaYLimiteSuperior() {
        Paciente entrada = new Paciente(" 87654321x ", "DDDD000000000004", repetir('c', 50), "Pérez Gómez",
                "2026-12-02", "hombre", "944555666", "maria.perez@example.com", "C/ Toledo 3, Ciudad Real",
                EstadoPaciente.ACTIVO);

        Paciente guardado = servicio.alta(entrada);

        assertEquals("87654321X", guardado.dni());
        assertEquals(Paciente.HOMBRE, guardado.sexo());
        Paciente encontrado = servicio.buscar("87654321X");
        assertEquals(50, encontrado.nombre().length());
        assertEquals("2026-12-02", encontrado.fechaNacimiento());
    }

    @Test
    @DisplayName("CP-CU12-05: Buscar un paciente registrado y activo devuelve sus datos")
    void cp05BuscarActivo() {
        servicio.alta(p0());

        Paciente encontrado = servicio.buscar("12345678Z");

        assertEquals(p0(), encontrado);
        assertEquals(EstadoPaciente.ACTIVO, encontrado.estado());
    }

    @Test
    @DisplayName("CP-CU12-06: Buscar con el DNI en minúsculas y espacios encuentra a un paciente de baja")
    void cp06BuscarDeBajaNormalizado() {
        servicio.alta(p0());
        servicio.baja("12345678Z");

        Paciente encontrado = servicio.buscar("  12345678z ");

        assertEquals("12345678Z", encontrado.dni());
        assertEquals(EstadoPaciente.BAJA, encontrado.estado());
    }

    @Test
    @DisplayName("CP-CU12-07: Modificar teléfono y dirección guarda los cambios, mantiene DNI y tarjeta y sigue activo")
    void cp07ModificarValido() {
        servicio.alta(p0());
        Paciente p = p0();
        Paciente cambios = new Paciente("12345678z", p.tarjetaSanitaria(), p.nombre(), p.apellidos(),
                p.fechaNacimiento(), p.sexo(), "699888777", p.correo(), "C/ Alarcos 1", EstadoPaciente.BAJA);

        servicio.modificar(cambios);

        Paciente guardado = servicio.buscar("12345678Z");
        assertEquals("699888777", guardado.telefono());
        assertEquals("C/ Alarcos 1", guardado.direccion());
        assertEquals("CMCM000000000004", guardado.tarjetaSanitaria());
        assertEquals(EstadoPaciente.ACTIVO, guardado.estado());
    }

    @Test
    @DisplayName("CP-CU12-08: La baja es lógica: el paciente pasa a BAJA y se sigue encontrando (RN-02)")
    void cp08BajaLogica() {
        servicio.alta(p0());

        Paciente resultado = servicio.baja("12345678Z");

        assertEquals(EstadoPaciente.BAJA, resultado.estado());
        assertEquals(EstadoPaciente.BAJA, servicio.buscar("12345678Z").estado());
        assertEquals(1, cancelaciones.size());
    }

    @Test
    @DisplayName("CP-CU12-09: La baja de un paciente con citas pide cancelarlas con «Baja del paciente» (RN-04, FA-07)")
    void cp09BajaConCitasPendientes() {
        List<String> llamadas = new ArrayList<>();
        PacienteService conCitas = new PacienteService(dao, validador, (dni, motivo) -> {
            llamadas.add(dni + "|" + motivo);
            return 2;
        });
        conCitas.alta(p0());

        conCitas.baja("12345678Z");

        assertEquals(List.of("12345678Z|Baja del paciente"), llamadas);
        assertEquals(EstadoPaciente.BAJA, conCitas.buscar("12345678Z").estado());
    }

    @Test
    @DisplayName("CP-CU12-10: Comprobar devuelve ACTIVO o BAJA según el estado del paciente")
    void cp10Comprobar() {
        servicio.alta(p0());
        servicio.alta(p1());
        servicio.baja("87654321X");

        assertEquals(EstadoPaciente.ACTIVO, servicio.comprobar("12345678Z"));
        assertEquals(EstadoPaciente.BAJA, servicio.comprobar("87654321X"));
    }

    @Test
    @DisplayName("CP-CU12-11: Los datos se conservan al crear un servicio nuevo sobre la misma BD (CA-08)")
    void cp11Persistencia() {
        servicio.alta(p0());

        PacienteService reiniciado = new PacienteService(new PacienteDAO(conexiones), validador,
                CancelacionCitas.NINGUNA);

        assertEquals(p0(), reiniciado.buscar("12345678Z"));
    }

    // ============================================== 2.2 casos inválidos del alta (aislados)

    static Stream<Arguments> altaConUnCampoNoValido() {
        return Stream.of(
                Arguments.of("CP-CU12-14", "DNI vacío", CampoPaciente.DNI, "", CodigoError.CAMPO_OBLIGATORIO),
                Arguments.of("CP-CU12-15", "DNI con letra incorrecta", CampoPaciente.DNI, "12345678A",
                        CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-16", "NIE con letra inicial W", CampoPaciente.DNI, "W1234567L",
                        CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-17", "DNI de 7 dígitos", CampoPaciente.DNI, "1234567Z",
                        CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-18", "DNI de 9 dígitos", CampoPaciente.DNI, "123456789Z",
                        CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-19", "tarjeta vacía", CampoPaciente.TARJETA_SANITARIA, "",
                        CodigoError.CAMPO_OBLIGATORIO),
                Arguments.of("CP-CU12-20", "tarjeta con guion", CampoPaciente.TARJETA_SANITARIA,
                        "CMCM-00000000004", CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-21", "tarjeta de 15 caracteres", CampoPaciente.TARJETA_SANITARIA,
                        "CMCM00000000004", CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-22", "tarjeta de 17 caracteres", CampoPaciente.TARJETA_SANITARIA,
                        "CMCM0000000000004", CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-23", "nombre solo con espacios", CampoPaciente.NOMBRE, "   ",
                        CodigoError.CAMPO_OBLIGATORIO),
                Arguments.of("CP-CU12-24", "nombre con dígitos", CampoPaciente.NOMBRE, "Mar1a",
                        CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-25", "nombre solo con símbolos", CampoPaciente.NOMBRE, "-'",
                        CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-26", "nombre de 51 caracteres", CampoPaciente.NOMBRE, repetir('a', 51),
                        CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-27", "apellidos vacíos", CampoPaciente.APELLIDOS, "",
                        CodigoError.CAMPO_OBLIGATORIO),
                Arguments.of("CP-CU12-28", "apellidos de 101 caracteres", CampoPaciente.APELLIDOS,
                        repetir('a', 101), CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-29", "fecha en formato dd/mm/aaaa", CampoPaciente.FECHA_NACIMIENTO,
                        "15/07/1992", CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-30", "fecha 1899-12-31", CampoPaciente.FECHA_NACIMIENTO, "1899-12-31",
                        CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-31", "fecha de mañana", CampoPaciente.FECHA_NACIMIENTO, "2026-12-03",
                        CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-32", "sexo fuera de la lista", CampoPaciente.SEXO, "OTRO",
                        CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-33", "teléfono vacío", CampoPaciente.TELEFONO, "",
                        CodigoError.CAMPO_OBLIGATORIO),
                Arguments.of("CP-CU12-34", "teléfono que empieza por 5", CampoPaciente.TELEFONO, "511222333",
                        CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-35", "teléfono de 8 dígitos", CampoPaciente.TELEFONO, "61122233",
                        CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-36", "teléfono de 10 dígitos", CampoPaciente.TELEFONO, "6112223334",
                        CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-37", "correo sin arroba", CampoPaciente.CORREO, "maria.example.com",
                        CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-38", "correo de 101 caracteres", CampoPaciente.CORREO,
                        correoDeLongitud(101), CodigoError.CAMPO_NO_VALIDO),
                Arguments.of("CP-CU12-39", "dirección de 201 caracteres", CampoPaciente.DIRECCION,
                        repetir('x', 201), CodigoError.CAMPO_NO_VALIDO));
    }

    @ParameterizedTest(name = "{0}: alta con {1} → {4} ({2}) y no se guarda")
    @MethodSource("altaConUnCampoNoValido")
    @DisplayName("CP-CU12-14..39: Alta con un solo campo no válido (FA-01, FA-02, CA-02, CA-03)")
    void cp14a39AltaConUnCampoNoValido(String idCaso, String descripcion, CampoPaciente campo, String valor,
            CodigoError esperado) {
        assertRechazo(esperado, campo, () -> servicio.alta(p0Con(campo, valor)));

        if (campo != CampoPaciente.DNI) {
            assertNoRegistrado("12345678Z");
        }
    }

    @Test
    @DisplayName("CP-CU12-40: Alta con el DNI de un paciente activo: DNI_DUPLICADO y el existente no cambia (RN-01, CA-04)")
    void cp40AltaDniDuplicado() {
        servicio.alta(p0());

        assertRechazo(CodigoError.DNI_DUPLICADO, null,
                () -> servicio.alta(p0Con(CampoPaciente.TARJETA_SANITARIA, "ZZZZ000000000009")));

        assertEquals(p0(), servicio.buscar("12345678Z"));
    }

    @Test
    @DisplayName("CP-CU12-41: Alta con el DNI de un paciente dado de baja: DNI_DUPLICADO (RN-01)")
    void cp41AltaDniDeUnPacienteDeBaja() {
        servicio.alta(p0());
        servicio.baja("12345678Z");

        assertRechazo(CodigoError.DNI_DUPLICADO, null,
                () -> servicio.alta(p0Con(CampoPaciente.TARJETA_SANITARIA, "ZZZZ000000000009")));

        assertEquals(EstadoPaciente.BAJA, servicio.buscar("12345678Z").estado());
    }

    @Test
    @DisplayName("CP-CU12-42: Alta con la tarjeta sanitaria de otro paciente: TARJETA_DUPLICADA y no se guarda")
    void cp42AltaTarjetaDuplicada() {
        Paciente otro = p1();
        servicio.alta(new Paciente(otro.dni(), "CMCM000000000004", otro.nombre(), otro.apellidos(),
                otro.fechaNacimiento(), otro.sexo(), otro.telefono(), otro.correo(), otro.direccion(),
                EstadoPaciente.ACTIVO));

        assertRechazo(CodigoError.TARJETA_DUPLICADA, null, () -> servicio.alta(p0()));

        assertNoRegistrado("12345678Z");
    }

    // ================================================================ buscar (inválidos)

    @Test
    @DisplayName("CP-CU12-43: Buscar con el DNI vacío: CAMPO_OBLIGATORIO (dni)")
    void cp43BuscarDniVacio() {
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, CampoPaciente.DNI, () -> servicio.buscar(""));
    }

    @Test
    @DisplayName("CP-CU12-44: Buscar con un DNI con letra incorrecta: CAMPO_NO_VALIDO (dni)")
    void cp44BuscarDniNoValido() {
        assertRechazo(CodigoError.CAMPO_NO_VALIDO, CampoPaciente.DNI, () -> servicio.buscar("12345678A"));
    }

    @Test
    @DisplayName("CP-CU12-45: Buscar un DNI no registrado: PACIENTE_NO_ENCONTRADO (FA-04, CA-05)")
    void cp45BuscarNoRegistrado() {
        assertNoRegistrado("12345678Z");
    }

    // ============================================================= modificar (inválidos)

    @Test
    @DisplayName("CP-CU12-46: Modificar dejando el nombre vacío: CAMPO_OBLIGATORIO y no se guarda (FA-05, CA-06)")
    void cp46ModificarNombreVacio() {
        servicio.alta(p0());

        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, CampoPaciente.NOMBRE,
                () -> servicio.modificar(p0Con(CampoPaciente.NOMBRE, "")));

        assertEquals(p0(), servicio.buscar("12345678Z"));
    }

    @Test
    @DisplayName("CP-CU12-47: Modificar con un teléfono de 8 dígitos: CAMPO_NO_VALIDO y no se guarda (FA-05, CA-06)")
    void cp47ModificarTelefonoNoValido() {
        servicio.alta(p0());

        assertRechazo(CodigoError.CAMPO_NO_VALIDO, CampoPaciente.TELEFONO,
                () -> servicio.modificar(p0Con(CampoPaciente.TELEFONO, "61122233")));

        assertEquals(p0(), servicio.buscar("12345678Z"));
    }

    @Test
    @DisplayName("CP-CU12-48: Modificar poniendo la tarjeta de otro paciente: TARJETA_DUPLICADA y no se guarda")
    void cp48ModificarTarjetaDeOtro() {
        servicio.alta(p0());
        servicio.alta(p1());

        assertRechazo(CodigoError.TARJETA_DUPLICADA, null,
                () -> servicio.modificar(p0Con(CampoPaciente.TARJETA_SANITARIA, p1().tarjetaSanitaria())));

        assertEquals(p0(), servicio.buscar("12345678Z"));
    }

    @Test
    @DisplayName("CP-CU12-49: Modificar con el DNI vacío: CAMPO_OBLIGATORIO (dni)")
    void cp49ModificarDniVacio() {
        servicio.alta(p0());

        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, CampoPaciente.DNI,
                () -> servicio.modificar(p0Con(CampoPaciente.DNI, "")));
    }

    @Test
    @DisplayName("CP-CU12-50: Modificar un paciente no registrado: PACIENTE_NO_ENCONTRADO")
    void cp50ModificarNoRegistrado() {
        assertRechazo(CodigoError.PACIENTE_NO_ENCONTRADO, null, () -> servicio.modificar(p0()));
    }

    @Test
    @DisplayName("CP-CU12-51: Modificar un paciente de baja: PACIENTE_DE_BAJA y no se guarda (CA-07, DEC-041)")
    void cp51ModificarPacienteDeBaja() {
        servicio.alta(p0());
        servicio.baja("12345678Z");

        assertRechazo(CodigoError.PACIENTE_DE_BAJA, null,
                () -> servicio.modificar(p0Con(CampoPaciente.TELEFONO, "699888777")));

        Paciente guardado = servicio.buscar("12345678Z");
        assertEquals("611222333", guardado.telefono());
        assertEquals(EstadoPaciente.BAJA, guardado.estado());
    }

    // ================================================================== baja (inválidos)

    @Test
    @DisplayName("CP-CU12-52: Baja con un DNI con letra incorrecta: CAMPO_NO_VALIDO y no se cancelan citas")
    void cp52BajaDniNoValido() {
        servicio.alta(p0());

        assertRechazo(CodigoError.CAMPO_NO_VALIDO, CampoPaciente.DNI, () -> servicio.baja("12345678A"));

        assertTrue(cancelaciones.isEmpty());
        assertEquals(EstadoPaciente.ACTIVO, servicio.buscar("12345678Z").estado());
    }

    @Test
    @DisplayName("CP-CU12-53: Baja de un paciente ya de baja: PACIENTE_DE_BAJA y no se cancelan citas (CA-07)")
    void cp53BajaDosVeces() {
        servicio.alta(p0());
        servicio.baja("12345678Z");
        cancelaciones.clear();

        assertRechazo(CodigoError.PACIENTE_DE_BAJA, null, () -> servicio.baja("12345678Z"));

        assertTrue(cancelaciones.isEmpty());
    }

    @Test
    @DisplayName("CP-CU12-54: Baja de un DNI no registrado: PACIENTE_NO_ENCONTRADO y no se cancelan citas")
    void cp54BajaNoRegistrado() {
        assertRechazo(CodigoError.PACIENTE_NO_ENCONTRADO, null, () -> servicio.baja("12345678Z"));

        assertTrue(cancelaciones.isEmpty());
    }

    @Test
    @DisplayName("CP-CU12-55: Si falla la cancelación de citas, se propaga el error y el paciente sigue activo (DEC-048)")
    void cp55BajaFallaLaCancelacion() {
        PacienteService conFallo = new PacienteService(dao, validador, (dni, motivo) -> {
            throw new IllegalStateException("fallo al cancelar las citas");
        });
        conFallo.alta(p0());

        assertThrows(IllegalStateException.class, () -> conFallo.baja("12345678Z"));

        assertEquals(EstadoPaciente.ACTIVO, conFallo.buscar("12345678Z").estado());
    }

    @Test
    @DisplayName("CP-CU12-56: Comprobar un DNI no registrado: PACIENTE_NO_ENCONTRADO")
    void cp56ComprobarNoRegistrado() {
        assertRechazo(CodigoError.PACIENTE_NO_ENCONTRADO, null, () -> servicio.comprobar("12345678Z"));
    }
}

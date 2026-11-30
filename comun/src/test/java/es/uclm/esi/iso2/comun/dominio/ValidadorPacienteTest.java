package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

/**
 * Casos VP-01 a VP-30 del plan de pruebas del CU12 (docs/pruebas/CU12).
 * Clases de equivalencia y valores límite del apartado 8 de la especificación y de DEC-055.
 */
class ValidadorPacienteTest {

    /** Hoy, fijo para las pruebas: 30/11/2026. */
    private static final Clock HOY = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC);

    private ValidadorPaciente validador;

    @BeforeEach
    void setUp() {
        validador = new ValidadorPaciente(HOY);
    }

    @AfterEach
    void tearDown() {
        validador = null;
    }

    // ------------------------------------------------------------------ datos de prueba

    /** Paciente base P0: todos los campos válidos. */
    private static Paciente p0() {
        return new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "611222333", "maria.perez@example.com", "C/ Toledo 3, Ciudad Real",
                EstadoPaciente.ACTIVO);
    }

    /** P0 con un único campo cambiado (criterio each use). */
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

    /** Lista con el único error esperado. */
    private static List<ErrorValidacion> error(CampoPaciente campo, CodigoError codigo) {
        return List.of(new ErrorValidacion(campo, codigo));
    }

    // ------------------------------------------------------------------ paciente completo

    @Test
    @DisplayName("VP-01 · Un paciente con todos los datos válidos no tiene errores")
    void pacienteValidoNoTieneErrores() {
        // Preparar
        Paciente p = p0();
        // Ejecutar
        List<ErrorValidacion> errores = validador.validar(p);
        // Comprobar
        assertTrue(errores.isEmpty(), "Errores inesperados: " + errores);
    }

    @Test
    @DisplayName("VP-02 · Los campos opcionales vacíos no son un error")
    void opcionalesVaciosSonValidos() {
        // Preparar
        Paciente p = new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "", "",
                "611222333", "", "", EstadoPaciente.ACTIVO);
        // Ejecutar
        List<ErrorValidacion> errores = validador.validar(p);
        // Comprobar
        assertTrue(errores.isEmpty(), "Errores inesperados: " + errores);
    }

    // ------------------------------------------------------------------ DNI / NIE

    @Test
    @DisplayName("VP-03 · DNI válidos, incluidos los números mínimo y máximo")
    void dniValidos() {
        // Preparar, ejecutar y comprobar
        assertAll(
                () -> assertEquals(Optional.empty(), validador.validarDni("12345678Z")),
                () -> assertEquals(Optional.empty(), validador.validarDni("00000000T")),
                () -> assertEquals(Optional.empty(), validador.validarDni("99999999R")));
    }

    @Test
    @DisplayName("VP-04 · NIE válidos con X, Y y Z")
    void nieValidos() {
        // Preparar, ejecutar y comprobar
        assertAll(
                () -> assertEquals(Optional.empty(), validador.validarDni("X1234567L")),
                () -> assertEquals(Optional.empty(), validador.validarDni("Y1234567X")),
                () -> assertEquals(Optional.empty(), validador.validarDni("Z1234567R")));
    }

    @Test
    @DisplayName("VP-05 · El DNI en minúsculas y con espacios se normaliza y es válido")
    void dniEnMinusculasYConEspaciosEsValido() {
        // Preparar
        String dni = " 12345678z ";
        // Ejecutar
        Optional<ErrorValidacion> error = validador.validarDni(dni);
        List<ErrorValidacion> errores = validador.validar(p0Con(CampoPaciente.DNI, dni));
        // Comprobar
        assertAll(
                () -> assertEquals(Optional.empty(), error),
                () -> assertTrue(errores.isEmpty()));
    }

    @Test
    @DisplayName("VP-06 · DNI vacío o solo con espacios: campo obligatorio")
    void dniVacioEsObligatorio() {
        // Preparar
        Optional<ErrorValidacion> esperado =
                Optional.of(new ErrorValidacion(CampoPaciente.DNI, CodigoError.CAMPO_OBLIGATORIO));
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(esperado, validador.validarDni("")),
                () -> assertEquals(esperado, validador.validarDni("   ")));
    }

    @Test
    @DisplayName("VP-07 · DNI con la letra de control incorrecta: no válido")
    void dniConLetraIncorrecta() {
        // Ejecutar
        Optional<ErrorValidacion> error = validador.validarDni("12345678A");
        // Comprobar
        assertEquals(Optional.of(new ErrorValidacion(CampoPaciente.DNI, CodigoError.CAMPO_NO_VALIDO)), error);
    }

    @Test
    @DisplayName("VP-08 · DNI de 8 y de 10 caracteres: no válido")
    void dniConLongitudIncorrecta() {
        // Preparar
        Optional<ErrorValidacion> esperado =
                Optional.of(new ErrorValidacion(CampoPaciente.DNI, CodigoError.CAMPO_NO_VALIDO));
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(esperado, validador.validarDni("1234567Z")),
                () -> assertEquals(esperado, validador.validarDni("123456789Z")));
    }

    @Test
    @DisplayName("VP-09 · NIE con prefijo distinto de X/Y/Z o con letra incorrecta: no válido")
    void nieNoValidos() {
        // Preparar
        Optional<ErrorValidacion> esperado =
                Optional.of(new ErrorValidacion(CampoPaciente.DNI, CodigoError.CAMPO_NO_VALIDO));
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(esperado, validador.validarDni("W1234567L")),
                () -> assertEquals(esperado, validador.validarDni("X1234567A")));
    }

    @Test
    @DisplayName("VP-10 · DNI escrito con puntos y guion: no válido")
    void dniConPuntosYGuion() {
        // Ejecutar
        Optional<ErrorValidacion> error = validador.validarDni("12.345.678-Z");
        // Comprobar
        assertEquals(Optional.of(new ErrorValidacion(CampoPaciente.DNI, CodigoError.CAMPO_NO_VALIDO)), error);
    }

    // ------------------------------------------------------------------ tarjeta sanitaria

    @Test
    @DisplayName("VP-11 · Tarjeta sanitaria vacía: campo obligatorio")
    void tarjetaVaciaEsObligatoria() {
        // Ejecutar
        List<ErrorValidacion> errores = validador.validar(p0Con(CampoPaciente.TARJETA_SANITARIA, ""));
        // Comprobar
        assertEquals(error(CampoPaciente.TARJETA_SANITARIA, CodigoError.CAMPO_OBLIGATORIO), errores);
    }

    @Test
    @DisplayName("VP-12 · Tarjeta sanitaria de 15, 16 y 17 caracteres")
    void tarjetaValoresLimite() {
        // Preparar
        List<ErrorValidacion> noValida = error(CampoPaciente.TARJETA_SANITARIA, CodigoError.CAMPO_NO_VALIDO);
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(noValida, validador.validar(p0Con(CampoPaciente.TARJETA_SANITARIA, "CMCM00000000000"))),
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.TARJETA_SANITARIA, "CMCM000000000004"))),
                () -> assertEquals(noValida, validador.validar(p0Con(CampoPaciente.TARJETA_SANITARIA, "CMCM0000000000040"))));
    }

    @Test
    @DisplayName("VP-13 · Tarjeta sanitaria en minúsculas: se normaliza y es válida")
    void tarjetaEnMinusculasEsValida() {
        // Ejecutar
        List<ErrorValidacion> errores = validador.validar(p0Con(CampoPaciente.TARJETA_SANITARIA, "cmcm000000000004"));
        // Comprobar
        assertEquals(List.of(), errores);
    }

    @Test
    @DisplayName("VP-14 · Tarjeta sanitaria con un guion o un espacio interno: no válida")
    void tarjetaConSimbolos() {
        // Preparar
        List<ErrorValidacion> noValida = error(CampoPaciente.TARJETA_SANITARIA, CodigoError.CAMPO_NO_VALIDO);
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(noValida, validador.validar(p0Con(CampoPaciente.TARJETA_SANITARIA, "CMCM-00000000004"))),
                () -> assertEquals(noValida, validador.validar(p0Con(CampoPaciente.TARJETA_SANITARIA, "CMCM 00000000004"))));
    }

    // ------------------------------------------------------------------ nombre y apellidos

    @Test
    @DisplayName("VP-15 · Nombre vacío, de 1, de 50 y de 51 caracteres")
    void nombreValoresLimite() {
        // Preparar, ejecutar y comprobar
        assertAll(
                () -> assertEquals(error(CampoPaciente.NOMBRE, CodigoError.CAMPO_OBLIGATORIO),
                        validador.validar(p0Con(CampoPaciente.NOMBRE, ""))),
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.NOMBRE, "A"))),
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.NOMBRE, "a".repeat(50)))),
                () -> assertEquals(error(CampoPaciente.NOMBRE, CodigoError.CAMPO_NO_VALIDO),
                        validador.validar(p0Con(CampoPaciente.NOMBRE, "a".repeat(51)))));
    }

    @Test
    @DisplayName("VP-16 · Nombres con guion, apóstrofo, tildes y ñ son válidos")
    void nombresConCaracteresPermitidos() {
        // Preparar, ejecutar y comprobar
        assertAll(
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.NOMBRE, "José-María"))),
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.NOMBRE, "D'Angelo"))),
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.NOMBRE, "Ñuño"))));
    }

    @Test
    @DisplayName("VP-17 · Nombres con dígitos, otros símbolos o sin letras: no válidos")
    void nombresConCaracteresNoPermitidos() {
        // Preparar
        List<ErrorValidacion> noValido = error(CampoPaciente.NOMBRE, CodigoError.CAMPO_NO_VALIDO);
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(noValido, validador.validar(p0Con(CampoPaciente.NOMBRE, "Ana2"))),
                () -> assertEquals(noValido, validador.validar(p0Con(CampoPaciente.NOMBRE, "Ana_"))),
                () -> assertEquals(noValido, validador.validar(p0Con(CampoPaciente.NOMBRE, "---"))));
    }

    @Test
    @DisplayName("VP-18 · Apellidos vacíos, de 100 y de 101 caracteres")
    void apellidosValoresLimite() {
        // Preparar, ejecutar y comprobar
        assertAll(
                () -> assertEquals(error(CampoPaciente.APELLIDOS, CodigoError.CAMPO_OBLIGATORIO),
                        validador.validar(p0Con(CampoPaciente.APELLIDOS, ""))),
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.APELLIDOS, "a".repeat(100)))),
                () -> assertEquals(error(CampoPaciente.APELLIDOS, CodigoError.CAMPO_NO_VALIDO),
                        validador.validar(p0Con(CampoPaciente.APELLIDOS, "a".repeat(101)))));
    }

    // ------------------------------------------------------------------ fecha de nacimiento

    @Test
    @DisplayName("VP-19 · Fecha de nacimiento 31/12/1899 y 01/01/1900")
    void fechaLimiteInferior() {
        // Preparar, ejecutar y comprobar
        assertAll(
                () -> assertEquals(error(CampoPaciente.FECHA_NACIMIENTO, CodigoError.CAMPO_NO_VALIDO),
                        validador.validar(p0Con(CampoPaciente.FECHA_NACIMIENTO, "1899-12-31"))),
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.FECHA_NACIMIENTO, "1900-01-01"))));
    }

    @Test
    @DisplayName("VP-20 · Fecha de nacimiento hoy (30/11/2026) y mañana")
    void fechaLimiteSuperior() {
        // Preparar, ejecutar y comprobar
        assertAll(
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.FECHA_NACIMIENTO, "2026-11-30"))),
                () -> assertEquals(error(CampoPaciente.FECHA_NACIMIENTO, CodigoError.CAMPO_NO_VALIDO),
                        validador.validar(p0Con(CampoPaciente.FECHA_NACIMIENTO, "2026-12-01"))));
    }

    @Test
    @DisplayName("VP-21 · 29 de febrero bisiesto y no bisiesto, y fecha en formato dd/mm/aaaa")
    void fechasInexistentesYOtroFormato() {
        // Preparar
        List<ErrorValidacion> noValida = error(CampoPaciente.FECHA_NACIMIENTO, CodigoError.CAMPO_NO_VALIDO);
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.FECHA_NACIMIENTO, "2000-02-29"))),
                () -> assertEquals(noValida, validador.validar(p0Con(CampoPaciente.FECHA_NACIMIENTO, "2001-02-29"))),
                () -> assertEquals(noValida, validador.validar(p0Con(CampoPaciente.FECHA_NACIMIENTO, "15/07/1992"))));
    }

    // ------------------------------------------------------------------ sexo

    @Test
    @DisplayName("VP-22 · Sexo en minúsculas, HOMBRE y un valor no permitido")
    void sexo() {
        // Preparar, ejecutar y comprobar
        assertAll(
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.SEXO, "mujer"))),
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.SEXO, Paciente.HOMBRE))),
                () -> assertEquals(error(CampoPaciente.SEXO, CodigoError.CAMPO_NO_VALIDO),
                        validador.validar(p0Con(CampoPaciente.SEXO, "OTRO"))));
    }

    // ------------------------------------------------------------------ teléfono

    @Test
    @DisplayName("VP-23 · Teléfono vacío: campo obligatorio")
    void telefonoVacioEsObligatorio() {
        // Ejecutar
        List<ErrorValidacion> errores = validador.validar(p0Con(CampoPaciente.TELEFONO, ""));
        // Comprobar
        assertEquals(error(CampoPaciente.TELEFONO, CodigoError.CAMPO_OBLIGATORIO), errores);
    }

    @Test
    @DisplayName("VP-24 · Teléfono que empieza por 5, 6, 9 y 0")
    void telefonoPrimerDigito() {
        // Preparar
        List<ErrorValidacion> noValido = error(CampoPaciente.TELEFONO, CodigoError.CAMPO_NO_VALIDO);
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(noValido, validador.validar(p0Con(CampoPaciente.TELEFONO, "511222333"))),
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.TELEFONO, "611222333"))),
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.TELEFONO, "911222333"))),
                () -> assertEquals(noValido, validador.validar(p0Con(CampoPaciente.TELEFONO, "011222333"))));
    }

    @Test
    @DisplayName("VP-25 · Teléfono de 8 y de 10 dígitos: no válido")
    void telefonoLongitud() {
        // Preparar
        List<ErrorValidacion> noValido = error(CampoPaciente.TELEFONO, CodigoError.CAMPO_NO_VALIDO);
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(noValido, validador.validar(p0Con(CampoPaciente.TELEFONO, "61122233"))),
                () -> assertEquals(noValido, validador.validar(p0Con(CampoPaciente.TELEFONO, "6112223334"))));
    }

    @Test
    @DisplayName("VP-26 · Teléfono con espacios internos o con prefijo +34: no válido")
    void telefonoConEspaciosOPrefijo() {
        // Preparar
        List<ErrorValidacion> noValido = error(CampoPaciente.TELEFONO, CodigoError.CAMPO_NO_VALIDO);
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(noValido, validador.validar(p0Con(CampoPaciente.TELEFONO, "611 222 333"))),
                () -> assertEquals(noValido, validador.validar(p0Con(CampoPaciente.TELEFONO, "+34611222333"))));
    }

    // ------------------------------------------------------------------ correo y dirección

    @Test
    @DisplayName("VP-27 · Correo de 100 y de 101 caracteres")
    void correoLongitud() {
        // Preparar
        String correo100 = "a".repeat(88) + "@example.com";
        String correo101 = "a".repeat(89) + "@example.com";
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(100, correo100.length()),
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.CORREO, correo100))),
                () -> assertEquals(error(CampoPaciente.CORREO, CodigoError.CAMPO_NO_VALIDO),
                        validador.validar(p0Con(CampoPaciente.CORREO, correo101))));
    }

    @Test
    @DisplayName("VP-28 · Correo sin @, sin extensión, con extensión de 1 letra y de 2 letras")
    void correoFormato() {
        // Preparar
        List<ErrorValidacion> noValido = error(CampoPaciente.CORREO, CodigoError.CAMPO_NO_VALIDO);
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(noValido, validador.validar(p0Con(CampoPaciente.CORREO, "maria.example.com"))),
                () -> assertEquals(noValido, validador.validar(p0Con(CampoPaciente.CORREO, "a@b"))),
                () -> assertEquals(noValido, validador.validar(p0Con(CampoPaciente.CORREO, "a@b.c"))),
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.CORREO, "a@b.co"))));
    }

    @Test
    @DisplayName("VP-29 · Dirección de 200 y de 201 caracteres")
    void direccionLongitud() {
        // Preparar, ejecutar y comprobar
        assertAll(
                () -> assertEquals(List.of(), validador.validar(p0Con(CampoPaciente.DIRECCION, "a".repeat(200)))),
                () -> assertEquals(error(CampoPaciente.DIRECCION, CodigoError.CAMPO_NO_VALIDO),
                        validador.validar(p0Con(CampoPaciente.DIRECCION, "a".repeat(201)))));
    }

    // ------------------------------------------------------------------ varios errores

    @Test
    @DisplayName("VP-30 · Con varios errores se devuelven todos en orden y el primero es el del DNI")
    void variosErroresEnOrden() {
        // Preparar
        Paciente p = new Paciente("12345678A", "CMCM000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "123", "sin-arroba", "", EstadoPaciente.ACTIVO);
        // Ejecutar
        List<ErrorValidacion> errores = validador.validar(p);
        Optional<ErrorValidacion> primero = validador.primerError(p);
        // Comprobar
        assertAll(
                () -> assertEquals(List.of(
                        new ErrorValidacion(CampoPaciente.DNI, CodigoError.CAMPO_NO_VALIDO),
                        new ErrorValidacion(CampoPaciente.TELEFONO, CodigoError.CAMPO_NO_VALIDO),
                        new ErrorValidacion(CampoPaciente.CORREO, CodigoError.CAMPO_NO_VALIDO)), errores),
                () -> assertEquals(Optional.of(new ErrorValidacion(CampoPaciente.DNI, CodigoError.CAMPO_NO_VALIDO)),
                        primero));
    }
}

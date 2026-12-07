package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

/**
 * Casos PR-01 a PR-04 del plan de pruebas del CU12 (docs/pruebas/CU12).
 */
class PacienteTest {

    private Paciente p0;

    @BeforeEach
    void setUp() {
        p0 = new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "611222333", "maria.perez@example.com", "C/ Toledo 3, Ciudad Real",
                EstadoPaciente.ACTIVO);
    }

    @AfterEach
    void tearDown() {
        p0 = null;
    }

    @Test
    @DisplayName("PR-01 · Un paciente creado con nulos tiene los textos vacíos y está activo")
    void nulosSeGuardanComoTextoVacio() {
        // Preparar y ejecutar
        Paciente p = new Paciente(null, null, null, null, null, null, null, null, null, null);
        // Comprobar
        assertAll(
                () -> assertEquals("", p.dni()),
                () -> assertEquals("", p.tarjetaSanitaria()),
                () -> assertEquals("", p.nombre()),
                () -> assertEquals("", p.apellidos()),
                () -> assertEquals("", p.fechaNacimiento()),
                () -> assertEquals("", p.sexo()),
                () -> assertEquals("", p.telefono()),
                () -> assertEquals("", p.correo()),
                () -> assertEquals("", p.direccion()),
                () -> assertEquals(EstadoPaciente.ACTIVO, p.estado()));
    }

    @Test
    @DisplayName("PR-02 · normalizado() quita espacios y pone en mayúsculas el DNI, la tarjeta y el sexo")
    void normalizado() {
        // Preparar
        Paciente p = new Paciente(" 12345678z ", "cmcm000000000004", "  Ana ", " Pérez ", " 1992-07-15 ",
                "mujer", " 611222333 ", " ana@example.com ", " C/ Toledo 3 ", EstadoPaciente.ACTIVO);
        // Ejecutar
        Paciente n = p.normalizado();
        // Comprobar
        assertAll(
                () -> assertEquals("12345678Z", n.dni()),
                () -> assertEquals("CMCM000000000004", n.tarjetaSanitaria()),
                () -> assertEquals("Ana", n.nombre()),
                () -> assertEquals("Pérez", n.apellidos()),
                () -> assertEquals("1992-07-15", n.fechaNacimiento()),
                () -> assertEquals(Paciente.MUJER, n.sexo()),
                () -> assertEquals("611222333", n.telefono()),
                () -> assertEquals("ana@example.com", n.correo()),
                () -> assertEquals("C/ Toledo 3", n.direccion()));
    }

    @Test
    @DisplayName("PR-03 · conEstado(BAJA) devuelve una copia de baja y el original sigue activo")
    void conEstadoDevuelveUnaCopia() {
        // Ejecutar
        Paciente deBaja = p0.conEstado(EstadoPaciente.BAJA);
        // Comprobar
        assertAll(
                () -> assertNotSame(p0, deBaja),
                () -> assertEquals(EstadoPaciente.BAJA, deBaja.estado()),
                () -> assertFalse(deBaja.activo()),
                () -> assertTrue(p0.activo()),
                () -> assertEquals(p0.dni(), deBaja.dni()),
                () -> assertEquals(p0.telefono(), deBaja.telefono()));
    }

    @Test
    @DisplayName("PR-04 · nombreCompleto() sin apellidos no deja un espacio al final")
    void nombreCompletoSinApellidos() {
        // Preparar
        Paciente p = new Paciente("12345678Z", "CMCM000000000004", "María", "", "", "", "611222333", "", "", null);
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("María", p.nombreCompleto()),
                () -> assertEquals("María Pérez Gómez", p0.nombreCompleto()));
    }
}

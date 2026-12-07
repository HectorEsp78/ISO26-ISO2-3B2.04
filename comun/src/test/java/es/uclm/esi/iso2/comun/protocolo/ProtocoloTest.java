package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import es.uclm.esi.iso2.comun.dominio.CampoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Casos PR-06 a PR-11, PR-14, PR-16, PR-18 y PR-19 del plan de pruebas del CU12 (docs/pruebas/CU12).
 * Formato de los mensajes: DEC-039 y DEC-057.
 */
class ProtocoloTest {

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
    @DisplayName("PR-06 · Componer y descomponer conserva los ;, las barras y los saltos de línea")
    void componerYDescomponerSonInversos() {
        // Preparar
        List<String> campos = List.of("a;b", "c\\d", "e\nf", "g\rh", "");
        // Ejecutar
        String linea = Protocolo.componer(campos);
        List<String> leidos = Protocolo.descomponer(linea);
        // Comprobar
        assertAll(
                () -> assertFalse(linea.contains("\n"), "El mensaje debe ocupar una sola línea"),
                () -> assertEquals(campos, leidos));
    }

    @Test
    @DisplayName("PR-07 · Descomponer un mensaje acabado en ; y un mensaje vacío")
    void descomponerValoresLimite() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(List.of("a", ""), Protocolo.descomponer("a;")),
                () -> assertEquals(List.of(""), Protocolo.descomponer("")));
    }

    @Test
    @DisplayName("PR-08 · Descomponer con un escape incompleto o desconocido lanza IllegalArgumentException")
    void descomponerEscapesNoValidos() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> Protocolo.descomponer("abc\\")),
                () -> assertThrows(IllegalArgumentException.class, () -> Protocolo.descomponer("a\\xb")));
    }

    @Test
    @DisplayName("PR-09 · pacienteDesdeDatos con 8, 9 y 10 campos")
    void pacienteDesdeDatosNumeroDeCampos() {
        // Preparar
        List<String> nueve = Protocolo.camposDatos(p0);
        List<String> ocho = nueve.subList(0, 8);
        List<String> diez = new ArrayList<>(nueve);
        diez.add("extra");
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(9, nueve.size()),
                () -> assertThrows(IllegalArgumentException.class, () -> Protocolo.pacienteDesdeDatos(ocho, 0)),
                () -> assertEquals(p0, Protocolo.pacienteDesdeDatos(nueve, 0)),
                () -> assertThrows(IllegalArgumentException.class, () -> Protocolo.pacienteDesdeDatos(diez, 0)));
    }

    @Test
    @DisplayName("PR-10 · pacienteDesdeCampos con estado BAJA y con un estado que no existe")
    void pacienteDesdeCamposEstado() {
        // Preparar
        List<String> deBaja = Protocolo.camposPaciente(p0.conEstado(EstadoPaciente.BAJA));
        List<String> otro = new ArrayList<>(Protocolo.camposDatos(p0));
        otro.add("OTRO");
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(EstadoPaciente.BAJA, Protocolo.pacienteDesdeCampos(deBaja, 0).estado()),
                () -> assertThrows(IllegalArgumentException.class, () -> Protocolo.pacienteDesdeCampos(otro, 0)));
    }

    @Test
    @DisplayName("PR-11 · Respuesta de error sin campo y con campo")
    void respuestaError() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("ERROR;DNI_DUPLICADO", Protocolo.respuestaError(CodigoError.DNI_DUPLICADO, null)),
                () -> assertEquals("ERROR;CAMPO_NO_VALIDO;telefono",
                        Protocolo.respuestaError(CodigoError.CAMPO_NO_VALIDO, CampoPaciente.TELEFONO)));
    }

    @Test
    @DisplayName("PR-14 · estadoDesdeCampos con 0, 1 y 2 campos")
    void estadoDesdeCamposNumeroDeCampos() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> Protocolo.estadoDesdeCampos(List.of())),
                () -> assertEquals(EstadoPaciente.ACTIVO, Protocolo.estadoDesdeCampos(List.of("ACTIVO"))),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> Protocolo.estadoDesdeCampos(List.of("ACTIVO", "x"))));
    }

    @Test
    @DisplayName("PR-16 · Respuesta de error con un detalle que no es un campo, escapado")
    void respuestaErrorConDetalle() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("ERROR;PETICION_NO_VALIDA",
                        Protocolo.respuestaErrorConDetalle(CodigoError.PETICION_NO_VALIDA, null)),
                () -> assertEquals("ERROR;CAMPO_NO_VALIDO;a\\;b",
                        Protocolo.respuestaErrorConDetalle(CodigoError.CAMPO_NO_VALIDO, "a;b")));
    }

    @Test
    @DisplayName("PR-18 · Peticiones y respuestas correctas de CU12")
    void peticionesYRespuestas() {
        // Ejecutar
        List<String> alta = Protocolo.descomponer(Protocolo.peticionAlta(p0));
        List<String> modificar = Protocolo.descomponer(Protocolo.peticionModificar(p0));
        List<String> ok = Protocolo.descomponer(Protocolo.respuestaOk(p0));
        // Comprobar
        assertAll(
                () -> assertEquals("BUSCAR_PACIENTE;12345678Z", Protocolo.peticionBuscar("12345678Z")),
                () -> assertEquals("BAJA_PACIENTE;12345678Z", Protocolo.peticionBaja("12345678Z")),
                () -> assertEquals("COMPROBAR_PACIENTE;12345678Z", Protocolo.peticionComprobar("12345678Z")),
                () -> assertEquals(Protocolo.ALTA_PACIENTE, alta.get(0)),
                () -> assertEquals(1 + Protocolo.CAMPOS_DATOS, alta.size()),
                () -> assertEquals(Protocolo.MODIFICAR_PACIENTE, modificar.get(0)),
                () -> assertEquals(1 + Protocolo.CAMPOS_PACIENTE, ok.size()),
                () -> assertEquals(Protocolo.OK, ok.get(0)),
                () -> assertEquals("ACTIVO", ok.get(ok.size() - 1)),
                () -> assertEquals("OK;BAJA", Protocolo.respuestaOk(EstadoPaciente.BAJA)));
    }

    @Test
    @DisplayName("PR-19 · Un campo null se envía como campo vacío")
    void campoNullSeEnviaVacio() {
        // Preparar
        List<String> campos = Arrays.asList("A", null, "B");
        // Ejecutar
        String linea = Protocolo.componer(campos);
        // Comprobar
        assertEquals("A;;B", linea);
    }
}

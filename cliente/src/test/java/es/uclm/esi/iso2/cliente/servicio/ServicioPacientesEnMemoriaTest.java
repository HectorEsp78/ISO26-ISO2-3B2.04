package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import es.uclm.esi.iso2.comun.dominio.CampoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.ValidadorPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Casos SM-01 a SM-11 del plan de pruebas del CU12 (docs/pruebas/CU12).
 * El servicio en memoria debe aplicar las mismas reglas que el servidor (DEC-059).
 */
class ServicioPacientesEnMemoriaTest {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC);

    private ServicioPacientesEnMemoria servicio;

    @BeforeEach
    void setUp() {
        servicio = new ServicioPacientesEnMemoria(new ValidadorPaciente(HOY));
    }

    @AfterEach
    void tearDown() {
        servicio = null;
    }

    private static Paciente p0() {
        return new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "611222333", "maria.perez@example.com", "C/ Toledo 3, Ciudad Real",
                EstadoPaciente.ACTIVO);
    }

    private static Paciente p1() {
        return new Paciente("87654321X", "BBBB000000000001", "Juan", "López Ruiz", "1980-03-02",
                Paciente.HOMBRE, "722333444", "", "", EstadoPaciente.ACTIVO);
    }

    @Test
    @DisplayName("SM-01 · El alta de un paciente válido lo registra activo (como PS-01)")
    void altaValida() {
        // Ejecutar
        Paciente resultado = servicio.alta(p0().conEstado(EstadoPaciente.BAJA));
        // Comprobar
        assertAll(
                () -> assertTrue(resultado.activo()),
                () -> assertEquals(List.of(resultado), servicio.todos()));
    }

    @Test
    @DisplayName("SM-02 · El alta de un DNI ya registrado se rechaza (como PS-06)")
    void altaDniDuplicado() {
        // Preparar
        servicio.alta(p0());
        // Ejecutar
        ExcepcionServicio e = assertThrows(ExcepcionServicio.class, () -> servicio.alta(p0()));
        // Comprobar
        assertEquals(CodigoError.DNI_DUPLICADO, e.codigo());
    }

    @Test
    @DisplayName("SM-03 · El alta con la tarjeta de otro paciente se rechaza (como PS-09)")
    void altaTarjetaDuplicada() {
        // Preparar
        servicio.alta(p0());
        Paciente p = new Paciente(p1().dni(), p0().tarjetaSanitaria(), "Juan", "López Ruiz", "", "",
                "722333444", "", "", null);
        // Ejecutar
        ExcepcionServicio e = assertThrows(ExcepcionServicio.class, () -> servicio.alta(p));
        // Comprobar
        assertEquals(CodigoError.TARJETA_DUPLICADA, e.codigo());
    }

    @Test
    @DisplayName("SM-04 · Buscar un DNI no registrado: no existe (como PS-12)")
    void buscarNoRegistrado() {
        // Ejecutar
        ExcepcionServicio e = assertThrows(ExcepcionServicio.class, () -> servicio.buscar("87654321X"));
        // Comprobar
        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, e.codigo());
    }

    @Test
    @DisplayName("SM-05 · No se puede modificar un paciente de baja (como PS-19)")
    void modificarDeBaja() {
        // Preparar
        servicio.alta(p0());
        servicio.baja("12345678Z");
        // Ejecutar
        ExcepcionServicio e = assertThrows(ExcepcionServicio.class, () -> servicio.modificar(p0()));
        // Comprobar
        assertEquals(CodigoError.PACIENTE_DE_BAJA, e.codigo());
    }

    @Test
    @DisplayName("SM-06 · No se puede dar de baja dos veces (como PS-26)")
    void bajaDosVeces() {
        // Preparar
        servicio.alta(p0());
        Paciente deBaja = servicio.baja("12345678Z");
        // Ejecutar
        ExcepcionServicio e = assertThrows(ExcepcionServicio.class, () -> servicio.baja("12345678Z"));
        // Comprobar
        assertAll(
                () -> assertEquals(EstadoPaciente.BAJA, deBaja.estado()),
                () -> assertEquals(CodigoError.PACIENTE_DE_BAJA, e.codigo()));
    }

    @Test
    @DisplayName("SM-07 · Los datos de ejemplo tienen tres pacientes y 87654321X está de baja")
    void datosDeEjemplo() {
        // Ejecutar
        ServicioPacientesEnMemoria ejemplo = ServicioPacientesEnMemoria.conDatosDeEjemplo();
        // Comprobar
        assertAll(
                () -> assertEquals(3, ejemplo.todos().size()),
                () -> assertEquals(EstadoPaciente.BAJA, ejemplo.comprobar("87654321X")),
                () -> assertEquals(EstadoPaciente.ACTIVO, ejemplo.comprobar("12345678Z")));
    }

    @Test
    @DisplayName("SM-08 · estaActivo de un paciente activo, uno de baja y uno inexistente")
    void estaActivo() {
        // Preparar
        servicio.alta(p0());
        servicio.alta(p1());
        servicio.baja(p1().dni());
        // Ejecutar y comprobar
        assertAll(
                () -> assertTrue(servicio.estaActivo("12345678Z")),
                () -> assertFalse(servicio.estaActivo("87654321X")),
                () -> assertFalse(servicio.estaActivo("11111111H")));
    }

    @Test
    @DisplayName("SM-09 · estaActivo con un DNI no válido lanza la excepción en lugar de devolver false")
    void estaActivoDniNoValido() {
        // Ejecutar
        ExcepcionServicio e = assertThrows(ExcepcionServicio.class, () -> servicio.estaActivo("12345678A"));
        // Comprobar
        assertAll(
                () -> assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo()),
                () -> assertEquals(CampoPaciente.DNI, e.campo()));
    }

    @Test
    @DisplayName("SM-10 · Modificar un paciente activo guarda los cambios (como PS-16)")
    void modificarValido() {
        // Preparar
        servicio.alta(p0());
        Paciente cambiado = new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "699888777", "maria.perez@example.com", "C/ Toledo 3, Ciudad Real", null);
        // Ejecutar
        Paciente resultado = servicio.modificar(cambiado);
        // Comprobar
        assertAll(
                () -> assertEquals("699888777", resultado.telefono()),
                () -> assertEquals(resultado, servicio.buscar("12345678Z")));
    }

    @Test
    @DisplayName("SM-11 · El alta con un dato no válido indica el campo (como PS-05)")
    void altaDatoNoValido() {
        // Preparar
        Paciente p = new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "", "", "123", "", "", null);
        // Ejecutar
        ExcepcionServicio e = assertThrows(ExcepcionServicio.class, () -> servicio.alta(p));
        // Comprobar
        assertAll(
                () -> assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo()),
                () -> assertEquals(CampoPaciente.TELEFONO, e.campo()),
                () -> assertTrue(servicio.todos().isEmpty()));
    }
}

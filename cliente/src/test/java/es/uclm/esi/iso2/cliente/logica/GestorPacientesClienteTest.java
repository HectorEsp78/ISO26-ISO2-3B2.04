package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicio;
import es.uclm.esi.iso2.cliente.servicio.ServicioPacientes;
import es.uclm.esi.iso2.cliente.servicio.ServicioPacientesEnMemoria;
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
 * Casos GC-01 a GC-15 del plan de pruebas del CU12 (docs/pruebas/CU12).
 * El servidor se sustituye por el servicio en memoria o por un espía que cuenta las llamadas.
 */
class GestorPacientesClienteTest {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC);

    private ServicioPacientesEnMemoria servicio;
    private GestorPacientesCliente gestor;

    @BeforeEach
    void setUp() {
        ValidadorPaciente validador = new ValidadorPaciente(HOY);
        servicio = new ServicioPacientesEnMemoria(validador);
        gestor = new GestorPacientesCliente(servicio, validador);
    }

    @AfterEach
    void tearDown() {
        gestor = null;
        servicio = null;
    }

    // ------------------------------------------------------------------ datos de prueba

    private static Paciente p0() {
        return new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "611222333", "maria.perez@example.com", "C/ Toledo 3, Ciudad Real",
                EstadoPaciente.ACTIVO);
    }

    private static Paciente p1() {
        return new Paciente("87654321X", "BBBB000000000001", "Juan", "López Ruiz", "1980-03-02",
                Paciente.HOMBRE, "722333444", "", "", EstadoPaciente.ACTIVO);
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

    /** Servicio sustituto: cuenta las llamadas y todas fallan con el código indicado. */
    private static class ServicioEspia implements ServicioPacientes {
        private final CodigoError error;
        private int llamadas;

        ServicioEspia(CodigoError error) {
            this.error = error;
        }

        private ExcepcionServicio fallar() {
            llamadas++;
            return new ExcepcionServicio(error);
        }

        @Override
        public Paciente alta(Paciente paciente) {
            throw fallar();
        }

        @Override
        public Paciente buscar(String dni) {
            throw fallar();
        }

        @Override
        public Paciente modificar(Paciente paciente) {
            throw fallar();
        }

        @Override
        public Paciente baja(String dni) {
            throw fallar();
        }

        @Override
        public EstadoPaciente comprobar(String dni) {
            throw fallar();
        }
    }

    // ------------------------------------------------------------------ alta

    @Test
    @DisplayName("GC-01 · El alta de un paciente válido tiene éxito con el mensaje de confirmación")
    void altaCorrecta() {
        // Ejecutar
        Resultado r = gestor.alta(p0());
        // Comprobar
        assertAll(
                () -> assertTrue(r.exito()),
                () -> assertEquals(p0(), r.paciente()),
                () -> assertEquals("Paciente María Pérez Gómez dado de alta correctamente.", r.mensaje()),
                () -> assertEquals(List.of(), r.camposConError()),
                () -> assertFalse(r.sinConexion()));
    }

    @Test
    @DisplayName("GC-02 · Con varios campos no válidos se marcan todos y no se llama al servidor")
    void altaConVariosErrores() {
        // Preparar
        ServicioEspia espia = new ServicioEspia(CodigoError.ERROR_INTERNO);
        GestorPacientesCliente conEspia = new GestorPacientesCliente(espia, new ValidadorPaciente(HOY));
        Paciente p = new Paciente("12345678A", "CMCM000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "123", "sin-arroba", "", null);
        // Ejecutar
        Resultado r = conEspia.alta(p);
        // Comprobar
        assertAll(
                () -> assertFalse(r.exito()),
                () -> assertEquals(List.of(CampoPaciente.DNI, CampoPaciente.TELEFONO, CampoPaciente.CORREO),
                        r.camposConError()),
                () -> assertEquals(MensajesError.mensaje(CodigoError.CAMPO_NO_VALIDO, CampoPaciente.DNI)
                        + " Revisa también los demás campos marcados.", r.mensaje()),
                () -> assertEquals(0, espia.llamadas));
    }

    @Test
    @DisplayName("GC-03 · Con un único campo no válido el mensaje no añade «Revisa también…»")
    void altaConUnError() {
        // Ejecutar
        Resultado r = gestor.alta(p0Con(CampoPaciente.TELEFONO, "123"));
        // Comprobar
        assertAll(
                () -> assertFalse(r.exito()),
                () -> assertEquals(List.of(CampoPaciente.TELEFONO), r.camposConError()),
                () -> assertEquals(MensajesError.mensaje(CodigoError.CAMPO_NO_VALIDO, CampoPaciente.TELEFONO),
                        r.mensaje()));
    }

    @Test
    @DisplayName("GC-04 · El alta de un DNI ya registrado muestra el error y marca el DNI")
    void altaDniDuplicado() {
        // Preparar
        gestor.alta(p0());
        // Ejecutar
        Resultado r = gestor.alta(p0());
        // Comprobar
        assertAll(
                () -> assertFalse(r.exito()),
                () -> assertEquals("Ya existe un paciente con ese DNI/NIE.", r.mensaje()),
                () -> assertEquals(List.of(CampoPaciente.DNI), r.camposConError()));
    }

    @Test
    @DisplayName("GC-05 · El alta con la tarjeta de otro paciente marca la tarjeta sanitaria")
    void altaTarjetaDuplicada() {
        // Preparar
        gestor.alta(p0());
        Paciente p = new Paciente(p1().dni(), p0().tarjetaSanitaria(), "Juan", "López Ruiz", "", "",
                "722333444", "", "", null);
        // Ejecutar
        Resultado r = gestor.alta(p);
        // Comprobar
        assertAll(
                () -> assertFalse(r.exito()),
                () -> assertEquals(List.of(CampoPaciente.TARJETA_SANITARIA), r.camposConError()));
    }

    // ------------------------------------------------------------------ sin conexión (FA-08)

    @Test
    @DisplayName("GC-06 · Sin conexión con el servidor, todas las operaciones lo indican")
    void sinConexion() {
        // Preparar
        GestorPacientesCliente sinServidor = new GestorPacientesCliente(
                new ServicioEspia(CodigoError.SIN_CONEXION), new ValidadorPaciente(HOY));
        String mensaje = MensajesError.mensaje(CodigoError.SIN_CONEXION, null);
        // Ejecutar
        Resultado alta = sinServidor.alta(p0());
        Resultado buscar = sinServidor.buscar("12345678Z");
        Resultado modificar = sinServidor.modificar(p0());
        Resultado baja = sinServidor.baja(p0());
        Resultado comprobar = sinServidor.comprobar("12345678Z");
        // Comprobar
        assertAll(
                () -> assertTrue(alta.sinConexion()),
                () -> assertFalse(alta.exito()),
                () -> assertEquals(mensaje, alta.mensaje()),
                () -> assertTrue(buscar.sinConexion()),
                () -> assertTrue(modificar.sinConexion()),
                () -> assertTrue(baja.sinConexion()),
                () -> assertTrue(comprobar.sinConexion()));
    }

    // ------------------------------------------------------------------ búsqueda

    @Test
    @DisplayName("GC-07 · Buscar con un DNI no válido o vacío no llama al servidor")
    void buscarDniNoValido() {
        // Preparar
        ServicioEspia espia = new ServicioEspia(CodigoError.ERROR_INTERNO);
        GestorPacientesCliente conEspia = new GestorPacientesCliente(espia, new ValidadorPaciente(HOY));
        // Ejecutar
        Resultado letra = conEspia.buscar("12345678A");
        Resultado vacio = conEspia.buscar("");
        // Comprobar
        assertAll(
                () -> assertFalse(letra.exito()),
                () -> assertEquals(List.of(CampoPaciente.DNI), letra.camposConError()),
                () -> assertEquals(MensajesError.mensaje(CodigoError.CAMPO_OBLIGATORIO, CampoPaciente.DNI),
                        vacio.mensaje()),
                () -> assertEquals(0, espia.llamadas));
    }

    @Test
    @DisplayName("GC-08 · Buscar un DNI no registrado informa de que no existe")
    void buscarNoRegistrado() {
        // Ejecutar
        Resultado r = gestor.buscar("87654321X");
        // Comprobar
        assertAll(
                () -> assertFalse(r.exito()),
                () -> assertEquals("No existe ningún paciente con ese DNI/NIE.", r.mensaje()),
                () -> assertEquals(List.of(), r.camposConError()));
    }

    @Test
    @DisplayName("GC-14 · Buscar un DNI registrado escrito en minúsculas devuelve el paciente")
    void buscarRegistrado() {
        // Preparar
        gestor.alta(p0());
        // Ejecutar
        Resultado r = gestor.buscar("12345678z");
        // Comprobar
        assertAll(
                () -> assertTrue(r.exito()),
                () -> assertEquals(p0(), r.paciente()));
    }

    // ------------------------------------------------------------------ modificación

    @Test
    @DisplayName("GC-09 · No se puede modificar un paciente de baja ni uno nulo, y no se llama al servidor")
    void modificarPacienteDeBaja() {
        // Preparar
        ServicioEspia espia = new ServicioEspia(CodigoError.ERROR_INTERNO);
        GestorPacientesCliente conEspia = new GestorPacientesCliente(espia, new ValidadorPaciente(HOY));
        // Ejecutar
        Resultado r = conEspia.modificar(p0().conEstado(EstadoPaciente.BAJA));
        // Comprobar
        assertAll(
                () -> assertFalse(r.exito()),
                () -> assertEquals(MensajesError.mensaje(CodigoError.PACIENTE_DE_BAJA, null), r.mensaje()),
                () -> assertEquals(0, espia.llamadas),
                () -> assertFalse(conEspia.puedeModificar(null)),
                () -> assertTrue(conEspia.puedeModificar(p0())));
    }

    @Test
    @DisplayName("GC-10 · Modificar la dirección de un paciente activo guarda los cambios")
    void modificarCorrecto() {
        // Preparar
        gestor.alta(p0());
        // Ejecutar
        Resultado r = gestor.modificar(p0Con(CampoPaciente.DIRECCION, "C/ Nueva 1, Toledo"));
        // Comprobar
        assertAll(
                () -> assertTrue(r.exito()),
                () -> assertEquals("Datos de María Pérez Gómez guardados correctamente.", r.mensaje()),
                () -> assertEquals("C/ Nueva 1, Toledo", r.paciente().direccion()));
    }

    @Test
    @DisplayName("GC-15 · Modificar con un correo no válido marca el campo y no llama al servidor")
    void modificarConDatosNoValidos() {
        // Preparar
        ServicioEspia espia = new ServicioEspia(CodigoError.ERROR_INTERNO);
        GestorPacientesCliente conEspia = new GestorPacientesCliente(espia, new ValidadorPaciente(HOY));
        // Ejecutar
        Resultado r = conEspia.modificar(p0Con(CampoPaciente.CORREO, "sin-arroba"));
        // Comprobar
        assertAll(
                () -> assertFalse(r.exito()),
                () -> assertEquals(List.of(CampoPaciente.CORREO), r.camposConError()),
                () -> assertEquals(0, espia.llamadas));
    }

    // ------------------------------------------------------------------ baja y comprobar

    @Test
    @DisplayName("GC-11 · Dar de baja a un paciente activo y volver a intentarlo")
    void baja() {
        // Preparar
        gestor.alta(p0());
        // Ejecutar
        Resultado primera = gestor.baja(p0());
        Resultado segunda = gestor.baja(primera.paciente());
        // Comprobar
        assertAll(
                () -> assertTrue(primera.exito()),
                () -> assertEquals("Paciente María Pérez Gómez dado de baja.", primera.mensaje()),
                () -> assertEquals(EstadoPaciente.BAJA, primera.paciente().estado()),
                () -> assertFalse(segunda.exito()),
                () -> assertEquals(MensajesError.mensaje(CodigoError.PACIENTE_DE_BAJA, null), segunda.mensaje()));
    }

    @Test
    @DisplayName("GC-12 · Comprobar un paciente activo, uno de baja, uno inexistente y un DNI no válido")
    void comprobar() {
        // Preparar
        gestor.alta(p0());
        gestor.alta(p1());
        gestor.baja(p1());
        // Ejecutar
        Resultado activo = gestor.comprobar("12345678Z");
        Resultado deBaja = gestor.comprobar("87654321X");
        Resultado noExiste = gestor.comprobar("11111111H");
        Resultado noValido = gestor.comprobar("12345678A");
        // Comprobar
        assertAll(
                () -> assertTrue(activo.exito()),
                () -> assertEquals("El paciente 12345678Z existe y está activo.", activo.mensaje()),
                () -> assertFalse(deBaja.exito()),
                () -> assertEquals("El paciente 87654321X existe, pero está dado de baja.", deBaja.mensaje()),
                () -> assertFalse(noExiste.exito()),
                () -> assertEquals("No existe ningún paciente con ese DNI/NIE.", noExiste.mensaje()),
                () -> assertEquals(List.of(CampoPaciente.DNI), noValido.camposConError()));
    }

    @Test
    @DisplayName("GC-13 · La pregunta de confirmación de baja nombra al paciente y avisa de sus citas")
    void preguntaConfirmacionBaja() {
        // Ejecutar
        String pregunta = gestor.preguntaConfirmacionBaja(p0());
        // Comprobar
        assertAll(
                () -> assertTrue(pregunta.contains("María Pérez Gómez")),
                () -> assertTrue(pregunta.contains("12345678Z")),
                () -> assertTrue(pregunta.contains("citas pendientes se cancelarán")));
    }
}

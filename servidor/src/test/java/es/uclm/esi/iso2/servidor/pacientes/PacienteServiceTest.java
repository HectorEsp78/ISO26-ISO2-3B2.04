package es.uclm.esi.iso2.servidor.pacientes;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import es.uclm.esi.iso2.comun.dominio.CampoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.ValidadorPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Casos PS-01 a PS-31 del plan de pruebas del CU12 (docs/pruebas/CU12).
 * Cada test usa una base de datos H2 nueva en memoria con el esquema de MySQL (DEC-093).
 */
class PacienteServiceTest {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC);

    private PacienteDAO dao;
    private ValidadorPaciente validador;
    private PacienteService servicio;
    /** Llamadas a la cancelación de citas, como «dni|motivo». */
    private List<String> llamadasCancelacion;

    @BeforeEach
    void setUp() {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        dao = new PacienteDAO(conexiones);
        validador = new ValidadorPaciente(HOY);
        llamadasCancelacion = new ArrayList<>();
        CancelacionCitas cancelacion = (dni, motivo) -> {
            llamadasCancelacion.add(dni + "|" + motivo);
            return 0;
        };
        servicio = new PacienteService(dao, validador, cancelacion);
    }

    @AfterEach
    void tearDown() {
        servicio = null;
        dao = null;
        llamadasCancelacion = null;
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

    // ------------------------------------------------------------------ alta (flujo 6.1)

    @Test
    @DisplayName("PS-01 · El alta de un paciente válido lo registra activo y se encuentra por su DNI")
    void altaValida() {
        // Preparar
        Paciente p = p0();
        // Ejecutar
        Paciente resultado = servicio.alta(p);
        // Comprobar
        assertAll(
                () -> assertEquals(p, resultado),
                () -> assertTrue(resultado.activo()),
                () -> assertEquals(p, dao.buscar("12345678Z").orElseThrow()));
    }

    @Test
    @DisplayName("PS-02 · El alta ignora el estado que llega y registra al paciente activo")
    void altaIgnoraElEstadoRecibido() {
        // Preparar
        Paciente p = p0().conEstado(EstadoPaciente.BAJA);
        // Ejecutar
        Paciente resultado = servicio.alta(p);
        // Comprobar
        assertAll(
                () -> assertEquals(EstadoPaciente.ACTIVO, resultado.estado()),
                () -> assertEquals(EstadoPaciente.ACTIVO, dao.buscar("12345678Z").orElseThrow().estado()));
    }

    @Test
    @DisplayName("PS-03 · El alta guarda el DNI y la tarjeta normalizados")
    void altaNormalizaLosDatos() {
        // Preparar
        Paciente p = new Paciente(" 12345678z ", "cmcm000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "611222333", "maria.perez@example.com", "C/ Toledo 3, Ciudad Real", null);
        // Ejecutar
        Paciente resultado = servicio.alta(p);
        // Comprobar
        assertAll(
                () -> assertEquals("12345678Z", resultado.dni()),
                () -> assertEquals("CMCM000000000004", resultado.tarjetaSanitaria()),
                () -> assertTrue(dao.buscar("12345678Z").isPresent()));
    }

    @Test
    @DisplayName("PS-04 · El alta sin teléfono se rechaza indicando el campo y no guarda nada")
    void altaSinTelefono() {
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class,
                () -> servicio.alta(p0Con(CampoPaciente.TELEFONO, "")));
        // Comprobar
        assertAll(
                () -> assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo()),
                () -> assertEquals(CampoPaciente.TELEFONO, e.campo()),
                () -> assertTrue(dao.buscar("12345678Z").isEmpty()));
    }

    @Test
    @DisplayName("PS-05 · El alta con un DNI con letra incorrecta se rechaza y no guarda nada")
    void altaConDniNoValido() {
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class,
                () -> servicio.alta(p0Con(CampoPaciente.DNI, "12345678A")));
        // Comprobar
        assertAll(
                () -> assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo()),
                () -> assertEquals(CampoPaciente.DNI, e.campo()),
                () -> assertTrue(dao.buscar("12345678A").isEmpty()));
    }

    @Test
    @DisplayName("PS-06 · El alta de un DNI ya registrado se rechaza y no cambia el paciente existente")
    void altaConDniDuplicado() {
        // Preparar
        servicio.alta(p0());
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class,
                () -> servicio.alta(p0Con(CampoPaciente.NOMBRE, "Otra")));
        // Comprobar
        assertAll(
                () -> assertEquals(CodigoError.DNI_DUPLICADO, e.codigo()),
                () -> assertEquals("María", dao.buscar("12345678Z").orElseThrow().nombre()));
    }

    @Test
    @DisplayName("PS-07 · El alta de un DNI ya registrado escrito en minúsculas también se rechaza")
    void altaConDniDuplicadoEnMinusculas() {
        // Preparar
        servicio.alta(p0());
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class,
                () -> servicio.alta(p0Con(CampoPaciente.DNI, "12345678z")));
        // Comprobar
        assertEquals(CodigoError.DNI_DUPLICADO, e.codigo());
    }

    @Test
    @DisplayName("PS-08 · El DNI de un paciente dado de baja sigue ocupado")
    void altaConDniDeUnPacienteDeBaja() {
        // Preparar
        servicio.alta(p0());
        servicio.baja("12345678Z");
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class, () -> servicio.alta(p0()));
        // Comprobar
        assertEquals(CodigoError.DNI_DUPLICADO, e.codigo());
    }

    @Test
    @DisplayName("PS-09 · El alta con la tarjeta sanitaria de otro paciente se rechaza")
    void altaConTarjetaDuplicada() {
        // Preparar
        servicio.alta(p0());
        Paciente p = new Paciente(p1().dni(), p0().tarjetaSanitaria(), "Juan", "López Ruiz", "", "",
                "722333444", "", "", null);
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class, () -> servicio.alta(p));
        // Comprobar
        assertEquals(CodigoError.TARJETA_DUPLICADA, e.codigo());
    }

    // ------------------------------------------------------------------ búsqueda (flujo 6.2)

    @Test
    @DisplayName("PS-10 · Buscar un DNI registrado devuelve sus datos y su estado")
    void buscarExistente() {
        // Preparar
        servicio.alta(p0());
        // Ejecutar
        Paciente encontrado = servicio.buscar("12345678Z");
        // Comprobar
        assertEquals(p0(), encontrado);
    }

    @Test
    @DisplayName("PS-11 · Buscar un DNI en minúsculas y con espacios lo encuentra")
    void buscarNormalizaElDni() {
        // Preparar
        servicio.alta(p0());
        // Ejecutar
        Paciente encontrado = servicio.buscar(" 12345678z ");
        // Comprobar
        assertEquals("12345678Z", encontrado.dni());
    }

    @Test
    @DisplayName("PS-12 · Buscar un DNI no registrado informa de que el paciente no existe")
    void buscarNoRegistrado() {
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class, () -> servicio.buscar("87654321X"));
        // Comprobar
        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, e.codigo());
    }

    @Test
    @DisplayName("PS-13 · Buscar con el DNI vacío o nulo: campo obligatorio")
    void buscarDniVacioONulo() {
        // Ejecutar
        PacienteException vacio = assertThrows(PacienteException.class, () -> servicio.buscar(""));
        PacienteException nulo = assertThrows(PacienteException.class, () -> servicio.buscar(null));
        // Comprobar
        assertAll(
                () -> assertEquals(CodigoError.CAMPO_OBLIGATORIO, vacio.codigo()),
                () -> assertEquals(CampoPaciente.DNI, vacio.campo()),
                () -> assertEquals(CodigoError.CAMPO_OBLIGATORIO, nulo.codigo()),
                () -> assertEquals(CampoPaciente.DNI, nulo.campo()));
    }

    @Test
    @DisplayName("PS-14 · Buscar con un DNI con letra incorrecta: no válido")
    void buscarDniNoValido() {
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class, () -> servicio.buscar("12345678A"));
        // Comprobar
        assertAll(
                () -> assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo()),
                () -> assertEquals(CampoPaciente.DNI, e.campo()));
    }

    @Test
    @DisplayName("PS-15 · Un paciente dado de baja se sigue encontrando, con estado BAJA")
    void buscarPacienteDeBaja() {
        // Preparar
        servicio.alta(p0());
        servicio.baja("12345678Z");
        // Ejecutar
        Paciente encontrado = servicio.buscar("12345678Z");
        // Comprobar
        assertEquals(EstadoPaciente.BAJA, encontrado.estado());
    }

    // ------------------------------------------------------------------ modificación (flujo 6.3)

    @Test
    @DisplayName("PS-16 · Modificar el teléfono y la dirección guarda los cambios")
    void modificarValido() {
        // Preparar
        servicio.alta(p0());
        Paciente cambiado = new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "699888777", "maria.perez@example.com", "C/ Nueva 1, Toledo", null);
        // Ejecutar
        Paciente resultado = servicio.modificar(cambiado);
        // Comprobar
        assertAll(
                () -> assertEquals("699888777", resultado.telefono()),
                () -> assertEquals("C/ Nueva 1, Toledo", resultado.direccion()),
                () -> assertTrue(resultado.activo()),
                () -> assertEquals(resultado, dao.buscar("12345678Z").orElseThrow()));
    }

    @Test
    @DisplayName("PS-17 · Modificar con datos no válidos aplica las validaciones del alta y no guarda")
    void modificarConDatosNoValidos() {
        // Preparar
        servicio.alta(p0());
        // Ejecutar
        PacienteException sinNombre = assertThrows(PacienteException.class,
                () -> servicio.modificar(p0Con(CampoPaciente.NOMBRE, "")));
        PacienteException correo = assertThrows(PacienteException.class,
                () -> servicio.modificar(p0Con(CampoPaciente.CORREO, "sin-arroba")));
        // Comprobar
        assertAll(
                () -> assertEquals(CodigoError.CAMPO_OBLIGATORIO, sinNombre.codigo()),
                () -> assertEquals(CampoPaciente.NOMBRE, sinNombre.campo()),
                () -> assertEquals(CodigoError.CAMPO_NO_VALIDO, correo.codigo()),
                () -> assertEquals(CampoPaciente.CORREO, correo.campo()),
                () -> assertEquals(p0(), dao.buscar("12345678Z").orElseThrow()));
    }

    @Test
    @DisplayName("PS-18 · Modificar un paciente no registrado: no existe")
    void modificarNoRegistrado() {
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class, () -> servicio.modificar(p1()));
        // Comprobar
        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, e.codigo());
    }

    @Test
    @DisplayName("PS-19 · No se puede modificar un paciente dado de baja")
    void modificarPacienteDeBaja() {
        // Preparar
        servicio.alta(p0());
        servicio.baja("12345678Z");
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class,
                () -> servicio.modificar(p0Con(CampoPaciente.DIRECCION, "C/ Nueva 1")));
        // Comprobar
        assertAll(
                () -> assertEquals(CodigoError.PACIENTE_DE_BAJA, e.codigo()),
                () -> assertEquals("C/ Toledo 3, Ciudad Real", dao.buscar("12345678Z").orElseThrow().direccion()));
    }

    @Test
    @DisplayName("PS-20 · Modificar poniendo la tarjeta sanitaria de otro paciente se rechaza")
    void modificarConTarjetaDeOtro() {
        // Preparar
        servicio.alta(p0());
        servicio.alta(p1());
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class,
                () -> servicio.modificar(p0Con(CampoPaciente.TARJETA_SANITARIA, p1().tarjetaSanitaria())));
        // Comprobar
        assertEquals(CodigoError.TARJETA_DUPLICADA, e.codigo());
    }

    @Test
    @DisplayName("PS-21 · Modificar manteniendo su propia tarjeta sanitaria no es un duplicado")
    void modificarManteniendoSuTarjeta() {
        // Preparar
        servicio.alta(p0());
        // Ejecutar
        Paciente resultado = servicio.modificar(p0Con(CampoPaciente.TELEFONO, "699888777"));
        // Comprobar
        assertEquals("699888777", resultado.telefono());
    }

    @Test
    @DisplayName("PS-22 · Modificar no puede dar de baja: el paciente sigue activo")
    void modificarNoCambiaElEstado() {
        // Preparar
        servicio.alta(p0());
        // Ejecutar
        Paciente resultado = servicio.modificar(p0().conEstado(EstadoPaciente.BAJA));
        // Comprobar
        assertAll(
                () -> assertTrue(resultado.activo()),
                () -> assertTrue(dao.buscar("12345678Z").orElseThrow().activo()));
    }

    @Test
    @DisplayName("PS-23 · Modificar un paciente de baja con datos no válidos: se informa de que está de baja")
    void modificarDeBajaConDatosNoValidos() {
        // Preparar
        servicio.alta(p0());
        servicio.baja("12345678Z");
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class,
                () -> servicio.modificar(p0Con(CampoPaciente.NOMBRE, "")));
        // Comprobar
        assertEquals(CodigoError.PACIENTE_DE_BAJA, e.codigo());
    }

    // ------------------------------------------------------------------ baja (flujo 6.4)

    @Test
    @DisplayName("PS-24 · La baja es lógica: el paciente pasa a BAJA y se sigue encontrando")
    void bajaLogica() {
        // Preparar
        servicio.alta(p0());
        // Ejecutar
        Paciente resultado = servicio.baja("12345678Z");
        // Comprobar
        assertAll(
                () -> assertEquals(EstadoPaciente.BAJA, resultado.estado()),
                () -> assertEquals(EstadoPaciente.BAJA, dao.buscar("12345678Z").orElseThrow().estado()));
    }

    @Test
    @DisplayName("PS-25 · La baja pide cancelar las citas pendientes con el motivo «Baja del paciente»")
    void bajaCancelaLasCitas() {
        // Preparar
        servicio.alta(p0());
        // Ejecutar
        servicio.baja("12345678Z");
        // Comprobar
        assertEquals(List.of("12345678Z|Baja del paciente"), llamadasCancelacion);
    }

    @Test
    @DisplayName("PS-26 · No se puede dar de baja dos veces y la segunda no cancela citas")
    void bajaDosVeces() {
        // Preparar
        servicio.alta(p0());
        servicio.baja("12345678Z");
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class, () -> servicio.baja("12345678Z"));
        // Comprobar
        assertAll(
                () -> assertEquals(CodigoError.PACIENTE_DE_BAJA, e.codigo()),
                () -> assertEquals(1, llamadasCancelacion.size()));
    }

    @Test
    @DisplayName("PS-27 · La baja de un DNI no registrado: no existe y no se cancelan citas")
    void bajaNoRegistrado() {
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class, () -> servicio.baja("87654321X"));
        // Comprobar
        assertAll(
                () -> assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, e.codigo()),
                () -> assertTrue(llamadasCancelacion.isEmpty()));
    }

    @Test
    @DisplayName("PS-28 · La baja con el DNI vacío o con letra incorrecta se rechaza")
    void bajaDniNoValido() {
        // Ejecutar
        PacienteException vacio = assertThrows(PacienteException.class, () -> servicio.baja(""));
        PacienteException letra = assertThrows(PacienteException.class, () -> servicio.baja("12345678A"));
        // Comprobar
        assertAll(
                () -> assertEquals(CodigoError.CAMPO_OBLIGATORIO, vacio.codigo()),
                () -> assertEquals(CodigoError.CAMPO_NO_VALIDO, letra.codigo()),
                () -> assertEquals(CampoPaciente.DNI, letra.campo()));
    }

    @Test
    @DisplayName("PS-29 · Si falla la cancelación de citas, el paciente sigue activo")
    void bajaConFalloAlCancelarCitas() {
        // Preparar
        CancelacionCitas queFalla = (dni, motivo) -> {
            throw new IllegalStateException("CU13 no disponible");
        };
        PacienteService conFallo = new PacienteService(dao, validador, queFalla);
        conFallo.alta(p0());
        // Ejecutar
        assertThrows(IllegalStateException.class, () -> conFallo.baja("12345678Z"));
        // Comprobar
        assertTrue(dao.buscar("12345678Z").orElseThrow().activo());
    }

    // ------------------------------------------------------------------ comprobar (DEC-061)

    @Test
    @DisplayName("PS-30 · Comprobar devuelve ACTIVO o BAJA según el estado del paciente")
    void comprobarEstado() {
        // Preparar
        servicio.alta(p0());
        // Ejecutar
        EstadoPaciente antes = servicio.comprobar("12345678Z");
        servicio.baja("12345678Z");
        EstadoPaciente despues = servicio.comprobar("12345678Z");
        // Comprobar
        assertAll(
                () -> assertEquals(EstadoPaciente.ACTIVO, antes),
                () -> assertEquals(EstadoPaciente.BAJA, despues));
    }

    @Test
    @DisplayName("PS-31 · Comprobar un DNI no registrado o no válido")
    void comprobarNoRegistradoONoValido() {
        // Ejecutar
        PacienteException noExiste = assertThrows(PacienteException.class, () -> servicio.comprobar("87654321X"));
        PacienteException noValido = assertThrows(PacienteException.class, () -> servicio.comprobar("12345678A"));
        // Comprobar
        assertAll(
                () -> assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, noExiste.codigo()),
                () -> assertEquals(CodigoError.CAMPO_NO_VALIDO, noValido.codigo()));
    }
}

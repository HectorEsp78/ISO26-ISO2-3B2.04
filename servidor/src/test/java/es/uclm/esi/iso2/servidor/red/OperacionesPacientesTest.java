package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.servidor.pacientes.CancelacionCitas;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteDAO;
import es.uclm.esi.iso2.servidor.pacientes.PacienteService;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.util.UUID;

/**
 * Casos RD-01 a RD-10 del plan de pruebas del CU12 (docs/pruebas/CU12).
 * Prueban el protocolo de DEC-057 sin red: cada petición es una línea de texto.
 */
class OperacionesPacientesTest {

    private ManejadorPeticiones manejador;

    @BeforeEach
    void setUp() {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        IPacienteService servicio = new PacienteService(new PacienteDAO(conexiones), CancelacionCitas.NINGUNA);
        manejador = new ManejadorPeticiones();
        OperacionesPacientes.registrar(manejador, servicio);
    }

    @AfterEach
    void tearDown() {
        manejador = null;
    }

    private static Paciente p0() {
        return new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "611222333", "maria.perez@example.com", "C/ Toledo 3, Ciudad Real",
                EstadoPaciente.ACTIVO);
    }

    /** Servicio sustituto cuyas operaciones fallan como si la base de datos estuviera caída. */
    private static IPacienteService servicioConBaseDeDatosCaida() {
        return new IPacienteService() {
            @Override
            public Paciente alta(Paciente paciente) {
                throw new ErrorPersistencia("BD caída", null);
            }

            @Override
            public Paciente buscar(String dni) {
                throw new ErrorPersistencia("BD caída", null);
            }

            @Override
            public Paciente modificar(Paciente paciente) {
                throw new ErrorPersistencia("BD caída", null);
            }

            @Override
            public Paciente baja(String dni) {
                throw new ErrorPersistencia("BD caída", null);
            }

            @Override
            public EstadoPaciente comprobar(String dni) {
                throw new ErrorPersistencia("BD caída", null);
            }
        };
    }

    @Test
    @DisplayName("RD-01 · Una petición de alta correcta responde OK con el paciente activo")
    void altaCorrecta() {
        // Ejecutar
        String respuesta = manejador.atender(Protocolo.peticionAlta(p0()));
        // Comprobar
        assertEquals(Protocolo.respuestaOk(p0()), respuesta);
    }

    @Test
    @DisplayName("RD-02 · El alta de un DNI duplicado responde ERROR;DNI_DUPLICADO")
    void altaDuplicada() {
        // Preparar
        manejador.atender(Protocolo.peticionAlta(p0()));
        // Ejecutar
        String respuesta = manejador.atender(Protocolo.peticionAlta(p0()));
        // Comprobar
        assertEquals("ERROR;DNI_DUPLICADO", respuesta);
    }

    @Test
    @DisplayName("RD-03 · El alta con un campo no válido responde el código y el nombre del campo")
    void altaConCampoNoValido() {
        // Preparar
        Paciente p = new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "", "", "123", "", "", null);
        // Ejecutar
        String respuesta = manejador.atender(Protocolo.peticionAlta(p));
        // Comprobar
        assertEquals("ERROR;CAMPO_NO_VALIDO;telefono", respuesta);
    }

    @Test
    @DisplayName("RD-04 · Una operación desconocida responde PETICION_NO_VALIDA")
    void operacionDesconocida() {
        // Ejecutar
        String respuesta = manejador.atender("BORRAR_PACIENTE;12345678Z");
        // Comprobar
        assertEquals("ERROR;PETICION_NO_VALIDA", respuesta);
    }

    @Test
    @DisplayName("RD-05 · Un número de argumentos incorrecto responde PETICION_NO_VALIDA")
    void numeroDeArgumentosIncorrecto() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("BUSCAR_PACIENTE")),
                () -> assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("BUSCAR_PACIENTE;12345678Z;otro")),
                () -> assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("ALTA_PACIENTE;12345678Z;x;y")));
    }

    @Test
    @DisplayName("RD-06 · Una línea vacía o mal escapada responde PETICION_NO_VALIDA, nunca null")
    void lineasMalFormadas() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("")),
                () -> assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("BUSCAR_PACIENTE;abc\\")));
    }

    @Test
    @DisplayName("RD-07 · Si falla la base de datos, se responde ERROR_INTERNO")
    void falloInterno() {
        // Preparar
        ManejadorPeticiones conFallo = new ManejadorPeticiones();
        OperacionesPacientes.registrar(conFallo, servicioConBaseDeDatosCaida());
        // Ejecutar
        String respuesta = conFallo.atender(Protocolo.peticionBuscar("12345678Z"));
        // Comprobar
        assertEquals("ERROR;ERROR_INTERNO", respuesta);
    }

    @Test
    @DisplayName("RD-08 · Registrar dos veces la misma operación lanza IllegalStateException")
    void registrarDosVeces() {
        // Ejecutar y comprobar
        assertThrows(IllegalStateException.class,
                () -> OperacionesPacientes.registrar(manejador, servicioConBaseDeDatosCaida()));
    }

    @Test
    @DisplayName("RD-09 · COMPROBAR_PACIENTE de un paciente activo y de un DNI inexistente")
    void comprobarPaciente() {
        // Preparar
        manejador.atender(Protocolo.peticionAlta(p0()));
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("OK;ACTIVO", manejador.atender(Protocolo.peticionComprobar("12345678Z"))),
                () -> assertEquals("ERROR;PACIENTE_NO_ENCONTRADO",
                        manejador.atender(Protocolo.peticionComprobar("87654321X"))));
    }

    @Test
    @DisplayName("RD-10 · Buscar, modificar y dar de baja por el protocolo responden OK con el paciente")
    void buscarModificarYBaja() {
        // Preparar
        manejador.atender(Protocolo.peticionAlta(p0()));
        Paciente cambiado = new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "699888777", "maria.perez@example.com", "C/ Toledo 3, Ciudad Real", null);
        // Ejecutar
        String buscar = manejador.atender(Protocolo.peticionBuscar("12345678Z"));
        String modificar = manejador.atender(Protocolo.peticionModificar(cambiado));
        String baja = manejador.atender(Protocolo.peticionBaja("12345678Z"));
        // Comprobar
        assertAll(
                () -> assertEquals(Protocolo.respuestaOk(p0()), buscar),
                () -> assertEquals(Protocolo.respuestaOk(cambiado), modificar),
                () -> assertEquals(Protocolo.respuestaOk(cambiado.conEstado(EstadoPaciente.BAJA)), baja));
    }
}

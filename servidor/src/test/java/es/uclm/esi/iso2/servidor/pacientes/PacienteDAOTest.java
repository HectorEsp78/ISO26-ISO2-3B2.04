package es.uclm.esi.iso2.servidor.pacientes;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

/**
 * Casos PD-01 a PD-09 del plan de pruebas del CU12 (docs/pruebas/CU12).
 */
class PacienteDAOTest {

    private String url;
    private PacienteDAO dao;

    @BeforeEach
    void setUp() {
        url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        FabricaConexiones conexiones = FabricaConexiones.jdbc(url, "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        dao = new PacienteDAO(conexiones);
    }

    @AfterEach
    void tearDown() {
        dao = null;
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
    @DisplayName("PD-01 · Un paciente insertado se recupera igual por su DNI")
    void insertarYBuscar() {
        // Preparar
        dao.insertar(p0());
        // Ejecutar
        Optional<Paciente> encontrado = dao.buscar("12345678Z");
        // Comprobar
        assertEquals(Optional.of(p0()), encontrado);
    }

    @Test
    @DisplayName("PD-02 · Los campos opcionales vacíos vuelven como cadena vacía, nunca null")
    void opcionalesVacios() {
        // Preparar
        Paciente p = new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "", "",
                "611222333", "", "", EstadoPaciente.ACTIVO);
        dao.insertar(p);
        // Ejecutar
        Paciente leido = dao.buscar("12345678Z").orElseThrow();
        // Comprobar
        assertAll(
                () -> assertEquals("", leido.fechaNacimiento()),
                () -> assertEquals("", leido.sexo()),
                () -> assertEquals("", leido.correo()),
                () -> assertEquals("", leido.direccion()));
    }

    @Test
    @DisplayName("PD-03 · Insertar dos veces el mismo DNI: DNI duplicado")
    void insertarDniDuplicado() {
        // Preparar
        dao.insertar(p0());
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class, () -> dao.insertar(p0()));
        // Comprobar
        assertEquals(CodigoError.DNI_DUPLICADO, e.codigo());
    }

    @Test
    @DisplayName("PD-04 · Insertar otro paciente con la misma tarjeta: tarjeta duplicada")
    void insertarTarjetaDuplicada() {
        // Preparar
        dao.insertar(p0());
        Paciente p = new Paciente(p1().dni(), p0().tarjetaSanitaria(), "Juan", "López Ruiz", "", "",
                "722333444", "", "", EstadoPaciente.ACTIVO);
        // Ejecutar
        PacienteException e = assertThrows(PacienteException.class, () -> dao.insertar(p));
        // Comprobar
        assertEquals(CodigoError.TARJETA_DUPLICADA, e.codigo());
    }

    @Test
    @DisplayName("PD-05 · Buscar un DNI que no existe devuelve un Optional vacío")
    void buscarInexistente() {
        // Ejecutar
        Optional<Paciente> encontrado = dao.buscar("87654321X");
        // Comprobar
        assertTrue(encontrado.isEmpty());
    }

    @Test
    @DisplayName("PD-06 · La tarjeta de un paciente no cuenta como usada por él mismo, sí por otro")
    void tarjetaUsadaPorOtro() {
        // Preparar
        dao.insertar(p0());
        // Ejecutar y comprobar
        assertAll(
                () -> assertFalse(dao.tarjetaUsadaPorOtro(p0().tarjetaSanitaria(), p0().dni())),
                () -> assertTrue(dao.tarjetaUsadaPorOtro(p0().tarjetaSanitaria(), p1().dni())));
    }

    @Test
    @DisplayName("PD-07 · Actualizar o cambiar el estado de un paciente que no existe devuelve false")
    void actualizarInexistente() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertFalse(dao.actualizar(p1())),
                () -> assertFalse(dao.cambiarEstado(p1().dni(), EstadoPaciente.BAJA)));
    }

    @Test
    @DisplayName("PD-08 · Los datos se conservan al crear otro DAO sobre la misma base de datos (reinicio)")
    void datosSeConservan() {
        // Preparar
        dao.insertar(p0());
        PacienteDAO otro = new PacienteDAO(FabricaConexiones.jdbc(url, "sa", ""));
        // Ejecutar
        Optional<Paciente> encontrado = otro.buscar("12345678Z");
        // Comprobar
        assertEquals(Optional.of(p0()), encontrado);
    }

    @Test
    @DisplayName("PD-09 · Si la base de datos no responde, todas las operaciones lanzan ErrorPersistencia")
    void baseDeDatosCaida() {
        // Preparar
        PacienteDAO sinBaseDeDatos = new PacienteDAO(() -> {
            throw new SQLException("Base de datos no disponible", "08001");
        });
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(ErrorPersistencia.class, () -> sinBaseDeDatos.buscar("12345678Z")),
                () -> assertThrows(ErrorPersistencia.class, () -> sinBaseDeDatos.insertar(p0())),
                () -> assertThrows(ErrorPersistencia.class, () -> sinBaseDeDatos.actualizar(p0())),
                () -> assertThrows(ErrorPersistencia.class,
                        () -> sinBaseDeDatos.cambiarEstado("12345678Z", EstadoPaciente.BAJA)),
                () -> assertThrows(ErrorPersistencia.class,
                        () -> sinBaseDeDatos.tarjetaUsadaPorOtro("CMCM000000000004", "12345678Z")));
    }
}

package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.servidor.estadisticas.BaseDatosEstadisticas;
import es.uclm.esi.iso2.servidor.estadisticas.EstadisticasDAO;
import es.uclm.esi.iso2.servidor.estadisticasglobales.EstadisticasGlobalesService;
import es.uclm.esi.iso2.servidor.estadisticasglobales.UsoMedicosDAO;

import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.*;

/** Pruebas de las peticiones de CU21 (DEC-135) con el servicio real sobre H2 (DEC-093). */
class OperacionesEstadisticasGlobalesTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);

    private BaseDatosEstadisticas bd;
    private ManejadorPeticiones manejador;

    @BeforeEach
    void setUp() throws SQLException {
        bd = new BaseDatosEstadisticas();
        manejador = new ManejadorPeticiones();
        OperacionesEstadisticasGlobales.registrar(manejador, new EstadisticasGlobalesService(
                new EstadisticasDAO(bd.conexiones()), new UsoMedicosDAO(bd.conexiones()), bd.citas(),
                Clock.fixed(HOY.atTime(10, 0).atZone(ZONA).toInstant(), ZONA)));
    }

    @Test
    @DisplayName("CP-CU21-30: petición correcta de las cuatro operaciones → OK y sus campos")
    void peticionesCorrectas() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "CITADA");
        bd.cita(1, 1, 1, 1, "2026-12-05 09:00:00", 30, "PROGRAMADA");

        // Ejecutar y comprobar
        assertEquals("OK;1;1;TAC de abdomen;0;1;0;0",
                manejador.atender("ESTADISTICAS_GLOBALES_SOLICITUDES;2026-12-01;2026-12-31;"));
        assertEquals("OK;1;1;TAC de abdomen;URGENTE;1;3;3;0;0;0;0;0;0",
                manejador.atender("ESTADISTICAS_GLOBALES_ESPERAS;2026-12-01;2026-12-31;1"));
        assertEquals("OK;1;1;TAC 1;1;30",
                manejador.atender("ESTADISTICAS_GLOBALES_RECURSOS;2026-12-01;2026-12-31;"));
        assertEquals("OK;1;medico1;0;1;0;0",
                manejador.atender("ESTADISTICAS_GLOBALES_MEDICOS;2026-12-01;2026-12-31;"));
    }

    @Test
    @DisplayName("CP-CU21-31: petición con 4 argumentos → PETICION_NO_VALIDA")
    void sobraUnArgumento() {
        assertEquals("ERROR;PETICION_NO_VALIDA",
                manejador.atender("ESTADISTICAS_GLOBALES_MEDICOS;medico1;2026-12-01;2026-12-31;"));
    }

    @Test
    @DisplayName("CP-CU21-32: fecha vacía → CAMPO_OBLIGATORIO con el campo")
    void fechaVacia() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;desde",
                manejador.atender("ESTADISTICAS_GLOBALES_SOLICITUDES;;2026-12-31;"));
    }

    @Test
    @DisplayName("CP-CU21-33: fecha con formato dd/mm/aaaa → CAMPO_NO_VALIDO con el campo")
    void fechaMalFormada() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;hasta",
                manejador.atender("ESTADISTICAS_GLOBALES_ESPERAS;2026-12-01;31/12/2026;"));
    }

    @Test
    @DisplayName("CP-CU21-34: «hasta» anterior a «desde» → CAMPO_NO_VALIDO en hasta")
    void periodoInvertido() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;hasta",
                manejador.atender("ESTADISTICAS_GLOBALES_RECURSOS;2026-12-31;2026-12-01;"));
    }

    @Test
    @DisplayName("CP-CU21-35: tipo de prueba que no es un número → CAMPO_NO_VALIDO en idTipoPrueba")
    void tipoNoNumerico() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idTipoPrueba",
                manejador.atender("ESTADISTICAS_GLOBALES_MEDICOS;2026-12-01;2026-12-31;TAC"));
    }

    @Test
    @DisplayName("CP-CU21-36: la respuesta no lleva el DNI del paciente")
    void sinDatosPersonales() throws SQLException {
        // Preparar
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "PENDIENTE_DE_CITAR");

        // Ejecutar
        String[] respuestas = {
                manejador.atender("ESTADISTICAS_GLOBALES_SOLICITUDES;2026-12-01;2026-12-31;"),
                manejador.atender("ESTADISTICAS_GLOBALES_ESPERAS;2026-12-01;2026-12-31;"),
                manejador.atender("ESTADISTICAS_GLOBALES_MEDICOS;2026-12-01;2026-12-31;")};

        // Comprobar
        for (String respuesta : respuestas) {
            assertTrue(respuesta.startsWith("OK;1;"));
            assertFalse(respuesta.contains(BaseDatosEstadisticas.DNI));
        }
    }
}

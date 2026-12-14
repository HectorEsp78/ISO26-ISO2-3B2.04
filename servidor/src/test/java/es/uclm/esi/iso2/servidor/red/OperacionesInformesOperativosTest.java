package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.servidor.informesoperativos.BaseDatosInformesOperativos;
import es.uclm.esi.iso2.servidor.informesoperativos.InformeOperativoDAO;
import es.uclm.esi.iso2.servidor.informesoperativos.InformeOperativoService;

import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.*;

/** Pruebas de las peticiones de CU16 (DEC-127) con el servicio real sobre H2 (DEC-093). */
class OperacionesInformesOperativosTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);

    private BaseDatosInformesOperativos bd;
    private ManejadorPeticiones manejador;

    @BeforeEach
    void setUp() throws SQLException {
        bd = new BaseDatosInformesOperativos();
        manejador = new ManejadorPeticiones();
        OperacionesInformesOperativos.registrar(manejador, new InformeOperativoService(
                new InformeOperativoDAO(bd.conexiones()), bd.citas(),
                Clock.fixed(HOY.atTime(10, 0).atZone(ZONA).toInstant(), ZONA)));
    }

    @Test
    @DisplayName("CP-CU16-29: la respuesta no lleva el motivo libre ni el DNI que contiene")
    void sinDatosPersonales() throws SQLException {
        // Preparar
        bd.cita(1, 1, "2026-12-14 08:00:00", "CANCELADA", "Llamó 87654321X");

        // Ejecutar
        String respuesta = manejador.atender("INFORME_CANCELACIONES;2026-12-01;2026-12-31;");

        // Comprobar
        assertEquals("OK;1;1;TAC de abdomen;1;0;0;0;1", respuesta);
        assertFalse(respuesta.contains("87654321X"));
        assertFalse(respuesta.contains("Llamó"));
    }

    @Test
    @DisplayName("CP-CU16-41: petición correcta de ocupación con filtro → OK y los 6 campos del recurso")
    void ocupacionCorrecta() throws SQLException {
        // Preparar
        bd.agenda(1, 1, "2026-12-14", "ABIERTA");
        bd.franja(1, "08:00:00", "10:00:00", "DISPONIBLE");
        bd.cita(1, 1, "2026-12-14 08:30:00", "PROGRAMADA", null);

        // Ejecutar
        String respuesta = manejador.atender("INFORME_OCUPACION;2026-12-01;2026-12-31;1");

        // Comprobar
        assertEquals("OK;1;1;TAC 1;1;120;30;0", respuesta);
    }

    @Test
    @DisplayName("CP-CU16-42: informe de esperas sin datos → OK;0")
    void esperasSinDatos() {
        assertEquals("OK;0", manejador.atender("INFORME_ESPERAS;2026-12-01;2026-12-31;"));
    }

    @Test
    @DisplayName("CP-CU16-43: fecha vacía → CAMPO_OBLIGATORIO en ese campo")
    void fechaVacia() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;hasta", manejador.atender("INFORME_OCUPACION;2026-12-01;;"));
    }

    @Test
    @DisplayName("CP-CU16-44: fecha con formato dd/mm/aaaa → CAMPO_NO_VALIDO en ese campo")
    void fechaMalFormada() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;desde",
                manejador.atender("INFORME_OCUPACION;01/12/2026;2026-12-31;"));
    }

    @Test
    @DisplayName("CP-CU16-45: filtro que no es un número → CAMPO_NO_VALIDO en ese campo")
    void filtroNoNumerico() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idRecurso",
                manejador.atender("INFORME_OCUPACION;2026-12-01;2026-12-31;TAC"));
    }

    @Test
    @DisplayName("CP-CU16-46: petición con 2 argumentos → PETICION_NO_VALIDA")
    void faltaUnArgumento() {
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("INFORME_ESPERAS;2026-12-01;2026-12-31"));
    }
}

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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas cruzadas (DEC-052) de {@link OperacionesEstadisticasGlobales} para CU21.
 * Complementa {@code OperacionesEstadisticasGlobalesTest} (CP-CU21-30..36).
 */
class OperacionesEstadisticasGlobalesPruebasCU21Test {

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

    @ParameterizedTest(name = "CP-CU21-70: {0} con 2 argumentos (< 3) -> PETICION_NO_VALIDA")
    @ValueSource(strings = {
            "ESTADISTICAS_GLOBALES_SOLICITUDES",
            "ESTADISTICAS_GLOBALES_ESPERAS",
            "ESTADISTICAS_GLOBALES_RECURSOS",
            "ESTADISTICAS_GLOBALES_MEDICOS"
    })
    @DisplayName("CP-CU21-70: petición con menos de 3 argumentos devuelve PETICION_NO_VALIDA en las 4 operaciones")
    void faltanArgumentos(String operacion) {
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender(operacion + ";2026-12-01;2026-12-31"));
    }

    @Test
    @DisplayName("CP-CU21-71: hasta vacía -> CAMPO_OBLIGATORIO; desde mal formada o inexistente -> CAMPO_NO_VALIDO")
    void hastaVaciaYDesdeInvalida() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;hasta",
                manejador.atender("ESTADISTICAS_GLOBALES_MEDICOS;2026-12-01;;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;desde",
                manejador.atender("ESTADISTICAS_GLOBALES_SOLICITUDES;01/12/2026;2026-12-31;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;desde",
                manejador.atender("ESTADISTICAS_GLOBALES_RECURSOS;2026-02-30;2026-12-31;"));
    }

    @ParameterizedTest(name = "CP-CU21-72: idTipoPrueba={0} rechazado en protocolo")
    @ValueSource(strings = {"-1", "0", "999"})
    @DisplayName("CP-CU21-72: idTipoPrueba inexistente o límite inválido devuelve CAMPO_NO_VALIDO en las 4 operaciones")
    void tipoPruebaInexistenteOLimite(String idTipo) {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idTipoPrueba",
                manejador.atender("ESTADISTICAS_GLOBALES_SOLICITUDES;2026-12-01;2026-12-31;" + idTipo));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idTipoPrueba",
                manejador.atender("ESTADISTICAS_GLOBALES_ESPERAS;2026-12-01;2026-12-31;" + idTipo));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idTipoPrueba",
                manejador.atender("ESTADISTICAS_GLOBALES_RECURSOS;2026-12-01;2026-12-31;" + idTipo));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idTipoPrueba",
                manejador.atender("ESTADISTICAS_GLOBALES_MEDICOS;2026-12-01;2026-12-31;" + idTipo));
    }

    @Test
    @DisplayName("CP-CU21-73: respuesta de ESTADISTICAS_GLOBALES_RECURSOS no expone DNI del paciente (RN-07, CA-08)")
    void recursosSinDatosPersonales() throws SQLException {
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "CITADA");
        bd.cita(1, 1, 1, 1, "2026-12-05 09:00:00", 30, "PROGRAMADA");

        String respuesta = manejador.atender("ESTADISTICAS_GLOBALES_RECURSOS;2026-12-01;2026-12-31;");

        assertTrue(respuesta.startsWith("OK;1;"));
        assertFalse(respuesta.contains(BaseDatosEstadisticas.DNI));
    }
}

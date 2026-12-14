package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.*;

/** Prueba el servicio en memoria de CU24, con el reloj fijo a las 23:58:00 del 14/12/2026. */
class ServicioCopiasSeguridadEnMemoriaTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 14, 23, 58, 0);

    private ServicioCopiasSeguridadEnMemoria servicio;

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(AHORA.plusNanos(500_000_000).atZone(ZONA).toInstant(), ZONA);
        servicio = new ServicioCopiasSeguridadEnMemoria(List.of(), reloj);
    }

    @Test
    @DisplayName("CP-CU24-42: crear dos copias en el mismo segundo y listar → dos copias, la de sufijo _2 primero")
    void crearDosYListar() {
        // Ejecutar
        CopiaSeguridad primera = servicio.crearCopia();
        CopiaSeguridad segunda = servicio.crearCopia();
        List<CopiaSeguridad> copias = servicio.copias();

        // Comprobar
        assertEquals(new CopiaSeguridad("copia_radiodiagnostico_20261214_235800.sql", AHORA,
                ServicioCopiasSeguridadEnMemoria.TAMANO_SIMULADO), primera);
        assertEquals("copia_radiodiagnostico_20261214_235800_2.sql", segunda.nombre());
        assertEquals(List.of(segunda, primera), copias);
    }

    @Test
    @DisplayName("CP-CU24-61: los datos de ejemplo son dos copias, la más reciente primero")
    void datosDeEjemplo() {
        // Ejecutar
        List<CopiaSeguridad> copias = ServicioCopiasSeguridadEnMemoria.conDatosDeEjemplo().copias();

        // Comprobar
        assertEquals(2, copias.size());
        assertTrue(copias.get(0).fechaHora().isAfter(copias.get(1).fechaHora()));
    }
}

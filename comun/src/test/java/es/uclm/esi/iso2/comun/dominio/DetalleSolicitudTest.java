package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.*;

/**
 * Pruebas del detalle de una solicitud que consulta el médico en CU08.
 */
class DetalleSolicitudTest {

    private Solicitud solicitud;

    @BeforeEach
    void setUp() {
        solicitud = new Solicitud(1, "12345678Z", "medico1", 1, "Dolor torácico", "Descartar neumonía",
                Prioridad.URGENTE, LocalDateTime.of(2026, 12, 1, 9, 0), EstadoSolicitud.PENDIENTE_DE_CITAR, null);
    }

    @AfterEach
    void tearDown() {
        solicitud = null;
    }

    @Test
    @DisplayName("DS-01 No se puede crear un detalle sin solicitud")
    void sinSolicitud() {
        // Ejecutar y comprobar
        assertThrows(NullPointerException.class, () -> new DetalleSolicitud(null, "Radiografía de tórax", null, ""));
    }

    @Test
    @DisplayName("DS-02 Sin cita no hay nombre de recurso y un tipo desconocido queda vacío")
    void sinCitaNoHayRecurso() {
        // Ejecutar
        DetalleSolicitud detalle = new DetalleSolicitud(solicitud, null, null, "Sala de rayos X 1");
        // Comprobar
        assertAll(
                () -> assertFalse(detalle.tieneCita()),
                () -> assertNull(detalle.cita()),
                () -> assertEquals("", detalle.nombreRecurso()),
                () -> assertEquals("", detalle.nombreTipoPrueba()));
    }
}

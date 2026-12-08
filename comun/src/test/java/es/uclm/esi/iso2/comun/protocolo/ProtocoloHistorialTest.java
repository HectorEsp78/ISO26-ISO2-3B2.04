package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas del protocolo de CU03 (DEC-101): ida y vuelta de cada mensaje y respuestas mal formadas. */
class ProtocoloHistorialTest {

    private static final PruebaHistorial PRUEBA = new PruebaHistorial(4, "Radiografía; tórax",
            LocalDateTime.of(2026, 11, 20, 8, 0), "medico1", true);

    private static List<String> trasOk(String linea) {
        List<String> campos = Protocolo.descomponer(linea);
        assertEquals(Protocolo.OK, campos.get(0));
        return campos.subList(1, campos.size());
    }

    @Test
    @DisplayName("Peticiones: fechas en aaaa-mm-dd y vacías si no hay")
    void peticiones() {
        assertEquals("CONSULTAR_HISTORIAL;12345678Z;2026-11-01;",
                ProtocoloHistorial.peticionConsultar("12345678Z", LocalDate.of(2026, 11, 1), null));
        assertEquals("CONSULTAR_HISTORIAL;;;", ProtocoloHistorial.peticionConsultar(null, null, null));
        assertEquals("OBTENER_PRUEBA_HISTORIAL;12345678Z;4", ProtocoloHistorial.peticionObtener("12345678Z", 4));
        assertEquals("OBTENER_PRUEBA_HISTORIAL;;4", ProtocoloHistorial.peticionObtener(null, 4));
    }

    @Test
    @DisplayName("Historial: ida y vuelta, también con ';' en el tipo de prueba")
    void historialIdaYVuelta() {
        PruebaHistorial sinInforme = new PruebaHistorial(1, "Eco", LocalDateTime.of(2026, 10, 1, 9, 0), "m2", false);
        String linea = ProtocoloHistorial.respuestaHistorial(List.of(PRUEBA, sinInforme));
        assertEquals(List.of(PRUEBA, sinInforme), ProtocoloHistorial.historialDesdeCampos(trasOk(linea)));
    }

    @Test
    @DisplayName("Historial vacío: OK;0")
    void historialVacio() {
        assertEquals("OK;0", ProtocoloHistorial.respuestaHistorial(List.of()));
        assertTrue(ProtocoloHistorial.historialDesdeCampos(List.of("0")).isEmpty());
    }

    @Test
    @DisplayName("Detalle con informe: ida y vuelta")
    void detalleConInforme() {
        DetallePruebaHistorial d = new DetallePruebaHistorial(PRUEBA, "obs", "Hallazgos", "Conclusión",
                LocalDateTime.of(2026, 11, 21, 12, 30, 15));
        assertEquals(d, ProtocoloHistorial.detalleDesdeCampos(trasOk(ProtocoloHistorial.respuestaDetalle(d))));
    }

    @Test
    @DisplayName("Detalle sin informe: textos vacíos y fecha null")
    void detalleSinInforme() {
        PruebaHistorial p = new PruebaHistorial(5, "Eco", LocalDateTime.of(2026, 10, 1, 9, 0), "m2", false);
        DetallePruebaHistorial d = new DetallePruebaHistorial(p, null, null, null, null);
        DetallePruebaHistorial leido = ProtocoloHistorial.detalleDesdeCampos(
                trasOk(ProtocoloHistorial.respuestaDetalle(d)));
        assertEquals(d, leido);
        assertFalse(leido.informeDisponible());
        assertNull(leido.fechaInforme());
        assertEquals("", leido.hallazgos());
    }

    @Test
    @DisplayName("Respuestas mal formadas → IllegalArgumentException")
    void malFormadas() {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloHistorial.historialDesdeCampos(List.of()));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloHistorial.historialDesdeCampos(List.of("x")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloHistorial.historialDesdeCampos(List.of("-1")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloHistorial.historialDesdeCampos(List.of("1", "4")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloHistorial.historialDesdeCampos(
                List.of("1", "4", "Eco", "2026-11-20T08:00", "m", "quizá")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloHistorial.historialDesdeCampos(
                List.of("1", "x", "Eco", "2026-11-20T08:00", "m", "true")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloHistorial.detalleDesdeCampos(List.of("4")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloHistorial.detalleDesdeCampos(
                List.of("4", "Eco", "2026-11-20T08:00", "m", "true", "o", "h", "c", "ayer")));
    }

    @Test
    @DisplayName("Los records cambian null por cadena vacía")
    void recordsSinNulos() {
        PruebaHistorial p = new PruebaHistorial(1, null, null, null, false);
        assertEquals("", p.tipoPrueba());
        assertEquals("", p.idMedico());
    }
}

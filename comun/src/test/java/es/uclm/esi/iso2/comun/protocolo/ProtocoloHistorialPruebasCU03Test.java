package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU03 (DEC-052) sobre {@link ProtocoloHistorial}: ida y vuelta de las
 * respuestas del servidor y rechazo de las respuestas mal formadas. Casos CP-CU03-23 a 26 y 50 a 55.
 */
class ProtocoloHistorialPruebasCU03Test {

    private static final PruebaHistorial RX = new PruebaHistorial(1, "Radiografía de tórax",
            LocalDateTime.of(2026, 10, 1, 9, 0), "medico1", true);
    private static final PruebaHistorial ECO = new PruebaHistorial(2, "Ecografía abdominal",
            LocalDateTime.of(2026, 11, 15, 10, 30), "medico2", false);
    private static final PruebaHistorial TAC = new PruebaHistorial(3, "TAC craneal",
            LocalDateTime.of(2026, 11, 20, 8, 0), "medico1", true);

    /** Campos que siguen a {@code OK} en una línea de respuesta. */
    private static List<String> datos(String respuesta) {
        List<String> campos = Protocolo.descomponer(respuesta);
        assertEquals(Protocolo.OK, campos.get(0));
        return campos.subList(1, campos.size());
    }

    private static void rechazaHistorial(List<String> campos) {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloHistorial.historialDesdeCampos(campos),
                "Debía rechazarse: " + campos);
    }

    // ---- Válidos ----

    @Test
    @DisplayName("CP-CU03-23: el historial de 0 y de 3 pruebas viaja sin pérdida")
    void historialIdaYVuelta() {
        assertEquals("OK;0", ProtocoloHistorial.respuestaHistorial(List.of()));
        assertEquals(List.of(), ProtocoloHistorial.historialDesdeCampos(
                datos(ProtocoloHistorial.respuestaHistorial(List.of()))));

        List<PruebaHistorial> tres = List.of(TAC, ECO, RX);
        assertEquals(tres, ProtocoloHistorial.historialDesdeCampos(
                datos(ProtocoloHistorial.respuestaHistorial(tres))));
    }

    @Test
    @DisplayName("CP-CU03-24: un tipo de prueba y unas observaciones con ';' y '\\' viajan sin pérdida")
    void textosConSeparadores() {
        PruebaHistorial rara = new PruebaHistorial(9, "Rx; tórax \\ lateral", LocalDateTime.of(2026, 12, 1, 9, 5),
                "medico;1", true);
        assertEquals(List.of(rara), ProtocoloHistorial.historialDesdeCampos(
                datos(ProtocoloHistorial.respuestaHistorial(List.of(rara)))));

        DetallePruebaHistorial detalle = new DetallePruebaHistorial(rara, "Con ';' y \\ en medio", "a;b", "c\\d",
                LocalDateTime.of(2026, 12, 2, 10, 0));
        assertEquals(detalle, ProtocoloHistorial.detalleDesdeCampos(
                datos(ProtocoloHistorial.respuestaDetalle(detalle))));
    }

    @Test
    @DisplayName("CP-CU03-25: el detalle con y sin informe viaja sin pérdida; sin informe la fecha vuelve null")
    void detalleIdaYVuelta() {
        DetallePruebaHistorial conInforme = new DetallePruebaHistorial(RX, "Sin incidencias", "Pulmones limpios",
                "Normal", LocalDateTime.of(2026, 10, 2, 12, 0));
        assertEquals(conInforme, ProtocoloHistorial.detalleDesdeCampos(
                datos(ProtocoloHistorial.respuestaDetalle(conInforme))));

        DetallePruebaHistorial sinInforme = new DetallePruebaHistorial(ECO, "", "", "", null);
        DetallePruebaHistorial leido = ProtocoloHistorial.detalleDesdeCampos(
                datos(ProtocoloHistorial.respuestaDetalle(sinInforme)));
        assertEquals(sinInforme, leido);
        assertNull(leido.fechaInforme());
        assertEquals(ProtocoloHistorial.CAMPOS_DETALLE, ProtocoloHistorial.camposDetalle(sinInforme).size());
    }

    @Test
    @DisplayName("CP-CU03-26: peticiones con DNI y fechas null llevan los campos vacíos")
    void peticionesConNulos() {
        assertEquals("CONSULTAR_HISTORIAL;;;", ProtocoloHistorial.peticionConsultar(null, null, null));
        assertEquals("OBTENER_PRUEBA_HISTORIAL;;5", ProtocoloHistorial.peticionObtener(null, 5));
    }

    // ---- Respuestas mal formadas (aisladas) ----

    @Test
    @DisplayName("CP-CU03-50: n no numérico → IllegalArgumentException")
    void nNoNumerico() {
        rechazaHistorial(List.of("abc"));
    }

    @Test
    @DisplayName("CP-CU03-51: n negativo → IllegalArgumentException")
    void nNegativo() {
        rechazaHistorial(List.of("-1"));
    }

    @Test
    @DisplayName("CP-CU03-52: n que no cuadra con los campos recibidos → IllegalArgumentException")
    void nNoCuadra() {
        List<String> unaPrueba = ProtocoloHistorial.camposPrueba(RX);
        List<String> dicenDos = new ArrayList<>(List.of("2"));
        dicenDos.addAll(unaPrueba);
        rechazaHistorial(dicenDos);

        List<String> dicenCero = new ArrayList<>(List.of("0"));
        dicenCero.addAll(unaPrueba);
        rechazaHistorial(dicenCero);
    }

    @Test
    @DisplayName("CP-CU03-53: informeDisponible distinto de true o false → IllegalArgumentException")
    void booleanoNoValido() {
        List<String> campos = new ArrayList<>(List.of("1"));
        campos.addAll(ProtocoloHistorial.camposPrueba(RX));
        campos.set(5, "si");
        rechazaHistorial(campos);
    }

    @Test
    @DisplayName("CP-CU03-54: fecha y hora de la prueba mal escrita → IllegalArgumentException")
    void fechaHoraNoValida() {
        List<String> campos = new ArrayList<>(List.of("1"));
        campos.addAll(ProtocoloHistorial.camposPrueba(RX));
        campos.set(3, "01/10/2026 09:00");
        rechazaHistorial(campos);
    }

    @Test
    @DisplayName("CP-CU03-55: detalle con 8 y con 10 campos → IllegalArgumentException")
    void detalleConNumeroDeCamposIncorrecto() {
        List<String> nueve = ProtocoloHistorial.camposDetalle(new DetallePruebaHistorial(RX, "", "", "", null));
        assertEquals(9, nueve.size());

        List<String> ocho = new ArrayList<>(nueve);
        ocho.remove(8);
        assertThrows(IllegalArgumentException.class, () -> ProtocoloHistorial.detalleDesdeCampos(ocho));

        List<String> diez = new ArrayList<>(nueve);
        diez.add("sobra");
        assertThrows(IllegalArgumentException.class, () -> ProtocoloHistorial.detalleDesdeCampos(diez));
        assertTrue(nueve.size() == ProtocoloHistorial.CAMPOS_DETALLE);
    }
}

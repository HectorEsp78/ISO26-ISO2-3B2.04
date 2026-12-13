package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas del protocolo de CU21 (DEC-135). */
class ProtocoloEstadisticasGlobalesTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);
    private static final LineaUsoMedico UNO = new LineaUsoMedico("medico1", 1, 2, 3, 4);
    private static final LineaUsoMedico DOS = new LineaUsoMedico("medico2", 0, 0, 5, 0);

    private static List<String> datos(String respuesta) {
        return Respuesta.leer(respuesta).datos();
    }

    @Test
    @DisplayName("CP-CU21-06: petición con tipo de prueba: desde;hasta;tipo")
    void peticionConTipo() {
        assertEquals("ESTADISTICAS_GLOBALES_SOLICITUDES;2026-12-01;2026-12-31;2",
                ProtocoloEstadisticasGlobales.peticion(
                        ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_SOLICITUDES, DESDE, HASTA, 2));
    }

    @Test
    @DisplayName("CP-CU21-07: petición sin tipo de prueba: último campo vacío")
    void peticionSinTipo() {
        assertEquals("ESTADISTICAS_GLOBALES_MEDICOS;2026-12-01;2026-12-31;",
                ProtocoloEstadisticasGlobales.peticion(
                        ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_MEDICOS, DESDE, HASTA, null));
    }

    @Test
    @DisplayName("CP-CU21-08: ida y vuelta del uso por médico con 0, 1 y 2 líneas")
    void idaYVuelta() {
        for (List<LineaUsoMedico> lineas : List.of(List.<LineaUsoMedico>of(), List.of(UNO), List.of(UNO, DOS))) {
            String respuesta = ProtocoloEstadisticasGlobales.respuestaMedicos(lineas);
            assertEquals(lineas, ProtocoloEstadisticasGlobales.medicosDesdeCampos(datos(respuesta)));
        }
        assertEquals("OK;0", ProtocoloEstadisticasGlobales.respuestaMedicos(List.of()));
        assertEquals("OK;1;medico1;1;2;3;4", ProtocoloEstadisticasGlobales.respuestaMedicos(List.of(UNO)));
    }

    @Test
    @DisplayName("CP-CU21-09: un identificador de médico con «;» se conserva")
    void identificadorConPuntoYComa() {
        LineaUsoMedico raro = new LineaUsoMedico("med;ico", 1, 0, 0, 0);

        String respuesta = ProtocoloEstadisticasGlobales.respuestaMedicos(List.of(raro));

        assertEquals(List.of(raro), ProtocoloEstadisticasGlobales.medicosDesdeCampos(datos(respuesta)));
    }

    @Test
    @DisplayName("CP-CU21-10: el número de líneas no cuadra con los campos, o un número es negativo → IllegalArgumentException")
    void respuestaMalFormada() {
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloEstadisticasGlobales.medicosDesdeCampos(List.of("2", "medico1", "1", "2", "3", "4")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloEstadisticasGlobales.medicosDesdeCampos(List.of("1", "medico1", "1", "-2", "3", "4")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloEstadisticasGlobales.medicosDesdeCampos(List.of("1", "medico1", "1", "dos", "3", "4")));
    }
}

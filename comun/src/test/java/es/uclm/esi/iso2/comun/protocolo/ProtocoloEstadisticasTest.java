package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.Prioridad;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas del protocolo de CU11 (DEC-131). */
class ProtocoloEstadisticasTest {

    private static final LineaSolicitudesMedico TAC = new LineaSolicitudesMedico(1, "TAC de abdomen", 1, 2, 3, 4);
    private static final LineaSolicitudesMedico ECO = new LineaSolicitudesMedico(2, "Ecografía", 0, 0, 5, 0);
    private static final LineaEsperasMedico ESPERA = new LineaEsperasMedico(1, "TAC de abdomen", Prioridad.URGENTE,
            new DatosEspera(2, 7, 5), new DatosEspera(1, 9, 9), new DatosEspera(3, 12, 6));
    private static final LineaUsoRecurso RECURSO = new LineaUsoRecurso(1, "TAC 1", 3, 90);

    /** Los campos que siguen a OK en una respuesta. */
    private static List<String> datos(String respuesta) {
        return Respuesta.leer(respuesta).datos();
    }

    @Test
    @DisplayName("CP-CU11-15: ida y vuelta de las solicitudes con 0, 1 y 2 líneas")
    void idaYVueltaSolicitudes() {
        for (List<LineaSolicitudesMedico> lineas : List.of(List.<LineaSolicitudesMedico>of(), List.of(TAC),
                List.of(TAC, ECO))) {
            String respuesta = ProtocoloEstadisticas.respuestaSolicitudes(lineas);
            assertEquals(lineas, ProtocoloEstadisticas.solicitudesDesdeCampos(datos(respuesta)));
        }
        assertEquals("OK;0", ProtocoloEstadisticas.respuestaSolicitudes(List.of()));
        assertEquals("OK;1;1;TAC de abdomen;1;2;3;4", ProtocoloEstadisticas.respuestaSolicitudes(List.of(TAC)));
    }

    @Test
    @DisplayName("CP-CU11-16: ida y vuelta de los tiempos de espera, con los 12 campos en orden")
    void idaYVueltaEsperas() {
        String respuesta = ProtocoloEstadisticas.respuestaEsperas(List.of(ESPERA, ESPERA));

        assertEquals("OK;1;1;TAC de abdomen;URGENTE;2;7;5;1;9;9;3;12;6",
                ProtocoloEstadisticas.respuestaEsperas(List.of(ESPERA)));
        assertEquals(List.of(ESPERA, ESPERA), ProtocoloEstadisticas.esperasDesdeCampos(datos(respuesta)));
    }

    @Test
    @DisplayName("CP-CU11-17: ida y vuelta del uso de recursos")
    void idaYVueltaRecursos() {
        String respuesta = ProtocoloEstadisticas.respuestaRecursos(List.of(RECURSO));

        assertEquals("OK;1;1;TAC 1;3;90", respuesta);
        assertEquals(List.of(RECURSO), ProtocoloEstadisticas.recursosDesdeCampos(datos(respuesta)));
    }

    @Test
    @DisplayName("CP-CU11-18: petición con tipo de prueba / sin tipo de prueba (último campo vacío)")
    void peticiones() {
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 31);

        assertEquals("ESTADISTICAS_SOLICITUDES;medico1;2026-12-01;2026-12-31;2",
                ProtocoloEstadisticas.peticion(ProtocoloEstadisticas.ESTADISTICAS_SOLICITUDES, "medico1", desde,
                        hasta, 2));
        assertEquals("ESTADISTICAS_RECURSOS;medico1;2026-12-01;;",
                ProtocoloEstadisticas.peticion(ProtocoloEstadisticas.ESTADISTICAS_RECURSOS, "medico1", desde,
                        null, null));
    }

    @Test
    @DisplayName("CP-CU11-19: un nombre con «;» se conserva")
    void nombreConSeparador() {
        LineaUsoRecurso raro = new LineaUsoRecurso(4, "Sala; planta 2", 1, 15);

        String respuesta = ProtocoloEstadisticas.respuestaRecursos(List.of(raro));

        assertEquals(List.of(raro), ProtocoloEstadisticas.recursosDesdeCampos(datos(respuesta)));
    }

    @Test
    @DisplayName("CP-CU11-20: el número de líneas no cuadra con los campos → IllegalArgumentException")
    void numeroDeCamposIncorrecto() {
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloEstadisticas.recursosDesdeCampos(List.of("2", "1", "TAC 1", "3", "90")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloEstadisticas.solicitudesDesdeCampos(List.of()));
    }

    @Test
    @DisplayName("CP-CU11-21: número negativo, prioridad que no existe o número mal escrito → IllegalArgumentException")
    void valoresNoValidos() {
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloEstadisticas.recursosDesdeCampos(List.of("1", "1", "TAC 1", "-3", "90")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloEstadisticas.esperasDesdeCampos(
                List.of("1", "1", "TAC", "MUY_URGENTE", "0", "0", "0", "0", "0", "0", "0", "0", "0")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloEstadisticas.solicitudesDesdeCampos(List.of("1", "1", "TAC", "x", "0", "0", "0")));
    }
}

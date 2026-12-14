package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.GrupoMotivo;
import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Prioridad;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.*;

/** Pruebas del protocolo de CU16 (DEC-127): peticiones del cliente e informes del servidor. */
class ProtocoloInformesOperativosTest {

    private LineaOcupacion tac;
    private LineaOcupacion ecografo;
    private LineaEsperas urgente;
    private LineaEsperas ordinario;
    private LineaCancelaciones abdomen;
    private LineaCancelaciones ecografia;

    @BeforeEach
    void setUp() {
        tac = new LineaOcupacion(1, "TAC 1", 2, 180, 120, 3);
        ecografo = new LineaOcupacion(2, "Ecógrafo 1", 0, 0, 0, 0);
        urgente = new LineaEsperas(1, "TAC de abdomen", Prioridad.URGENTE,
                new DatosEspera(2, 7, 5), new DatosEspera(1, 9, 9));
        ordinario = new LineaEsperas(2, "Ecografía abdominal", Prioridad.ORDINARIO,
                new DatosEspera(0, 0, 0), new DatosEspera(3, 12, 6));
        abdomen = new LineaCancelaciones(1, "TAC de abdomen", 20, Map.of(GrupoMotivo.PACIENTE, 4,
                GrupoMotivo.MEDICO, 3, GrupoMotivo.BAJA_PACIENTE, 2, GrupoMotivo.OTROS, 1));
        ecografia = new LineaCancelaciones(2, "Ecografía abdominal", 5, Map.of());
    }

    /** Lo que lee el cliente de la línea que envía el servidor, sin el {@code OK}. */
    private static List<String> datos(String respuesta) {
        return Respuesta.leer(respuesta).datos();
    }

    private static List<LineaOcupacion> idaYVueltaOcupacion(List<LineaOcupacion> lineas) {
        return ProtocoloInformesOperativos.ocupacionDesdeCampos(
                datos(ProtocoloInformesOperativos.respuestaOcupacion(lineas)));
    }

    private static List<LineaEsperas> idaYVueltaEsperas(List<LineaEsperas> lineas) {
        return ProtocoloInformesOperativos.esperasDesdeCampos(
                datos(ProtocoloInformesOperativos.respuestaEsperas(lineas)));
    }

    private static List<LineaCancelaciones> idaYVueltaCancelaciones(List<LineaCancelaciones> lineas) {
        return ProtocoloInformesOperativos.cancelacionesDesdeCampos(
                datos(ProtocoloInformesOperativos.respuestaCancelaciones(lineas)));
    }

    @Test
    @DisplayName("CP-CU16-30: la ocupación se lee igual que se envió, con 0, 1 y 2 líneas")
    void idaYVueltaDeOcupacion() {
        assertEquals(List.of(), idaYVueltaOcupacion(List.of()));
        assertEquals(List.of(tac), idaYVueltaOcupacion(List.of(tac)));
        assertEquals(List.of(tac, ecografo), idaYVueltaOcupacion(List.of(tac, ecografo)));
    }

    @Test
    @DisplayName("CP-CU16-30: las esperas se leen igual que se enviaron, con 0, 1 y 2 líneas")
    void idaYVueltaDeEsperas() {
        assertEquals(List.of(), idaYVueltaEsperas(List.of()));
        assertEquals(List.of(urgente), idaYVueltaEsperas(List.of(urgente)));
        assertEquals(List.of(urgente, ordinario), idaYVueltaEsperas(List.of(urgente, ordinario)));
    }

    @Test
    @DisplayName("CP-CU16-30: las cancelaciones se leen igual que se enviaron, con 0, 1 y 2 líneas")
    void idaYVueltaDeCancelaciones() {
        assertEquals(List.of(), idaYVueltaCancelaciones(List.of()));
        assertEquals(List.of(abdomen), idaYVueltaCancelaciones(List.of(abdomen)));
        assertEquals(List.of(abdomen, ecografia), idaYVueltaCancelaciones(List.of(abdomen, ecografia)));
    }

    @Test
    @DisplayName("CP-CU16-31: un nombre con «;» se conserva")
    void nombreConSeparador() {
        // Preparar
        LineaOcupacion linea = new LineaOcupacion(1, "TAC 1; planta baja", 1, 120, 30, 0);

        // Ejecutar
        List<LineaOcupacion> leidas = idaYVueltaOcupacion(List.of(linea));

        // Comprobar
        assertEquals(List.of(linea), leidas);
    }

    @Test
    @DisplayName("CP-CU16-31: si el número de líneas no cuadra con los campos → IllegalArgumentException")
    void numeroDeLineasQueNoCuadra() {
        // Preparar
        List<String> campos = List.of("2", "1", "TAC 1", "2", "180", "120", "3");

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloInformesOperativos.ocupacionDesdeCampos(campos));
    }

    @Test
    @DisplayName("CP-CU16-53: la petición lleva las fechas aaaa-mm-dd y el filtro, vacío si no hay")
    void peticiones() {
        // Preparar
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 31);

        // Ejecutar
        String conFiltro = ProtocoloInformesOperativos.peticion("INFORME_OCUPACION", desde, hasta, 1);
        String sinFiltro = ProtocoloInformesOperativos.peticion("INFORME_ESPERAS", desde, hasta, null);

        // Comprobar
        assertEquals("INFORME_OCUPACION;2026-12-01;2026-12-31;1", conFiltro);
        assertEquals("INFORME_ESPERAS;2026-12-01;2026-12-31;", sinFiltro);
    }

    @Test
    @DisplayName("CP-CU16-54: los campos de cada informe viajan en el orden de la DEC-127")
    void ordenDeLosCampos() {
        assertEquals("OK;1;1;TAC 1;2;180;120;3",
                ProtocoloInformesOperativos.respuestaOcupacion(List.of(tac)));
        assertEquals("OK;1;1;TAC de abdomen;URGENTE;2;7;5;1;9;9",
                ProtocoloInformesOperativos.respuestaEsperas(List.of(urgente)));
        assertEquals("OK;1;1;TAC de abdomen;20;4;3;2;1",
                ProtocoloInformesOperativos.respuestaCancelaciones(List.of(abdomen)));
    }

    @Test
    @DisplayName("CP-CU16-55: respuesta sin campos, con un número negativo o con una prioridad que no existe → "
            + "IllegalArgumentException")
    void camposNoValidos() {
        // Preparar
        List<String> vacia = List.of();
        List<String> negativo = List.of("1", "1", "TAC 1", "2", "-180", "120", "3");
        List<String> prioridad = List.of("1", "1", "TAC de abdomen", "ALTA", "2", "7", "5", "1", "9", "9");

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloInformesOperativos.ocupacionDesdeCampos(vacia));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloInformesOperativos.ocupacionDesdeCampos(negativo));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloInformesOperativos.esperasDesdeCampos(prioridad));
    }
}

package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Prioridad;

import java.time.LocalDate;
import java.util.Optional;
import java.util.OptionalDouble;

import org.junit.jupiter.api.*;

/** Pruebas de los textos que muestra la pantalla de CU16. */
class FormatosInformesOperativosTest {

    @Test
    @DisplayName("CP-CU16-64: una fecha dd/mm/aaaa se convierte; vacía o no válida no")
    void fecha() {
        assertEquals(Optional.of(LocalDate.of(2026, 12, 1)), FormatosInformesOperativos.fecha(" 01/12/2026 "));
        assertTrue(FormatosInformesOperativos.fecha(null).isEmpty());
        assertTrue(FormatosInformesOperativos.fecha("  ").isEmpty());
        assertTrue(FormatosInformesOperativos.fecha("31/02/2026").isEmpty());
    }

    @Test
    @DisplayName("CP-CU16-65: ocupación con porcentaje, «Sin agenda» o «Sin franjas disponibles»")
    void ocupacion() {
        assertEquals("25,0 %", FormatosInformesOperativos.ocupacion(new LineaOcupacion(1, "TAC 1", 1, 120, 30, 0)));
        assertEquals("Sin agenda",
                FormatosInformesOperativos.ocupacion(new LineaOcupacion(1, "TAC 1", 0, 0, 0, 1)));
        assertEquals("Sin franjas disponibles",
                FormatosInformesOperativos.ocupacion(new LineaOcupacion(1, "TAC 1", 1, 0, 0, 0)));
    }

    @Test
    @DisplayName("CP-CU16-66: el porcentaje lleva un decimal con coma, o un guion si no hay")
    void porcentaje() {
        assertEquals("11,7 %", FormatosInformesOperativos.porcentaje(OptionalDouble.of(11.666)));
        assertEquals("—", FormatosInformesOperativos.porcentaje(OptionalDouble.empty()));
    }

    @Test
    @DisplayName("CP-CU16-67: espera media con un decimal y máxima en días, o un guion sin entradas")
    void esperas() {
        // Preparar
        DatosEspera dosEntradas = new DatosEspera(2, 7, 5);
        DatosEspera unDia = new DatosEspera(1, 1, 1);
        DatosEspera ninguna = new DatosEspera(0, 0, 0);

        // Comprobar
        assertEquals("3,5 días", FormatosInformesOperativos.esperaMedia(dosEntradas));
        assertEquals("—", FormatosInformesOperativos.esperaMedia(ninguna));
        assertEquals("5 días", FormatosInformesOperativos.esperaMaxima(dosEntradas));
        assertEquals("1 día", FormatosInformesOperativos.esperaMaxima(unDia));
        assertEquals("—", FormatosInformesOperativos.esperaMaxima(ninguna));
    }

    @Test
    @DisplayName("CP-CU16-68: nombre de cada prioridad")
    void prioridades() {
        assertEquals("Urgente", FormatosInformesOperativos.prioridad(Prioridad.URGENTE));
        assertEquals("Preferente", FormatosInformesOperativos.prioridad(Prioridad.PREFERENTE));
        assertEquals("Ordinario", FormatosInformesOperativos.prioridad(Prioridad.ORDINARIO));
    }
}

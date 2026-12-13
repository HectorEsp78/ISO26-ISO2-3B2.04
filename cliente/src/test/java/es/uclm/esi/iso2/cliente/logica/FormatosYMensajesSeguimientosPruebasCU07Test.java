package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU07 sobre {@link FormatosSeguimientos} y {@link MensajesSeguimientos}:
 * lectura de fechas y enteros del formulario (CA-08 en años bisiestos) y textos que ve el médico.
 * Casos {@code CP-CU07-120..123}.
 */
class FormatosYMensajesSeguimientosPruebasCU07Test {

    private static PrescripcionSeguimiento seguimiento(Integer max, int generadas) {
        return new PrescripcionSeguimiento(7, "12345678Z", "med1", 2, "I", "J", Prioridad.URGENTE, 3,
                UnidadPeriodicidad.MESES, LocalDate.of(2027, 1, 15), LocalDate.of(2027, 1, 15), null, max,
                generadas, LocalDateTime.of(2026, 12, 14, 9, 30), EstadoSeguimiento.ACTIVO, null, null);
    }

    @Test
    @DisplayName("CP-CU07-120: parsearFecha acepta 29/02/2028 y ISO, rechaza 29/02/2027 y textos raros, y trata vacío/nulo como vacío")
    void cp120() {
        assertEquals(Optional.of(LocalDate.of(2028, 2, 29)), FormatosSeguimientos.parsearFecha("29/02/2028"));
        assertEquals(Optional.of(LocalDate.of(2027, 1, 15)), FormatosSeguimientos.parsearFecha(" 2027-01-15 "));
        assertEquals(Optional.empty(), FormatosSeguimientos.parsearFecha("29/02/2027"));
        assertEquals(Optional.empty(), FormatosSeguimientos.parsearFecha("15-01-2027"));
        assertEquals(Optional.empty(), FormatosSeguimientos.parsearFecha(""));
        assertEquals(Optional.empty(), FormatosSeguimientos.parsearFecha(null));
    }

    @Test
    @DisplayName("CP-CU07-121: parsearEntero acepta «12» y « 7 » y rechaza «1.5», «abc», vacío y nulo")
    void cp121() {
        assertEquals(Optional.of(12), FormatosSeguimientos.parsearEntero("12"));
        assertEquals(Optional.of(7), FormatosSeguimientos.parsearEntero(" 7 "));
        assertEquals(Optional.empty(), FormatosSeguimientos.parsearEntero("1.5"));
        assertEquals(Optional.empty(), FormatosSeguimientos.parsearEntero("abc"));
        assertEquals(Optional.empty(), FormatosSeguimientos.parsearEntero(" "));
        assertEquals(Optional.empty(), FormatosSeguimientos.parsearEntero(null));
    }

    @Test
    @DisplayName("CP-CU07-122: cada código de CU07 tiene su mensaje; los genéricos y los campos desconocidos se resuelven")
    void cp122() {
        assertEquals("El campo «DNI/NIE del paciente» es obligatorio.",
                MensajesSeguimientos.mensaje(CodigoError.CAMPO_OBLIGATORIO, "dni"));
        assertEquals("Falta un dato obligatorio.", MensajesSeguimientos.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("El valor de «Motivo de finalización» no es válido.",
                MensajesSeguimientos.mensaje(CodigoError.CAMPO_NO_VALIDO, "motivo"));
        assertEquals("Alguno de los datos introducidos no es válido.",
                MensajesSeguimientos.mensaje(CodigoError.CAMPO_NO_VALIDO, " "));
        assertEquals("El valor de «campoRaro» no es válido.",
                MensajesSeguimientos.mensaje(CodigoError.CAMPO_NO_VALIDO, "campoRaro"));
        assertTrue(MensajesSeguimientos.mensaje(CodigoError.PACIENTE_NO_ENCONTRADO, null).contains("CU12"));
        assertTrue(MensajesSeguimientos.mensaje(CodigoError.PACIENTE_DE_BAJA, null).contains("baja"));
        assertTrue(MensajesSeguimientos.mensaje(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, null).contains("no existe"));
        assertTrue(MensajesSeguimientos.mensaje(CodigoError.TIPO_PRUEBA_INACTIVO, null).contains("inactivo"));
        assertTrue(MensajesSeguimientos.mensaje(CodigoError.PERIODICIDAD_NO_VALIDA, null).contains("1-365"));
        assertTrue(MensajesSeguimientos.mensaje(CodigoError.VIGENCIA_NO_VALIDA, null).contains("1-100"));
        assertTrue(MensajesSeguimientos.mensaje(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, null).contains("otro médico"));
        assertTrue(MensajesSeguimientos.mensaje(CodigoError.SEGUIMIENTO_NO_MODIFICABLE, null).contains("finalizado"));
        assertTrue(MensajesSeguimientos.mensaje(CodigoError.SIN_CONEXION, null).contains("conservado"));
        assertTrue(MensajesSeguimientos.mensaje(CodigoError.RESPUESTA_NO_VALIDA, null).contains("no es válida"));
        assertEquals("No se ha podido completar la operación (ERROR_INTERNO).",
                MensajesSeguimientos.mensaje(CodigoError.ERROR_INTERNO, null));
    }

    @Test
    @DisplayName("CP-CU07-123: formatos de fecha, periodicidad, revisiones y requisitos del tipo de prueba (CA-05)")
    void cp123() {
        assertEquals("15/01/2027", FormatosSeguimientos.fecha(LocalDate.of(2027, 1, 15)));
        assertEquals("-", FormatosSeguimientos.fecha(null));
        assertEquals("14/12/2026 09:30", FormatosSeguimientos.fechaHora(LocalDateTime.of(2026, 12, 14, 9, 30)));
        assertEquals("-", FormatosSeguimientos.fechaHora(null));
        assertEquals("Cada 3 MESES", FormatosSeguimientos.periodicidad(seguimiento(null, 0)));
        assertEquals("2 / -", FormatosSeguimientos.revisiones(seguimiento(null, 2)));
        assertEquals("2 / 5", FormatosSeguimientos.revisiones(seguimiento(5, 2)));
        assertEquals("", FormatosSeguimientos.requisitosTipoPrueba(null));
        assertEquals("Ayuno de 4 horas · Contraste: Sí · Consentimiento informado: Sí",
                FormatosSeguimientos.requisitosTipoPrueba(
                        new TipoPrueba(2, "TAC tórax", 20, "Ayuno de 4 horas", true, true, true)));
        assertEquals("Sin preparación · Contraste: No · Consentimiento informado: No",
                FormatosSeguimientos.requisitosTipoPrueba(new TipoPrueba(1, "Rx", 15)));
    }
}

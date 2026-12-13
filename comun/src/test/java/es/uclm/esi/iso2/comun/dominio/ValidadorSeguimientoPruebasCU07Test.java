package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSeguimientos;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU07 (DEC-052 / DEC-096) sobre {@link ValidadorSeguimiento}: clases de
 * equivalencia y valores límite de la prescripción (RN-01 a RN-05), del motivo de finalización
 * (RN-10) y del cálculo de la siguiente fecha (CA-08). «Hoy» es el 14/12/2026.
 * Casos {@code CP-CU07-01..41}.
 */
class ValidadorSeguimientoPruebasCU07Test {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);
    private final ValidadorSeguimiento validador = new ValidadorSeguimiento();

    /** Petición nominal válida; cada caso cambia solo el valor que prueba. */
    private static final class P {
        String medico = "med1";
        String dni = "12345678Z";
        int tipo = 2;
        String indicacion = "Control evolutivo";
        String justificacion = "Seguimiento según protocolo";
        Prioridad prioridad = Prioridad.URGENTE;
        int intervalo = 1;
        UnidadPeriodicidad unidad = UnidadPeriodicidad.DIAS;
        LocalDate primera = HOY;
        LocalDate fin = null;
        Integer max = null;

        PrescribirSeguimientoRequestDTO build() {
            return new PrescribirSeguimientoRequestDTO(medico, dni, tipo, indicacion, justificacion,
                    prioridad, intervalo, unidad, primera, fin, max);
        }
    }

    private Optional<ErrorCampo> validar(P p) {
        return validador.validarPrescripcion(p.build(), HOY);
    }

    private void sinError(P p) {
        assertEquals(Optional.empty(), validar(p));
    }

    private void error(P p, CodigoError codigo, String campo) {
        assertEquals(Optional.of(new ErrorCampo(campo, codigo)), validar(p));
    }

    // ---------------- Each Use: casos válidos ----------------

    @Test
    @DisplayName("CP-CU07-01: petición nominal válida (DNI, URGENTE, 1 día, primera revisión = hoy)")
    void cp01() {
        sinError(new P());
    }

    @Test
    @DisplayName("CP-CU07-02: NIE, médico de 1 carácter, PREFERENTE, 365 días, primera = hoy+1, fin = primera, máximo 1")
    void cp02() {
        P p = new P();
        p.dni = "X1234567L";
        p.medico = "m";
        p.prioridad = Prioridad.PREFERENTE;
        p.intervalo = 365;
        p.primera = HOY.plusDays(1);
        p.fin = p.primera;
        p.max = 1;
        sinError(p);
    }

    @Test
    @DisplayName("CP-CU07-03: médico de 20 caracteres, textos de 500, ORDINARIO, 1 semana, fin lejana, máximo 100")
    void cp03() {
        P p = new P();
        p.medico = "m".repeat(20);
        p.indicacion = "i".repeat(500);
        p.justificacion = "j".repeat(500);
        p.prioridad = Prioridad.ORDINARIO;
        p.unidad = UnidadPeriodicidad.SEMANAS;
        p.fin = HOY.plusDays(400);
        p.max = 100;
        sinError(p);
    }

    @Test
    @DisplayName("CP-CU07-04: 52 semanas (límite superior), textos de 1 carácter y máximo 50")
    void cp04() {
        P p = new P();
        p.unidad = UnidadPeriodicidad.SEMANAS;
        p.intervalo = 52;
        p.indicacion = "i";
        p.justificacion = "j";
        p.max = 50;
        sinError(p);
    }

    @Test
    @DisplayName("CP-CU07-05: 1 mes (límite inferior)")
    void cp05() {
        P p = new P();
        p.unidad = UnidadPeriodicidad.MESES;
        sinError(p);
    }

    @Test
    @DisplayName("CP-CU07-06: 60 meses (límite superior)")
    void cp06() {
        P p = new P();
        p.unidad = UnidadPeriodicidad.MESES;
        p.intervalo = 60;
        sinError(p);
    }

    @Test
    @DisplayName("CP-CU07-07: 1 año (límite inferior)")
    void cp07() {
        P p = new P();
        p.unidad = UnidadPeriodicidad.ANOS;
        sinError(p);
    }

    @Test
    @DisplayName("CP-CU07-08: 5 años (límite superior)")
    void cp08() {
        P p = new P();
        p.unidad = UnidadPeriodicidad.ANOS;
        p.intervalo = 5;
        sinError(p);
    }

    // ---------------- Inválidos aislados ----------------

    @Test
    @DisplayName("CP-CU07-09: DNI vacío → CAMPO_OBLIGATORIO en dni")
    void cp09() {
        P p = new P();
        p.dni = "";
        error(p, CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_DNI);
    }

    @Test
    @DisplayName("CP-CU07-10: DNI con formato incorrecto → CAMPO_NO_VALIDO en dni")
    void cp10() {
        P p = new P();
        p.dni = "1234";
        error(p, CodigoError.CAMPO_NO_VALIDO, ProtocoloSolicitudes.CAMPO_DNI);
    }

    @Test
    @DisplayName("CP-CU07-11: médico vacío → CAMPO_OBLIGATORIO en idMedico")
    void cp11() {
        P p = new P();
        p.medico = "";
        error(p, CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_MEDICO);
    }

    @Test
    @DisplayName("CP-CU07-12: médico de 21 caracteres (límite inválido) → CAMPO_NO_VALIDO en idMedico")
    void cp12() {
        P p = new P();
        p.medico = "m".repeat(21);
        error(p, CodigoError.CAMPO_NO_VALIDO, ProtocoloSolicitudes.CAMPO_MEDICO);
    }

    @Test
    @DisplayName("CP-CU07-13: tipo de prueba 0 (sin seleccionar) → CAMPO_OBLIGATORIO en idTipoPrueba")
    void cp13() {
        P p = new P();
        p.tipo = 0;
        error(p, CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA);
    }

    @Test
    @DisplayName("CP-CU07-14: tipo de prueba -1 → CAMPO_NO_VALIDO en idTipoPrueba")
    void cp14() {
        P p = new P();
        p.tipo = -1;
        error(p, CodigoError.CAMPO_NO_VALIDO, ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA);
    }

    @Test
    @DisplayName("CP-CU07-15: indicación clínica vacía → CAMPO_OBLIGATORIO en indicacion")
    void cp15() {
        P p = new P();
        p.indicacion = "";
        error(p, CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_INDICACION);
    }

    @Test
    @DisplayName("CP-CU07-16: indicación clínica de 501 caracteres → CAMPO_NO_VALIDO en indicacion")
    void cp16() {
        P p = new P();
        p.indicacion = "i".repeat(501);
        error(p, CodigoError.CAMPO_NO_VALIDO, ProtocoloSolicitudes.CAMPO_INDICACION);
    }

    @Test
    @DisplayName("CP-CU07-17: justificación vacía → CAMPO_OBLIGATORIO en justificacion")
    void cp17() {
        P p = new P();
        p.justificacion = "";
        error(p, CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_JUSTIFICACION);
    }

    @Test
    @DisplayName("CP-CU07-18: justificación de 501 caracteres → CAMPO_NO_VALIDO en justificacion")
    void cp18() {
        P p = new P();
        p.justificacion = "j".repeat(501);
        error(p, CodigoError.CAMPO_NO_VALIDO, ProtocoloSolicitudes.CAMPO_JUSTIFICACION);
    }

    @Test
    @DisplayName("CP-CU07-19: prioridad sin indicar → CAMPO_OBLIGATORIO en prioridad")
    void cp19() {
        P p = new P();
        p.prioridad = null;
        error(p, CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_PRIORIDAD);
    }

    @Test
    @DisplayName("CP-CU07-20: unidad de periodicidad sin indicar → CAMPO_OBLIGATORIO en unidadPeriodicidad")
    void cp20() {
        P p = new P();
        p.unidad = null;
        error(p, CodigoError.CAMPO_OBLIGATORIO, ProtocoloSeguimientos.CAMPO_UNIDAD);
    }

    private void periodicidad(int intervalo, UnidadPeriodicidad unidad) {
        P p = new P();
        p.intervalo = intervalo;
        p.unidad = unidad;
        error(p, CodigoError.PERIODICIDAD_NO_VALIDA, ProtocoloSeguimientos.CAMPO_INTERVALO);
    }

    @Test
    @DisplayName("CP-CU07-21: intervalo 0 días (límite inválido inferior) → PERIODICIDAD_NO_VALIDA")
    void cp21() {
        periodicidad(0, UnidadPeriodicidad.DIAS);
    }

    @Test
    @DisplayName("CP-CU07-22: intervalo 366 días (límite inválido superior) → PERIODICIDAD_NO_VALIDA")
    void cp22() {
        periodicidad(366, UnidadPeriodicidad.DIAS);
    }

    @Test
    @DisplayName("CP-CU07-23: intervalo 53 semanas → PERIODICIDAD_NO_VALIDA")
    void cp23() {
        periodicidad(53, UnidadPeriodicidad.SEMANAS);
    }

    @Test
    @DisplayName("CP-CU07-24: intervalo 61 meses → PERIODICIDAD_NO_VALIDA")
    void cp24() {
        periodicidad(61, UnidadPeriodicidad.MESES);
    }

    @Test
    @DisplayName("CP-CU07-25: intervalo 6 años → PERIODICIDAD_NO_VALIDA")
    void cp25() {
        periodicidad(6, UnidadPeriodicidad.ANOS);
    }

    @Test
    @DisplayName("CP-CU07-26: fecha de primera revisión sin indicar → CAMPO_OBLIGATORIO en fechaPrimeraRevision")
    void cp26() {
        P p = new P();
        p.primera = null;
        error(p, CodigoError.CAMPO_OBLIGATORIO, ProtocoloSeguimientos.CAMPO_PRIMERA_REVISION);
    }

    @Test
    @DisplayName("CP-CU07-27: primera revisión = hoy-1 (límite inválido) → VIGENCIA_NO_VALIDA en fechaPrimeraRevision")
    void cp27() {
        P p = new P();
        p.primera = HOY.minusDays(1);
        error(p, CodigoError.VIGENCIA_NO_VALIDA, ProtocoloSeguimientos.CAMPO_PRIMERA_REVISION);
    }

    @Test
    @DisplayName("CP-CU07-28: fecha fin = primera revisión - 1 (límite inválido) → VIGENCIA_NO_VALIDA en fechaFin")
    void cp28() {
        P p = new P();
        p.primera = HOY.plusDays(10);
        p.fin = p.primera.minusDays(1);
        error(p, CodigoError.VIGENCIA_NO_VALIDA, ProtocoloSeguimientos.CAMPO_FECHA_FIN);
    }

    @Test
    @DisplayName("CP-CU07-29: máximo de revisiones 0 (límite inválido) → VIGENCIA_NO_VALIDA en maxRevisiones")
    void cp29() {
        P p = new P();
        p.max = 0;
        error(p, CodigoError.VIGENCIA_NO_VALIDA, ProtocoloSeguimientos.CAMPO_MAX_REVISIONES);
    }

    @Test
    @DisplayName("CP-CU07-30: máximo de revisiones 101 (límite inválido) → VIGENCIA_NO_VALIDA en maxRevisiones")
    void cp30() {
        P p = new P();
        p.max = 101;
        error(p, CodigoError.VIGENCIA_NO_VALIDA, ProtocoloSeguimientos.CAMPO_MAX_REVISIONES);
    }

    @Test
    @DisplayName("CP-CU07-31: petición nula → CAMPO_OBLIGATORIO en dni")
    void cp31() {
        assertEquals(Optional.of(new ErrorCampo(ProtocoloSeguimientos.CAMPO_DNI, CodigoError.CAMPO_OBLIGATORIO)),
                validador.validarPrescripcion(null, HOY));
    }

    // ---------------- Motivo de finalización y cálculo de fechas ----------------

    private void motivo(String texto, Optional<ErrorCampo> esperado) {
        assertEquals(esperado, validador.validarMotivoFinalizacion(texto));
    }

    @Test
    @DisplayName("CP-CU07-32: motivo de 1 carácter (límite válido)")
    void cp32() {
        motivo("x", Optional.empty());
    }

    @Test
    @DisplayName("CP-CU07-33: motivo de 255 caracteres (límite válido)")
    void cp33() {
        motivo("x".repeat(255), Optional.empty());
    }

    @Test
    @DisplayName("CP-CU07-34: motivo vacío, solo espacios o nulo → CAMPO_OBLIGATORIO en motivo")
    void cp34() {
        Optional<ErrorCampo> esperado =
                Optional.of(new ErrorCampo(ProtocoloSeguimientos.CAMPO_MOTIVO, CodigoError.CAMPO_OBLIGATORIO));
        motivo("", esperado);
        motivo("   ", esperado);
        motivo(null, esperado);
    }

    @Test
    @DisplayName("CP-CU07-35: motivo de 256 caracteres (límite inválido) → CAMPO_NO_VALIDO en motivo")
    void cp35() {
        motivo("x".repeat(256),
                Optional.of(new ErrorCampo(ProtocoloSeguimientos.CAMPO_MOTIVO, CodigoError.CAMPO_NO_VALIDO)));
    }

    @Test
    @DisplayName("CP-CU07-36: 14/12/2026 + 10 días = 24/12/2026 y + 2 semanas = 28/12/2026")
    void cp36() {
        assertEquals(LocalDate.of(2026, 12, 24), validador.calcularSiguienteFecha(HOY, 10, UnidadPeriodicidad.DIAS));
        assertEquals(LocalDate.of(2026, 12, 28), validador.calcularSiguienteFecha(HOY, 2, UnidadPeriodicidad.SEMANAS));
    }

    @Test
    @DisplayName("CP-CU07-37 (CA-08): 31/01/2027 + 1 mes = 28/02/2027")
    void cp37() {
        assertEquals(LocalDate.of(2027, 2, 28),
                validador.calcularSiguienteFecha(LocalDate.of(2027, 1, 31), 1, UnidadPeriodicidad.MESES));
    }

    @Test
    @DisplayName("CP-CU07-38 (CA-08): 31/01/2028 + 1 mes = 29/02/2028 (año bisiesto)")
    void cp38() {
        assertEquals(LocalDate.of(2028, 2, 29),
                validador.calcularSiguienteFecha(LocalDate.of(2028, 1, 31), 1, UnidadPeriodicidad.MESES));
    }

    @Test
    @DisplayName("CP-CU07-39 (CA-08): 29/02/2028 + 1 año = 28/02/2029")
    void cp39() {
        assertEquals(LocalDate.of(2029, 2, 28),
                validador.calcularSiguienteFecha(LocalDate.of(2028, 2, 29), 1, UnidadPeriodicidad.ANOS));
    }

    @Test
    @DisplayName("CP-CU07-40: calcularSiguienteFecha con fecha base nula lanza IllegalArgumentException")
    void cp40() {
        assertThrows(IllegalArgumentException.class,
                () -> validador.calcularSiguienteFecha(null, 1, UnidadPeriodicidad.DIAS));
    }

    @Test
    @DisplayName("CP-CU07-41: calcularSiguienteFecha con intervalo 0 lanza IllegalArgumentException")
    void cp41() {
        assertThrows(IllegalArgumentException.class,
                () -> validador.calcularSiguienteFecha(HOY, 0, UnidadPeriodicidad.DIAS));
    }
}

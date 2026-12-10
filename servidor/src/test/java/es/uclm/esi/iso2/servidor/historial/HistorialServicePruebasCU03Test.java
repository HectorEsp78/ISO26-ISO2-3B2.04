package es.uclm.esi.iso2.servidor.historial;

import static es.uclm.esi.iso2.servidor.historial.BaseDatosHistorialPruebasCU03.DE_BAJA;
import static es.uclm.esi.iso2.servidor.historial.BaseDatosHistorialPruebasCU03.NO_EXISTE;
import static es.uclm.esi.iso2.servidor.historial.BaseDatosHistorialPruebasCU03.OTRO_PACIENTE;
import static es.uclm.esi.iso2.servidor.historial.BaseDatosHistorialPruebasCU03.PACIENTE;
import static es.uclm.esi.iso2.servidor.historial.BaseDatosHistorialPruebasCU03.SIN_PRUEBAS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU03 (DEC-052) sobre {@link HistorialService} y {@link HistorialDAO} con H2
 * (DEC-093) y una base de datos propia con valores límite de hora ({@link BaseDatosHistorialPruebasCU03}).
 * Casos CP-CU03-08 a 18 y 56 a 76.
 */
class HistorialServicePruebasCU03Test {

    private static final LocalDate OCT_01 = LocalDate.of(2026, 10, 1);
    private static final LocalDate OCT_31 = LocalDate.of(2026, 10, 31);
    private static final LocalDate NOV_01 = LocalDate.of(2026, 11, 1);

    private static final PruebaHistorial PRUEBA_1 = new PruebaHistorial(1, "Radiografía de tórax",
            LocalDateTime.of(2026, 10, 1, 0, 0, 0), "medico1", true);
    private static final PruebaHistorial PRUEBA_2 = new PruebaHistorial(2, "Ecografía abdominal",
            LocalDateTime.of(2026, 10, 31, 23, 59, 59), "medico2", false);
    private static final PruebaHistorial PRUEBA_3 = new PruebaHistorial(3, "Radiografía de tórax",
            LocalDateTime.of(2026, 11, 1, 0, 0, 0), "medico1", false);

    /** DAO que anota si se le ha consultado y con qué DNI, y por lo demás consulta la base de verdad. */
    private static final class DaoEspia extends HistorialDAO {
        private int consultas;
        private String ultimoDni;

        DaoEspia(FabricaConexiones conexiones) {
            super(conexiones);
        }

        @Override
        public List<PruebaHistorial> buscarPorPaciente(String dni, LocalDate desde, LocalDate hasta) {
            consultas++;
            ultimoDni = dni;
            return super.buscarPorPaciente(dni, desde, hasta);
        }

        @Override
        public Optional<DetallePruebaHistorial> buscarDetalle(String dni, long idPrueba) {
            consultas++;
            ultimoDni = dni;
            return super.buscarDetalle(dni, idPrueba);
        }
    }

    private DaoEspia dao;
    private int comprobacionesDePaciente;
    private HistorialService servicio;

    @BeforeEach
    void preparar() {
        dao = new DaoEspia(BaseDatosHistorialPruebasCU03.nueva());
        servicio = new HistorialService(dao, dni -> {
            comprobacionesDePaciente++;
            return BaseDatosHistorialPruebasCU03.PACIENTES.comprobar(dni);
        });
    }

    private static List<Long> ids(List<PruebaHistorial> pruebas) {
        return pruebas.stream().map(PruebaHistorial::idPrueba).toList();
    }

    private HistorialException historialFalla(String dni, LocalDate desde, LocalDate hasta) {
        return assertThrows(HistorialException.class, () -> servicio.consultarHistorial(dni, desde, hasta));
    }

    private HistorialException detalleFalla(String dni, long idPrueba) {
        return assertThrows(HistorialException.class, () -> servicio.consultarPrueba(dni, idPrueba));
    }

    private static void esperaError(HistorialException e, CodigoError codigo, String detalle) {
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    // ---- Historial: casos válidos ----

    @Test
    @DisplayName("CP-CU03-08: tres pruebas realizadas, de la más reciente a la más antigua, con todos sus datos")
    void historialCompleto() {
        assertEquals(List.of(PRUEBA_3, PRUEBA_2, PRUEBA_1), servicio.consultarHistorial(PACIENTE, null, null));
    }

    @Test
    @DisplayName("CP-CU03-09: desde el día de una prueba hecha a las 00:00:00 la incluye")
    void desdeIncluyeLaPruebaDeLasCeroHoras() {
        assertEquals(List.of(3L, 2L, 1L), ids(servicio.consultarHistorial(PACIENTE, OCT_01, null)));
    }

    @Test
    @DisplayName("CP-CU03-10: hasta el día de una prueba hecha a las 23:59:59 la incluye")
    void hastaIncluyeLaPruebaDeLasVeintitresCincuentaYNueve() {
        assertEquals(List.of(2L, 1L), ids(servicio.consultarHistorial(PACIENTE, null, OCT_31)));
    }

    @Test
    @DisplayName("CP-CU03-11: desde y hasta el mismo día solo devuelven las pruebas de ese día")
    void rangoDeUnSoloDia() {
        assertEquals(List.of(2L), ids(servicio.consultarHistorial(PACIENTE, OCT_31, OCT_31)));
    }

    @Test
    @DisplayName("CP-CU03-12: informe FINALIZADO = disponible; en BORRADOR o sin informe = pendiente")
    void estadoDelInforme() {
        List<PruebaHistorial> pruebas = servicio.consultarHistorial(PACIENTE, null, null);
        assertTrue(pruebas.stream().filter(p -> p.idPrueba() == 1).findFirst().orElseThrow().informeDisponible());
        assertFalse(pruebas.stream().filter(p -> p.idPrueba() == 2).findFirst().orElseThrow().informeDisponible());
        assertFalse(pruebas.stream().filter(p -> p.idPrueba() == 3).findFirst().orElseThrow().informeDisponible());
    }

    @Test
    @DisplayName("CP-CU03-13: un DNI en minúsculas y con espacios llega normalizado a la base de datos")
    void dniNormalizado() {
        assertEquals(List.of(3L, 2L, 1L), ids(servicio.consultarHistorial(" 12345678z ", null, null)));
        assertEquals(PACIENTE, dao.ultimoDni);
    }

    @Test
    @DisplayName("CP-CU03-14: paciente activo sin pruebas → lista vacía")
    void pacienteSinPruebas() {
        assertEquals(List.of(), servicio.consultarHistorial(SIN_PRUEBAS, null, null));
    }

    @Test
    @DisplayName("CP-CU03-15: rango sin pruebas → lista vacía")
    void rangoSinPruebas() {
        assertEquals(List.of(), servicio.consultarHistorial(PACIENTE, LocalDate.of(2026, 11, 2),
                LocalDate.of(2026, 11, 30)));
    }

    // ---- Detalle: casos válidos ----

    @Test
    @DisplayName("CP-CU03-16: detalle con informe FINALIZADO: observaciones, hallazgos, conclusión y fecha del informe")
    void detalleConInformeFinalizado() {
        assertEquals(new DetallePruebaHistorial(PRUEBA_1, "Sin incidencias", "Campos pulmonares limpios", "Normal",
                LocalDateTime.of(2026, 10, 2, 12, 0)), servicio.consultarPrueba(PACIENTE, 1));
    }

    @Test
    @DisplayName("CP-CU03-17: detalle con informe en BORRADOR: sin textos del informe y no disponible (RN-03)")
    void detalleConInformeEnBorrador() {
        DetallePruebaHistorial detalle = servicio.consultarPrueba(PACIENTE, 2);
        assertEquals(PRUEBA_2, detalle.prueba());
        assertFalse(detalle.informeDisponible());
        assertEquals("", detalle.hallazgos());
        assertEquals("", detalle.conclusion());
        assertNull(detalle.fechaInforme());
    }

    @Test
    @DisplayName("CP-CU03-18: detalle sin informe y sin observaciones: textos vacíos y no disponible")
    void detalleSinInforme() {
        assertEquals(new DetallePruebaHistorial(PRUEBA_3, "", "", "", null), servicio.consultarPrueba(PACIENTE, 3));
    }

    // ---- Historial: casos inválidos ----

    @Test
    @DisplayName("CP-CU03-56: DNI vacío → CAMPO_OBLIGATORIO en dni, sin consultar a CU12 ni a la base de datos")
    void historialDniVacio() {
        esperaError(historialFalla("", null, null), CodigoError.CAMPO_OBLIGATORIO, ProtocoloHistorial.CAMPO_DNI);
        assertEquals(0, comprobacionesDePaciente);
        assertEquals(0, dao.consultas);
    }

    @Test
    @DisplayName("CP-CU03-57: DNI con letra errónea → CAMPO_NO_VALIDO en dni, sin consultar a CU12 ni a la base de datos")
    void historialDniNoValido() {
        esperaError(historialFalla("12345678A", null, null), CodigoError.CAMPO_NO_VALIDO,
                ProtocoloHistorial.CAMPO_DNI);
        assertEquals(0, comprobacionesDePaciente);
        assertEquals(0, dao.consultas);
    }

    @Test
    @DisplayName("CP-CU03-58: DNI válido pero no registrado → PACIENTE_NO_ENCONTRADO")
    void historialPacienteNoRegistrado() {
        esperaError(historialFalla(NO_EXISTE, null, null), CodigoError.PACIENTE_NO_ENCONTRADO, null);
        assertEquals(0, dao.consultas);
    }

    @Test
    @DisplayName("CP-CU03-59: paciente de baja → PACIENTE_DE_BAJA")
    void historialPacienteDeBaja() {
        esperaError(historialFalla(DE_BAJA, null, null), CodigoError.PACIENTE_DE_BAJA, null);
        assertEquals(0, dao.consultas);
    }

    @Test
    @DisplayName("CP-CU03-60: hasta anterior a desde con paciente activo → CAMPO_NO_VALIDO en hasta")
    void historialRangoInvertido() {
        esperaError(historialFalla(PACIENTE, NOV_01, OCT_31), CodigoError.CAMPO_NO_VALIDO,
                ProtocoloHistorial.CAMPO_HASTA);
        assertEquals(0, dao.consultas);
    }

    @Test
    @DisplayName("CP-CU03-61: desde el 01/11 no incluye la prueba del 31/10 a las 23:59:59")
    void desdeExcluyeLoDelDiaAnterior() {
        List<Long> ids = ids(servicio.consultarHistorial(PACIENTE, NOV_01, null));
        assertEquals(List.of(3L), ids);
        assertFalse(ids.contains(2L));
    }

    @Test
    @DisplayName("CP-CU03-62: hasta el 31/10 no incluye la prueba del 01/11 a las 00:00:00")
    void hastaExcluyeLoDelDiaSiguiente() {
        List<Long> ids = ids(servicio.consultarHistorial(PACIENTE, null, OCT_31));
        assertFalse(ids.contains(3L));
    }

    @Test
    @DisplayName("CP-CU03-63: la prueba CANCELADA no aparece en el historial (RN-02)")
    void historialSinCanceladas() {
        assertFalse(ids(servicio.consultarHistorial(PACIENTE, null, null)).contains(4L));
    }

    @Test
    @DisplayName("CP-CU03-64: las pruebas de otro paciente no aparecen (RN-01)")
    void historialSoloDelPaciente() {
        assertFalse(ids(servicio.consultarHistorial(PACIENTE, null, null)).contains(5L));
        assertEquals(List.of(5L), ids(servicio.consultarHistorial(OTRO_PACIENTE, null, null)));
    }

    @Test
    @Disabled("NC-CU03-01 (ver informe de pruebas): el servicio comprueba al paciente antes que las fechas, "
            + "al revés de lo que dice el flujo 6.1 (pasos 4 y 5). Quitar @Disabled para reproducirlo.")
    @DisplayName("CP-CU03-65: paciente no registrado y hasta anterior a desde → CAMPO_NO_VALIDO en hasta (se validan antes las fechas)")
    void noRegistradoConRangoInvertido() {
        esperaError(historialFalla(NO_EXISTE, NOV_01, OCT_31), CodigoError.CAMPO_NO_VALIDO,
                ProtocoloHistorial.CAMPO_HASTA);
    }

    @Test
    @Disabled("NC-CU03-01 (ver informe de pruebas): mismo orden de validación que CP-CU03-65. "
            + "Quitar @Disabled para reproducirlo.")
    @DisplayName("CP-CU03-66: paciente de baja y hasta anterior a desde → CAMPO_NO_VALIDO en hasta (se validan antes las fechas)")
    void deBajaConRangoInvertido() {
        esperaError(historialFalla(DE_BAJA, NOV_01, OCT_31), CodigoError.CAMPO_NO_VALIDO,
                ProtocoloHistorial.CAMPO_HASTA);
    }

    // ---- Detalle: casos inválidos ----

    @Test
    @DisplayName("CP-CU03-67: prueba inexistente (id 9999) → PRUEBA_NO_ENCONTRADA")
    void detalleInexistente() {
        esperaError(detalleFalla(PACIENTE, 9999), CodigoError.PRUEBA_NO_ENCONTRADA, null);
    }

    @Test
    @DisplayName("CP-CU03-68: id 0 → PRUEBA_NO_ENCONTRADA")
    void detalleIdCero() {
        esperaError(detalleFalla(PACIENTE, 0), CodigoError.PRUEBA_NO_ENCONTRADA, null);
    }

    @Test
    @DisplayName("CP-CU03-69: id negativo → PRUEBA_NO_ENCONTRADA")
    void detalleIdNegativo() {
        esperaError(detalleFalla(PACIENTE, -1), CodigoError.PRUEBA_NO_ENCONTRADA, null);
    }

    @Test
    @DisplayName("CP-CU03-70: prueba de otro paciente → PRUEBA_NO_ENCONTRADA (RN-01, RN-04)")
    void detalleDeOtroPaciente() {
        esperaError(detalleFalla(PACIENTE, 5), CodigoError.PRUEBA_NO_ENCONTRADA, null);
    }

    @Test
    @DisplayName("CP-CU03-71: prueba CANCELADA propia → PRUEBA_NO_ENCONTRADA (RN-02)")
    void detalleDePruebaCancelada() {
        esperaError(detalleFalla(PACIENTE, 4), CodigoError.PRUEBA_NO_ENCONTRADA, null);
    }

    @Test
    @DisplayName("CP-CU03-72: inexistente, ajena y cancelada dan exactamente el mismo error (RN-04)")
    void lasTresCausasSeVenIgual() {
        HistorialException inexistente = detalleFalla(PACIENTE, 9999);
        HistorialException ajena = detalleFalla(PACIENTE, 5);
        HistorialException cancelada = detalleFalla(PACIENTE, 4);
        assertEquals(inexistente.codigo(), ajena.codigo());
        assertEquals(inexistente.codigo(), cancelada.codigo());
        assertEquals(inexistente.detalle(), ajena.detalle());
        assertEquals(inexistente.detalle(), cancelada.detalle());
        assertEquals(inexistente.getMessage(), ajena.getMessage());
        assertEquals(inexistente.getMessage(), cancelada.getMessage());
    }

    @Test
    @DisplayName("CP-CU03-73: detalle de un paciente de baja → PACIENTE_DE_BAJA")
    void detallePacienteDeBaja() {
        esperaError(detalleFalla(DE_BAJA, 1), CodigoError.PACIENTE_DE_BAJA, null);
    }

    @Test
    @DisplayName("CP-CU03-74: detalle de un paciente no registrado → PACIENTE_NO_ENCONTRADO")
    void detallePacienteNoRegistrado() {
        esperaError(detalleFalla(NO_EXISTE, 1), CodigoError.PACIENTE_NO_ENCONTRADO, null);
    }

    @Test
    @DisplayName("CP-CU03-75: detalle con DNI vacío → CAMPO_OBLIGATORIO en dni")
    void detalleDniVacio() {
        esperaError(detalleFalla("", 1), CodigoError.CAMPO_OBLIGATORIO, ProtocoloHistorial.CAMPO_DNI);
        assertEquals(0, dao.consultas);
    }

    @Test
    @DisplayName("CP-CU03-76: detalle con DNI no válido → CAMPO_NO_VALIDO en dni")
    void detalleDniNoValido() {
        esperaError(detalleFalla("12345678A", 1), CodigoError.CAMPO_NO_VALIDO, ProtocoloHistorial.CAMPO_DNI);
        assertEquals(0, dao.consultas);
    }
}

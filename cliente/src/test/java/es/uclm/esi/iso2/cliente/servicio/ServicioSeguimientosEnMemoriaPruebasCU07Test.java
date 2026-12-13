package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU07 sobre {@link ServicioSeguimientosEnMemoria} (modo demostración): debe
 * comportarse como el servidor real en reglas, ventana de antelación, finalización, filtros y orden.
 * «Hoy» es el 14/12/2026. Casos {@code CP-CU07-127..130}.
 */
class ServicioSeguimientosEnMemoriaPruebasCU07Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 14, 9, 30);
    private static final LocalDate HOY = T0.toLocalDate();

    private ServicioSeguimientosEnMemoria servicio;

    @BeforeEach
    void preparar() {
        servicio = new ServicioSeguimientosEnMemoria(Clock.fixed(T0.atZone(ZONA).toInstant(), ZONA));
    }

    private PrescribirSeguimientoRequestDTO req(String dni, int tipo, int intervalo, UnidadPeriodicidad unidad,
            LocalDate primera, LocalDate fin, Integer max) {
        return new PrescribirSeguimientoRequestDTO("med1", dni, tipo, "Indicación", "Justificación",
                Prioridad.URGENTE, intervalo, unidad, primera, fin, max);
    }

    private void assertError(CodigoError codigo, String detalle, Runnable accion) {
        ExcepcionServicioSeguimientos e = assertThrows(ExcepcionServicioSeguimientos.class, accion::run);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    @Test
    @DisplayName("CP-CU07-127: las reglas de prescripción dan los mismos códigos y campos que el servidor")
    void cp127() {
        assertError(CodigoError.PERIODICIDAD_NO_VALIDA, "intervaloPeriodicidad", () -> servicio.prescribirSeguimiento(
                req("12345678Z", 2, 0, UnidadPeriodicidad.DIAS, HOY, null, null)));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "unidadPeriodicidad", () -> servicio.prescribirSeguimiento(
                req("12345678Z", 2, 1, null, HOY, null, null)));
        assertError(CodigoError.VIGENCIA_NO_VALIDA, "fechaPrimeraRevision", () -> servicio.prescribirSeguimiento(
                req("12345678Z", 2, 1, UnidadPeriodicidad.DIAS, HOY.minusDays(1), null, null)));
        assertError(CodigoError.VIGENCIA_NO_VALIDA, "maxRevisiones", () -> servicio.prescribirSeguimiento(
                req("12345678Z", 2, 1, UnidadPeriodicidad.DIAS, HOY, null, 101)));
        assertError(CodigoError.PACIENTE_NO_ENCONTRADO, "dni", () -> servicio.prescribirSeguimiento(
                req("11111111H", 2, 1, UnidadPeriodicidad.DIAS, HOY, null, null)));
        assertError(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, "idTipoPrueba", () -> servicio.prescribirSeguimiento(
                req("12345678Z", 99, 1, UnidadPeriodicidad.DIAS, HOY, null, null)));
        assertEquals(0, servicio.buscarSeguimientos("med1", null).size());
    }

    @Test
    @DisplayName("CP-CU07-128: primera revisión dentro de la ventana de 15 días genera el ciclo 1; fuera de ella no")
    void cp128() {
        PrescripcionSeguimiento fuera = servicio.prescribirSeguimiento(
                req("12345678Z", 2, 1, UnidadPeriodicidad.MESES, HOY.plusDays(16), null, null));
        assertEquals(0, fuera.revisionesGeneradas());
        assertEquals(HOY.plusDays(16), fuera.fechaProximaRevision());
        assertEquals(0, servicio.obtenerDetalle("med1", fuera.id()).ciclos().size());

        PrescripcionSeguimiento limite = servicio.prescribirSeguimiento(
                req("12345678Z", 2, 1, UnidadPeriodicidad.MESES, HOY.plusDays(15), null, null));
        assertEquals(1, limite.revisionesGeneradas());
        assertEquals(HOY.plusDays(15).plusMonths(1), limite.fechaProximaRevision());
        assertEquals(1, servicio.obtenerDetalle("med1", limite.id()).ciclos().size());

        PrescripcionSeguimiento unica = servicio.prescribirSeguimiento(
                req("12345678Z", 2, 1, UnidadPeriodicidad.MESES, HOY, null, 1));
        assertEquals(EstadoSeguimiento.FINALIZADO, unica.estado());
        assertEquals("Límite de seguimiento alcanzado", unica.motivoFinalizacion());
        assertNull(unica.fechaProximaRevision());

        PrescripcionSeguimiento porFecha = servicio.prescribirSeguimiento(
                req("12345678Z", 2, 10, UnidadPeriodicidad.DIAS, HOY, HOY.plusDays(5), null));
        assertEquals(EstadoSeguimiento.FINALIZADO, porFecha.estado());
    }

    @Test
    @DisplayName("CP-CU07-129: finalizar un seguimiento ajeno, ya finalizado o con motivo no válido da los mismos códigos que el servidor")
    void cp129() {
        PrescripcionSeguimiento s = servicio.prescribirSeguimiento(
                req("12345678Z", 2, 1, UnidadPeriodicidad.MESES, HOY.plusDays(40), null, null));
        assertError(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, "idSeguimiento", () -> servicio.finalizarSeguimiento(
                new FinalizarSeguimientoRequestDTO("otro", s.id(), "x")));
        assertError(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, "idSeguimiento", () -> servicio.finalizarSeguimiento(
                new FinalizarSeguimientoRequestDTO("med1", 999, "x")));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "motivo", () -> servicio.finalizarSeguimiento(
                new FinalizarSeguimientoRequestDTO("med1", s.id(), " ")));
        assertError(CodigoError.CAMPO_NO_VALIDO, "motivo", () -> servicio.finalizarSeguimiento(
                new FinalizarSeguimientoRequestDTO("med1", s.id(), "m".repeat(256))));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idSeguimiento", () -> servicio.finalizarSeguimiento(null));

        PrescripcionSeguimiento f = servicio.finalizarSeguimiento(
                new FinalizarSeguimientoRequestDTO("med1", s.id(), " Alta "));
        assertEquals(EstadoSeguimiento.FINALIZADO, f.estado());
        assertEquals("Alta", f.motivoFinalizacion());
        assertEquals(T0, f.fechaFinalizacion());
        assertError(CodigoError.SEGUIMIENTO_NO_MODIFICABLE, "idSeguimiento", () -> servicio.finalizarSeguimiento(
                new FinalizarSeguimientoRequestDTO("med1", s.id(), "Otra vez")));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idMedico", () -> servicio.buscarSeguimientos("", null));
    }

    @Test
    @DisplayName("CP-CU07-130: filtros por médico, DNI, tipo y estado y orden ACTIVOS por próxima revisión y FINALIZADOS por finalización")
    void cp130() {
        ServicioSeguimientosEnMemoria ej = ServicioSeguimientosEnMemoria.conDatosDeEjemplo();
        List<PrescripcionSeguimiento> todos = ej.buscarSeguimientos("MED-001", null);
        assertEquals(2, todos.size());
        assertTrue(todos.get(0).fechaProximaRevision().isBefore(todos.get(1).fechaProximaRevision()));
        assertEquals(List.of(), ej.buscarSeguimientos("OTRO", null));
        String dni = todos.get(1).dniPaciente();
        assertEquals(List.of(todos.get(1)), ej.buscarSeguimientos("MED-001", new FiltroSeguimientosDTO(dni, null, null)));
        assertEquals(List.of(todos.get(0)), ej.buscarSeguimientos("MED-001",
                new FiltroSeguimientosDTO(null, todos.get(0).idTipoPrueba(), EstadoSeguimiento.ACTIVO)));
        assertEquals(List.of(), ej.buscarSeguimientos("MED-001",
                new FiltroSeguimientosDTO(null, null, EstadoSeguimiento.FINALIZADO)));

        ej.finalizarSeguimiento(new FinalizarSeguimientoRequestDTO("MED-001", todos.get(0).id(), "Alta"));
        List<PrescripcionSeguimiento> trasFinalizar = ej.buscarSeguimientos("MED-001", null);
        assertEquals(EstadoSeguimiento.ACTIVO, trasFinalizar.get(0).estado());
        assertEquals(EstadoSeguimiento.FINALIZADO, trasFinalizar.get(1).estado());
        assertEquals(todos.get(0).id(), trasFinalizar.get(1).id());
    }
}

package es.uclm.esi.iso2.servidor.seguimientos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoRevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.RevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.SeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConsultaSeguimientosServiceTest {

    private static final String DNI = "12345678Z";
    private static final LocalDate HOY = LocalDate.of(2026, 12, 13);
    private static final Clock RELOJ = Clock.fixed(
            LocalDateTime.of(2026, 12, 13, 10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final List<Recurso> RECURSOS = List.of(new Recurso(2, "Sala 1"));

    private final DaoFalso dao = new DaoFalso();

    @Test
    @DisplayName("CP-CU05-13: ciclo vigente futuro sin cita -> SIN_CITA")
    void revisionFuturaSinCita() {
        PrescripcionSeguimiento p = prescripcion(1, EstadoSeguimiento.ACTIVO, LocalDate.of(2026, 1, 1));
        dao.datos.put(1L, datos(List.of(revision(2, HOY.plusDays(10), EstadoSolicitud.PENDIENTE_DE_CITAR, null))));
        SeguimientoPaciente s = servicio(EstadoPaciente.ACTIVO, List.of(p)).listar(DNI).get(0);
        assertEquals(EstadoRevisionSeguimiento.SIN_CITA, s.estadoRevision());
        assertEquals(HOY.plusDays(10), s.fechaProximaRevisionMostrada());
        assertNull(s.citaProximaRevision());
    }

    @Test
    @DisplayName("CP-CU05-12: ciclo vigente pasado sin cita -> PENDIENTE_DE_CITA")
    void revisionPasadaSinCita() {
        PrescripcionSeguimiento p = prescripcion(1, EstadoSeguimiento.ACTIVO, LocalDate.of(2026, 1, 1));
        dao.datos.put(1L, datos(List.of(revision(2, HOY.minusDays(1), EstadoSolicitud.PENDIENTE_DE_CITAR, null))));
        SeguimientoPaciente s = servicio(EstadoPaciente.ACTIVO, List.of(p)).listar(DNI).get(0);
        assertEquals(EstadoRevisionSeguimiento.PENDIENTE_DE_CITA, s.estadoRevision());
    }

    @Test
    @DisplayName("CP-CU05-11/21: cita PROGRAMADA -> CON_CITA con fecha, hora y recurso")
    void revisionConCitaProgramada() {
        PrescripcionSeguimiento p = prescripcion(1, EstadoSeguimiento.ACTIVO, LocalDate.of(2026, 1, 1));
        Cita cita = cita(5, LocalDateTime.of(2026, 12, 20, 9, 0), EstadoCita.PROGRAMADA);
        dao.datos.put(1L, datos(List.of(revision(2, HOY.plusDays(7), EstadoSolicitud.CITADA, cita))));
        SeguimientoPaciente s = servicio(EstadoPaciente.ACTIVO, List.of(p)).listar(DNI).get(0);
        assertEquals(EstadoRevisionSeguimiento.CON_CITA, s.estadoRevision());
        assertNotNull(s.citaProximaRevision());
        assertEquals(5L, s.citaProximaRevision().idCita());
        assertEquals("Sala 1", s.citaProximaRevision().recurso());
    }

    @Test
    @DisplayName("CP-CU05-14: ACTIVO sin ciclos -> NO_GENERADA con fechaProximaRevision de CU07")
    void sinRevisionesActivo() {
        PrescripcionSeguimiento p = prescripcion(1, EstadoSeguimiento.ACTIVO, LocalDate.of(2027, 2, 1));
        dao.datos.put(1L, datos(List.of()));
        SeguimientoPaciente s = servicio(EstadoPaciente.ACTIVO, List.of(p)).listar(DNI).get(0);
        assertEquals(EstadoRevisionSeguimiento.NO_GENERADA, s.estadoRevision());
        assertEquals(LocalDate.of(2027, 2, 1), s.fechaProximaRevisionMostrada());
    }

    @Test
    @DisplayName("CP-CU05-15: FINALIZADO -> FINALIZADO sin próxima revisión pendiente")
    void finalizado() {
        PrescripcionSeguimiento p = prescripcion(1, EstadoSeguimiento.FINALIZADO, LocalDate.of(2026, 1, 1));
        dao.datos.put(1L, datos(List.of(revision(2, HOY, EstadoSolicitud.CANCELADA, null))));
        SeguimientoPaciente s = servicio(EstadoPaciente.ACTIVO, List.of(p)).listar(DNI).get(0);
        assertEquals(EstadoRevisionSeguimiento.FINALIZADO, s.estadoRevision());
        assertNull(s.citaProximaRevision());
    }

    @Test
    @DisplayName("CP-CU05-20/22/23: prevalece el ciclo de mayor número no realizado ni cancelado")
    void revisionVigenteEsLaDeMayorCiclo() {
        PrescripcionSeguimiento p = prescripcion(1, EstadoSeguimiento.ACTIVO, LocalDate.of(2026, 1, 1));
        dao.datos.put(1L, datos(List.of(
                revision(1, HOY.minusDays(30), EstadoSolicitud.CITADA,
                        cita(5, HOY.minusDays(30).atTime(9, 0), EstadoCita.PROGRAMADA)),
                revision(2, HOY.plusDays(5), EstadoSolicitud.PENDIENTE_DE_CITAR, null),
                revision(3, HOY.minusDays(1), EstadoSolicitud.REALIZADA, null))));
        SeguimientoPaciente s = servicio(EstadoPaciente.ACTIVO, List.of(p)).listar(DNI).get(0);
        assertEquals(HOY.plusDays(5), s.fechaProximaRevisionMostrada());
        assertEquals(EstadoRevisionSeguimiento.SIN_CITA, s.estadoRevision());
    }

    @Test
    @DisplayName("CP-CU05-06/07: paciente inexistente o de baja -> error de negocio")
    void pacienteNoValido() {
        ConsultaSeguimientosException noExiste = assertThrows(ConsultaSeguimientosException.class,
                () -> servicio(null, List.of()).listar(DNI));
        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, noExiste.codigo());

        ConsultaSeguimientosException baja = assertThrows(ConsultaSeguimientosException.class,
                () -> servicio(EstadoPaciente.BAJA, List.of()).listar(DNI));
        assertEquals(CodigoError.PACIENTE_DE_BAJA, baja.codigo());
    }

    @Test
    @DisplayName("CP-CU05-08: paciente sin seguimientos -> lista vacía")
    void sinSeguimientos() {
        assertTrue(servicio(EstadoPaciente.ACTIVO, List.of()).listar(DNI).isEmpty());
    }

    @Test
    @DisplayName("CP-CU05-10: ACTIVO primero por revisión y FINALIZADO después por fecha de fin")
    void ordenDelListado() {
        PrescripcionSeguimiento activo = prescripcion(1, EstadoSeguimiento.ACTIVO, LocalDate.of(2027, 1, 1));
        PrescripcionSeguimiento finalizado = new PrescripcionSeguimiento(2, DNI, "m", 1, "", "",
                Prioridad.ORDINARIO, 1, UnidadPeriodicidad.MESES, LocalDate.of(2026, 1, 1), null, null,
                null, 0, LocalDateTime.of(2026, 1, 1, 10, 0), EstadoSeguimiento.FINALIZADO, "Fin",
                LocalDateTime.of(2026, 11, 1, 10, 0));
        dao.datos.put(1L, datos(List.of()));
        dao.datos.put(2L, datos(List.of()));
        List<SeguimientoPaciente> lista = servicio(EstadoPaciente.ACTIVO, List.of(finalizado, activo)).listar(DNI);
        assertEquals(1L, lista.get(0).id());
        assertEquals(2L, lista.get(1).id());
    }

    @Test
    @DisplayName("CP-CU05-18/19: detalle propio y seguimiento ajeno o inexistente")
    void detalle() {
        PrescripcionSeguimiento p = prescripcion(1, EstadoSeguimiento.ACTIVO, LocalDate.of(2026, 1, 1));
        dao.datos.put(1L, datos(List.of(revision(2, HOY.plusDays(7), EstadoSolicitud.CITADA,
                cita(5, LocalDateTime.of(2026, 12, 20, 9, 0), EstadoCita.PROGRAMADA)))));
        DetalleSeguimientoPaciente d = servicio(EstadoPaciente.ACTIVO, List.of(p)).obtener(DNI, 1);
        assertEquals(1L, d.seguimiento().id());
        assertEquals(1, d.revisiones().size());

        ConsultaSeguimientosException ajena = assertThrows(ConsultaSeguimientosException.class,
                () -> servicio(EstadoPaciente.ACTIVO, List.of(p)).obtener(DNI, 99));
        assertEquals(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, ajena.codigo());

        ConsultaSeguimientosException idInvalido = assertThrows(ConsultaSeguimientosException.class,
                () -> servicio(EstadoPaciente.ACTIVO, List.of(p)).obtener(DNI, 0));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, idInvalido.codigo());
        assertEquals("idSeguimiento", idInvalido.detalle());
    }

    // ---- Auxiliares ----

    private ConsultaSeguimientosService servicio(EstadoPaciente estado, List<PrescripcionSeguimiento> lista) {
        return new ConsultaSeguimientosService(proxy(ISeguimientoService.class, (p, m, a) -> {
            if (m.getName().equals("listarSeguimientosPaciente")) {
                return lista;
            }
            throw new UnsupportedOperationException(m.getName());
        }), proxy(IPacienteService.class, (p, m, a) -> {
            if (m.getName().equals("comprobar")) {
                if (estado == null) {
                    throw new PacienteException(CodigoError.PACIENTE_NO_ENCONTRADO);
                }
                return estado;
            }
            throw new UnsupportedOperationException(m.getName());
        }), proxy(ICitaService.class, (p, m, a) -> {
            if (m.getName().equals("listarRecursos")) {
                return RECURSOS;
            }
            throw new UnsupportedOperationException(m.getName());
        }), dao, RELOJ);
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> tipo, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[] {tipo}, handler);
    }

    private static DatosConsultaSeguimiento datos(List<RevisionSeguimiento> revisiones) {
        return new DatosConsultaSeguimiento("TAC craneal", LocalDate.of(2026, 6, 15), revisiones);
    }

    private static PrescripcionSeguimiento prescripcion(long id, EstadoSeguimiento estado, LocalDate proxima) {
        return new PrescripcionSeguimiento(id, DNI, "medico1", 1, "Indicación", "Justificación",
                Prioridad.ORDINARIO, 6, UnidadPeriodicidad.MESES, LocalDate.of(2026, 1, 1), proxima, null,
                3, 1, LocalDateTime.of(2026, 1, 1, 10, 0), estado, null, null);
    }

    private static RevisionSeguimiento revision(int numero, LocalDate fecha, EstadoSolicitud estado, Cita cita) {
        return new RevisionSeguimiento(new CicloSeguimiento(1L, numero, fecha, 10L + numero,
                LocalDateTime.of(2026, 1, 1, 10, 0)), estado, cita, cita == null ? "" : "Sala 1");
    }

    private static Cita cita(long id, LocalDateTime inicio, EstadoCita estado) {
        return new Cita(id, DNI, 1, 2, inicio, 30, estado, "");
    }

    private static final class DaoFalso implements IConsultaSeguimientosDAO {
        private final Map<Long, DatosConsultaSeguimiento> datos = new HashMap<>();

        @Override
        public DatosConsultaSeguimiento datosSeguimiento(long idSeguimiento) {
            return datos.getOrDefault(idSeguimiento, new DatosConsultaSeguimiento("", null, List.of()));
        }

        @Override
        public List<RevisionSeguimiento> listarRevisiones(long idSeguimiento) {
            return datosSeguimiento(idSeguimiento).revisiones();
        }

        @Override
        public Optional<LocalDate> ultimaRealizacion(long idSeguimiento) {
            return Optional.ofNullable(datosSeguimiento(idSeguimiento).ultimaRealizacion());
        }

        @Override
        public String nombreTipoPrueba(int idTipoPrueba) {
            return "TAC craneal";
        }
    }
}

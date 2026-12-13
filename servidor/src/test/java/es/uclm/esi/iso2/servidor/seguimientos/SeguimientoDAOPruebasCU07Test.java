package es.uclm.esi.iso2.servidor.seguimientos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU07 sobre {@link SeguimientoDAO} con H2 en modo MySQL y los mismos scripts
 * que el servidor real (DEC-093): aislamiento por médico, filtros, orden de la lista (RN-06 / 6.2),
 * idempotencia de ciclos (RN-08) y baja lógica solo de seguimientos ACTIVOS (RN-10).
 * Casos {@code CP-CU07-67 (DAO)}, {@code 70..72} y {@code 86..89}.
 */
class SeguimientoDAOPruebasCU07Test {

    private static final AtomicInteger CONTADOR = new AtomicInteger();
    private static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 14, 9, 30);
    private static final String DNI = "12345678Z";
    private static final String OTRO_DNI = "X1234567L";

    private FabricaConexiones conexiones;
    private SeguimientoDAO dao;

    @BeforeEach
    void preparar() {
        conexiones = FabricaConexiones.jdbc("jdbc:h2:mem:seguimientos" + CONTADOR.incrementAndGet()
                + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        dao = new SeguimientoDAO(conexiones);
    }

    private PrescripcionSeguimiento activo(String medico, String dni, int tipo, LocalDate proxima) {
        return dao.crear(new PrescripcionSeguimiento(0, dni, medico, tipo, "Indicación", "Justificación",
                Prioridad.PREFERENTE, 1, UnidadPeriodicidad.MESES, proxima, proxima, null, null, 0, T0,
                EstadoSeguimiento.ACTIVO, null, null));
    }

    private List<Long> ids(List<PrescripcionSeguimiento> lista) {
        return lista.stream().map(PrescripcionSeguimiento::id).toList();
    }

    @Test
    @DisplayName("CP-CU07-70 (RN-10): cada médico solo ve sus seguimientos")
    void cp70() {
        PrescripcionSeguimiento a = activo("med1", DNI, 1, LocalDate.of(2027, 1, 10));
        PrescripcionSeguimiento b = activo("med2", DNI, 1, LocalDate.of(2027, 1, 10));
        assertEquals(List.of(a.id()), ids(dao.buscarPorMedico("med1", FiltroSeguimientosDTO.SIN_FILTROS)));
        assertEquals(List.of(b.id()), ids(dao.buscarPorMedico("med2", null)));
        assertEquals(List.of(), dao.buscarPorMedico("med3", null));
    }

    @Test
    @DisplayName("CP-CU07-71: filtros por DNI (con normalización), tipo de prueba, estado y combinados")
    void cp71() {
        PrescripcionSeguimiento a = activo("med1", DNI, 1, LocalDate.of(2027, 1, 10));
        PrescripcionSeguimiento b = activo("med1", OTRO_DNI, 2, LocalDate.of(2027, 1, 11));
        PrescripcionSeguimiento c = activo("med1", DNI, 2, LocalDate.of(2027, 1, 12));
        dao.marcarFinalizado(c.id(), "Alta", T0);

        assertEquals(3, dao.buscarPorMedico("med1", FiltroSeguimientosDTO.SIN_FILTROS).size());
        assertEquals(List.of(a.id(), c.id()), ids(dao.buscarPorMedico("med1",
                new FiltroSeguimientosDTO(" 12345678z ", null, null))).stream().sorted().toList());
        assertEquals(List.of(b.id()), ids(dao.buscarPorMedico("med1", new FiltroSeguimientosDTO(null, 2,
                EstadoSeguimiento.ACTIVO))));
        assertEquals(List.of(c.id()), ids(dao.buscarPorMedico("med1", new FiltroSeguimientosDTO(DNI, 2, null))));
        assertEquals(List.of(c.id()), ids(dao.buscarPorMedico("med1", new FiltroSeguimientosDTO(null, null,
                EstadoSeguimiento.FINALIZADO))));
        assertEquals(List.of(), dao.buscarPorMedico("med1", new FiltroSeguimientosDTO(OTRO_DNI, 1, null)));
        assertEquals(List.of(a.id(), c.id()), ids(dao.buscarPorPaciente(DNI)).stream().sorted().toList());
    }

    @Test
    @DisplayName("CP-CU07-72: ACTIVOS primero por próxima revisión ascendente y después FINALIZADOS por finalización descendente")
    void cp72() {
        PrescripcionSeguimiento tarde = activo("med1", DNI, 1, LocalDate.of(2027, 1, 10));
        PrescripcionSeguimiento pronto = activo("med1", DNI, 1, LocalDate.of(2027, 1, 5));
        PrescripcionSeguimiento finAntiguo = activo("med1", DNI, 1, LocalDate.of(2027, 1, 1));
        PrescripcionSeguimiento finReciente = activo("med1", DNI, 1, LocalDate.of(2027, 1, 2));
        dao.marcarFinalizado(finAntiguo.id(), "Alta", T0.plusDays(1));
        dao.marcarFinalizado(finReciente.id(), "Alta", T0.plusDays(5));
        assertEquals(List.of(pronto.id(), tarde.id(), finReciente.id(), finAntiguo.id()),
                ids(dao.buscarPorMedico("med1", null)));
    }

    @Test
    @DisplayName("CP-CU07-67 (DAO): buscarActivosHasta incluye el límite y excluye FINALIZADOS y fechas posteriores")
    void cp67Dao() {
        PrescripcionSeguimiento dentro = activo("med1", DNI, 1, LocalDate.of(2026, 12, 29));
        activo("med1", DNI, 1, LocalDate.of(2026, 12, 30));
        PrescripcionSeguimiento fin = activo("med1", DNI, 1, LocalDate.of(2026, 12, 20));
        dao.marcarFinalizado(fin.id(), "Alta", T0);
        assertEquals(List.of(dentro.id()), ids(dao.buscarActivosHasta(LocalDate.of(2026, 12, 29))));
    }

    @Test
    @DisplayName("CP-CU07-86: guardar y leer un seguimiento con opcionales nulos y otro con todos los campos")
    void cp86() {
        PrescripcionSeguimiento minimo = activo("med1", DNI, 1, LocalDate.of(2027, 1, 10));
        assertTrue(minimo.id() > 0);
        assertEquals(minimo, dao.buscarPorId(minimo.id()).orElseThrow());
        assertNull(dao.buscarPorId(minimo.id()).orElseThrow().fechaFin());
        assertNull(dao.buscarPorId(minimo.id()).orElseThrow().maxRevisiones());

        PrescripcionSeguimiento completo = dao.crear(new PrescripcionSeguimiento(0, OTRO_DNI, "med2", 3,
                "i".repeat(500), "j".repeat(500), Prioridad.URGENTE, 52, UnidadPeriodicidad.SEMANAS,
                LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 10), LocalDate.of(2027, 12, 31), 100, 0, T0,
                EstadoSeguimiento.ACTIVO, null, null));
        assertEquals(completo, dao.buscarPorId(completo.id()).orElseThrow());
        assertTrue(dao.buscarPorId(9999).isEmpty());
    }

    @Test
    @DisplayName("CP-CU07-87 (RN-08): registrar dos veces el mismo ciclo falla; existeCiclo y listarCiclos reflejan lo registrado")
    void cp87() {
        PrescripcionSeguimiento s = activo("med1", DNI, 1, LocalDate.of(2027, 1, 10));
        assertFalse(dao.existeCiclo(s.id(), 1));
        dao.registrarCiclo(new CicloSeguimiento(s.id(), 2, LocalDate.of(2027, 2, 10), 12, T0));
        dao.registrarCiclo(new CicloSeguimiento(s.id(), 1, LocalDate.of(2027, 1, 10), 11, T0));
        assertTrue(dao.existeCiclo(s.id(), 1));
        assertThrows(ErrorPersistencia.class,
                () -> dao.registrarCiclo(new CicloSeguimiento(s.id(), 1, LocalDate.of(2027, 1, 10), 13, T0)));
        assertEquals(List.of(1, 2), dao.listarCiclos(s.id()).stream().map(CicloSeguimiento::numeroCiclo).toList());
        assertEquals(List.of(), dao.listarCiclos(9999));
    }

    @Test
    @DisplayName("CP-CU07-88 (RN-10): actualizarAvance y marcarFinalizado solo modifican seguimientos ACTIVOS")
    void cp88() {
        PrescripcionSeguimiento s = activo("med1", DNI, 1, LocalDate.of(2027, 1, 10));
        assertTrue(dao.actualizarAvance(s.id(), 1, LocalDate.of(2027, 2, 10), EstadoSeguimiento.ACTIVO, null, null));
        PrescripcionSeguimiento avanzado = dao.buscarPorId(s.id()).orElseThrow();
        assertEquals(1, avanzado.revisionesGeneradas());
        assertEquals(LocalDate.of(2027, 2, 10), avanzado.fechaProximaRevision());

        assertTrue(dao.marcarFinalizado(s.id(), "Alta", T0));
        PrescripcionSeguimiento finalizado = dao.buscarPorId(s.id()).orElseThrow();
        assertEquals(EstadoSeguimiento.FINALIZADO, finalizado.estado());
        assertNull(finalizado.fechaProximaRevision());
        assertEquals("Alta", finalizado.motivoFinalizacion());

        assertFalse(dao.marcarFinalizado(s.id(), "Otro motivo", T0.plusDays(1)));
        assertFalse(dao.actualizarAvance(s.id(), 5, LocalDate.of(2028, 1, 1), EstadoSeguimiento.ACTIVO, null, null));
        assertEquals(finalizado, dao.buscarPorId(s.id()).orElseThrow());
        assertFalse(dao.marcarFinalizado(9999, "x", T0));
    }

    @Test
    @DisplayName("CP-CU07-89: si la base de datos falla, todas las operaciones lanzan ErrorPersistencia")
    void cp89() {
        FabricaConexiones rota = () -> {
            throw new SQLException("caída simulada");
        };
        SeguimientoDAO caido = new SeguimientoDAO(rota);
        PrescripcionSeguimiento s = new PrescripcionSeguimiento(0, DNI, "med1", 1, "i", "j", Prioridad.URGENTE, 1,
                UnidadPeriodicidad.DIAS, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), null, null, 0, T0,
                EstadoSeguimiento.ACTIVO, null, null);
        assertThrows(ErrorPersistencia.class, () -> caido.crear(s));
        assertThrows(ErrorPersistencia.class, () -> caido.buscarPorMedico("med1", null));
        assertThrows(ErrorPersistencia.class, () -> caido.buscarPorPaciente(DNI));
        assertThrows(ErrorPersistencia.class, () -> caido.buscarPorId(1));
        assertThrows(ErrorPersistencia.class, () -> caido.buscarActivosHasta(LocalDate.of(2027, 1, 1)));
        assertThrows(ErrorPersistencia.class, () -> caido.existeCiclo(1, 1));
        assertThrows(ErrorPersistencia.class,
                () -> caido.registrarCiclo(new CicloSeguimiento(1, 1, LocalDate.of(2027, 1, 1), 1, T0)));
        assertThrows(ErrorPersistencia.class, () -> caido.listarCiclos(1));
        assertThrows(ErrorPersistencia.class,
                () -> caido.actualizarAvance(1, 1, null, EstadoSeguimiento.ACTIVO, null, null));
        assertThrows(ErrorPersistencia.class, () -> caido.marcarFinalizado(1, "x", T0));
        assertThrows(ErrorPersistencia.class, () -> caido.eliminar(1));
    }

    @Test
    @DisplayName("CP-CU07-134 (DAO): eliminar borra el seguimiento y sus ciclos y devuelve false si no existe")
    void cp134Dao() {
        PrescripcionSeguimiento s = activo("med1", DNI, 1, LocalDate.of(2027, 1, 10));
        dao.registrarCiclo(new CicloSeguimiento(s.id(), 1, LocalDate.of(2027, 1, 10), 11, T0));
        assertTrue(dao.eliminar(s.id()));
        assertTrue(dao.buscarPorId(s.id()).isEmpty());
        assertEquals(List.of(), dao.listarCiclos(s.id()));
        assertFalse(dao.eliminar(s.id()));
    }
}

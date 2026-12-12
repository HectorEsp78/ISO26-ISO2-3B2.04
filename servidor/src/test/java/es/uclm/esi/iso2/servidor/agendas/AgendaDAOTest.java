package es.uclm.esi.iso2.servidor.agendas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.EstadoAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AgendaDAOTest {

    private FabricaConexiones conexiones;
    private AgendaDAO dao;

    @BeforeEach
    void setUp() {
        conexiones = BaseDatosAgendas.nueva();
        dao = new AgendaDAO(conexiones);
    }

    private static LocalDate dia(int dia) {
        return LocalDate.of(2026, 12, dia);
    }

    private static Agenda agenda(int recurso, LocalDate fecha, String observaciones) {
        return new Agenda(0, recurso, fecha, LocalTime.of(8, 0), LocalTime.of(20, 0), EstadoAgenda.ABIERTA,
                observaciones, List.of());
    }

    private static FranjaAgenda franja(int horaInicio, int horaFin, EstadoFranja estado, String motivo) {
        return new FranjaAgenda(0, LocalTime.of(horaInicio, 0), LocalTime.of(horaFin, 0), estado, motivo);
    }

    private static void assertCodigo(CodigoError esperado, Runnable operacion) {
        AgendaException e = assertThrows(AgendaException.class, operacion::run);
        assertEquals(esperado, e.codigo());
    }

    private int contarFranjas(long idAgenda) throws Exception {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM franja_agenda WHERE id_agenda = ?")) {
            ps.setLong(1, idAgenda);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    @Test
    void laAgendaDeEjemploSeLeeConSusFranjas() {
        Agenda agenda = dao.buscarPorRecursoYFecha(1, dia(9)).orElseThrow();
        assertEquals(1, agenda.id());
        assertEquals("Jornada de ejemplo", agenda.observaciones());
        assertEquals(5, agenda.franjas().size());
        assertEquals(new FranjaAgenda(1, LocalTime.of(8, 0), LocalTime.of(10, 0), EstadoFranja.DISPONIBLE, ""),
                agenda.franjas().get(0));
        assertEquals(new FranjaAgenda(2, LocalTime.of(10, 0), LocalTime.of(11, 0), EstadoFranja.BLOQUEADA,
                "Mantenimiento"), agenda.franjas().get(1));
        assertEquals(agenda, dao.buscarPorId(1).orElseThrow());
    }

    @Test
    void crearDevuelveElIdYPersiste() {
        Agenda creada = dao.crear(agenda(2, dia(10), ""));
        assertTrue(creada.id() > 0);
        Agenda leida = dao.buscarPorId(creada.id()).orElseThrow();
        assertEquals(2, leida.idRecurso());
        assertEquals(dia(10), leida.fecha());
        assertEquals(EstadoAgenda.ABIERTA, leida.estado());
        assertEquals("", leida.observaciones());
        assertEquals(List.of(), leida.franjas());
    }

    @Test
    void crearGuardaLasObservaciones() {
        Agenda creada = dao.crear(agenda(2, dia(10), "Notas"));
        assertEquals("Notas", dao.buscarPorId(creada.id()).orElseThrow().observaciones());
    }

    @Test
    void crearDuplicadaLanzaAgendaYaExiste() {
        assertCodigo(CodigoError.AGENDA_YA_EXISTE, () -> dao.crear(agenda(1, dia(9), "")));
    }

    @Test
    void buscarAplicaLosFiltrosYOrdena() {
        dao.crear(agenda(2, dia(11), ""));
        dao.crear(agenda(2, dia(10), ""));
        dao.crear(agenda(3, dia(10), ""));

        assertEquals(4, dao.buscar(null, null, null).size());
        assertEquals(List.of(dia(10), dia(11)),
                dao.buscar(2, null, null).stream().map(Agenda::fecha).toList());
        assertEquals(2, dao.buscar(null, dia(10), dia(10)).size());
        assertEquals(1, dao.buscar(2, dia(11), null).size());
        assertEquals(0, dao.buscar(4, null, null).size());
    }

    @Test
    void cambiarEstadoYBorrar() {
        long id = dao.crear(agenda(2, dia(10), "")).id();
        assertTrue(dao.cambiarEstado(id, EstadoAgenda.CERRADA));
        assertEquals(EstadoAgenda.CERRADA, dao.buscarPorId(id).orElseThrow().estado());
        assertTrue(dao.borrar(id));
        assertTrue(dao.buscarPorId(id).isEmpty());
        assertFalse(dao.cambiarEstado(id, EstadoAgenda.CERRADA));
        assertFalse(dao.borrar(id));
    }

    @Test
    void borrarLaAgendaBorraSusFranjasEnCascada() throws Exception {
        long id = dao.crear(agenda(2, dia(10), "")).id();
        dao.anadirFranja(id, franja(9, 10, EstadoFranja.DISPONIBLE, ""));
        assertEquals(1, contarFranjas(id));
        assertTrue(dao.borrar(id));
        assertEquals(0, contarFranjas(id));
    }

    @Test
    void buscarFranjaPresenteYAusente() {
        long id = dao.crear(agenda(2, dia(10), "")).id();
        FranjaAgenda creada = dao.anadirFranja(id, franja(9, 10, EstadoFranja.DISPONIBLE, ""));
        assertEquals(creada, dao.buscarFranja(id, creada.id()).orElseThrow());
        assertTrue(dao.buscarFranja(id, 9999).isEmpty());
    }

    @Test
    void existeRecurso() {
        assertTrue(dao.existeRecurso(1));
        assertFalse(dao.existeRecurso(99));
    }

    @Test
    void haySolapeSinContarLaPropia() {
        long id = dao.crear(agenda(2, dia(10), "")).id();
        FranjaAgenda creada = dao.anadirFranja(id, franja(9, 10, EstadoFranja.DISPONIBLE, ""));
        assertTrue(dao.haySolape(id, 0, LocalTime.of(9, 30), LocalTime.of(10, 30)));
        assertFalse(dao.haySolape(id, 0, LocalTime.of(10, 0), LocalTime.of(11, 0)));
        assertFalse(dao.haySolape(id, creada.id(), LocalTime.of(9, 30), LocalTime.of(10, 30)));
    }

    @Test
    void anadirFranjaSolapadaLanzaFranjaSolapada() {
        long id = dao.crear(agenda(2, dia(10), "")).id();
        dao.anadirFranja(id, franja(9, 10, EstadoFranja.DISPONIBLE, ""));
        assertCodigo(CodigoError.FRANJA_SOLAPADA,
                () -> dao.anadirFranja(id, franja(9, 11, EstadoFranja.DISPONIBLE, "")));
    }

    @Test
    void modificarFranjaDevuelveSiSeHaModificado() {
        long id = dao.crear(agenda(2, dia(10), "")).id();
        FranjaAgenda creada = dao.anadirFranja(id, franja(9, 10, EstadoFranja.DISPONIBLE, ""));
        FranjaAgenda cambiada = new FranjaAgenda(creada.id(), LocalTime.of(8, 0), LocalTime.of(9, 0),
                EstadoFranja.DISPONIBLE, "");
        assertTrue(dao.modificarFranja(id, cambiada));
        assertEquals(cambiada, dao.buscarFranja(id, creada.id()).orElseThrow());
        assertFalse(dao.modificarFranja(id, new FranjaAgenda(9999, LocalTime.of(11, 0), LocalTime.of(12, 0),
                EstadoFranja.DISPONIBLE, "")));
    }

    @Test
    void modificarFranjaSolapadaLanzaFranjaSolapada() {
        long id = dao.crear(agenda(2, dia(10), "")).id();
        dao.anadirFranja(id, franja(9, 10, EstadoFranja.DISPONIBLE, ""));
        FranjaAgenda segunda = dao.anadirFranja(id, franja(10, 11, EstadoFranja.DISPONIBLE, ""));
        assertCodigo(CodigoError.FRANJA_SOLAPADA, () -> dao.modificarFranja(id,
                new FranjaAgenda(segunda.id(), LocalTime.of(9, 30), LocalTime.of(10, 30),
                        EstadoFranja.DISPONIBLE, "")));
    }
}

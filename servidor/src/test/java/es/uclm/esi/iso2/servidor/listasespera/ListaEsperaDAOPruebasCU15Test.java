package es.uclm.esi.iso2.servidor.listasespera;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU15 sobre {@link ListaEsperaDAO} con H2 en modo MySQL y los mismos scripts
 * que el servidor real (DEC-093). Comprueban el orden de la lista (RN-04), los filtros, que solo se
 * pueda modificar una entrada EN_ESPERA (RN-09) y que la retirada sea lógica (RN-08).
 * Casos {@code CP-CU15-01..07}, {@code 09..12}, {@code 20}, {@code 34}, {@code 43} y {@code 45}.
 */
class ListaEsperaDAOPruebasCU15Test {

    private static final AtomicInteger CONTADOR = new AtomicInteger();
    private static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 1, 9, 0);
    private static final String DNI = "12345678Z";
    private static final String OTRO_DNI = "X1234567L";

    private FabricaConexiones conexiones;
    private ListaEsperaDAO dao;

    @BeforeEach
    void setUp() {
        conexiones = FabricaConexiones.jdbc("jdbc:h2:mem:listaespera" + CONTADOR.incrementAndGet()
                + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        dao = new ListaEsperaDAO(conexiones);
    }

    private EntradaListaEspera nueva(long solicitud, String dni, int tipo, Prioridad prioridad, LocalDateTime fecha) {
        return dao.crear(new EntradaListaEspera(0, solicitud, dni, tipo, prioridad, fecha,
                EstadoListaEspera.EN_ESPERA, "", "", null, null, ""));
    }

    @Test
    @DisplayName("CP-CU15-09: crear una entrada devuelve el identificador generado y se puede leer con todos sus datos")
    void crearYLeer() {
        EntradaListaEspera creada = dao.crear(new EntradaListaEspera(0, 45, DNI, 5, Prioridad.URGENTE, T0,
                EstadoListaEspera.EN_ESPERA, "", "", null, null, "Paciente con dolor"));
        assertTrue(creada.id() > 0);
        assertEquals(creada, dao.buscarPorId(creada.id()).orElseThrow());
        assertEquals("Paciente con dolor", creada.observaciones());
        assertEquals(T0, creada.fechaEntrada());
    }

    @Test
    @DisplayName("CP-CU15-12: las observaciones de 500 caracteres (límite) se guardan completas y las vacías se guardan como NULL")
    void observacionesLimiteYVacias() throws SQLException {
        EntradaListaEspera larga = dao.crear(new EntradaListaEspera(0, 45, DNI, 5, Prioridad.URGENTE, T0,
                EstadoListaEspera.EN_ESPERA, "", "", null, null, "x".repeat(500)));
        assertEquals(500, dao.buscarPorId(larga.id()).orElseThrow().observaciones().length());
        EntradaListaEspera vacia = nueva(46, DNI, 1, Prioridad.ORDINARIO, T0);
        assertEquals(1, contar("lista_espera", "id = " + vacia.id() + " AND observaciones IS NULL"
                + " AND motivo_retirada IS NULL AND motivo_cambio_prioridad IS NULL"));
        assertEquals("", dao.buscarPorId(vacia.id()).orElseThrow().observaciones());
    }

    @Test
    @DisplayName("CP-CU15-09: un tipo de prueba que no existe viola la clave ajena y se informa como ErrorPersistencia")
    void crearConTipoInexistente() {
        assertThrows(ErrorPersistencia.class, () -> nueva(45, DNI, 99, Prioridad.URGENTE, T0));
    }

    @Test
    @DisplayName("CP-CU15-01: buscar sin filtros ordena por prioridad (URGENTE, PREFERENTE, ORDINARIO), después por fecha de entrada y después por id (RN-04)")
    void buscarOrdenado() {
        long ordinaria = nueva(1, DNI, 1, Prioridad.ORDINARIO, T0).id();
        long preferenteNueva = nueva(2, DNI, 1, Prioridad.PREFERENTE, T0.plusHours(3)).id();
        long urgenteNueva = nueva(3, DNI, 1, Prioridad.URGENTE, T0.plusHours(5)).id();
        long urgenteAntigua = nueva(4, DNI, 1, Prioridad.URGENTE, T0.plusHours(1)).id();
        long preferenteAntigua = nueva(5, DNI, 1, Prioridad.PREFERENTE, T0).id();
        assertEquals(List.of(urgenteAntigua, urgenteNueva, preferenteAntigua, preferenteNueva, ordinaria),
                ids(dao.buscar(FiltroListaEsperaDTO.SIN_FILTROS)));
        assertEquals(ids(dao.buscar(FiltroListaEsperaDTO.SIN_FILTROS)), ids(dao.buscar(null)));
    }

    @Test
    @DisplayName("CP-CU15-02..06: cada filtro (tipo, prioridad, estado, DNI) y su combinación devuelven solo las entradas que los cumplen")
    void buscarConFiltros() {
        long a = nueva(1, DNI, 5, Prioridad.URGENTE, T0).id();
        long b = nueva(2, OTRO_DNI, 2, Prioridad.PREFERENTE, T0).id();
        long c = nueva(3, DNI, 5, Prioridad.ORDINARIO, T0).id();
        dao.marcarRetirada(c, "Motivo", T0);
        dao.marcarAsignada(b, 9, T0);
        assertEquals(List.of(a), ids(dao.buscar(new FiltroListaEsperaDTO(null, null, EstadoListaEspera.EN_ESPERA, null))));
        assertEquals(List.of(b), ids(dao.buscar(new FiltroListaEsperaDTO(null, null, EstadoListaEspera.ASIGNADA, null))));
        assertEquals(List.of(c), ids(dao.buscar(new FiltroListaEsperaDTO(null, null, EstadoListaEspera.RETIRADA, null))));
        assertEquals(List.of(a, c), ids(dao.buscar(new FiltroListaEsperaDTO(5, null, null, null))));
        assertEquals(List.of(b), ids(dao.buscar(new FiltroListaEsperaDTO(null, Prioridad.PREFERENTE, null, null))));
        assertEquals(List.of(b), ids(dao.buscar(new FiltroListaEsperaDTO(null, null, null, OTRO_DNI))));
        assertEquals(List.of(a, c), ids(dao.buscar(new FiltroListaEsperaDTO(null, null, null, DNI))));
        assertEquals(List.of(a), ids(dao.buscar(new FiltroListaEsperaDTO(5, Prioridad.URGENTE,
                EstadoListaEspera.EN_ESPERA, DNI))));
    }

    @Test
    @DisplayName("CP-CU15-07: un filtro sin coincidencias devuelve una lista vacía (FA-04)")
    void buscarSinResultados() {
        nueva(1, DNI, 5, Prioridad.URGENTE, T0);
        assertEquals(List.of(), dao.buscar(new FiltroListaEsperaDTO(3, null, null, null)));
        assertEquals(List.of(), dao.buscar(new FiltroListaEsperaDTO(null, null, null, "99999999R")));
    }

    @Test
    @DisplayName("CP-CU15-26: buscar por identificador devuelve vacío si la entrada no existe")
    void buscarPorIdInexistente() {
        assertFalse(dao.buscarPorId(12345).isPresent());
    }

    @Test
    @DisplayName("CP-CU15-18: solo cuenta como duplicada una entrada EN_ESPERA de la solicitud; ASIGNADA o RETIRADA no (RN-03)")
    void existeActivaPorSolicitud() {
        assertFalse(dao.existeActivaPorSolicitud(45));
        long id = nueva(45, DNI, 5, Prioridad.URGENTE, T0).id();
        assertTrue(dao.existeActivaPorSolicitud(45));
        assertFalse(dao.existeActivaPorSolicitud(46));
        dao.marcarRetirada(id, "Motivo", T0);
        assertFalse(dao.existeActivaPorSolicitud(45));
        long otra = nueva(46, DNI, 5, Prioridad.URGENTE, T0).id();
        dao.marcarAsignada(otra, 9, T0);
        assertFalse(dao.existeActivaPorSolicitud(46));
    }

    @Test
    @DisplayName("CP-CU15-20: actualizar la prioridad guarda la nueva prioridad y el motivo y no toca la fecha de entrada (RN-05)")
    void actualizarPrioridad() {
        long id = nueva(45, DNI, 5, Prioridad.ORDINARIO, T0).id();
        assertTrue(dao.actualizarPrioridad(id, Prioridad.URGENTE, "Empeora"));
        EntradaListaEspera e = dao.buscarPorId(id).orElseThrow();
        assertEquals(Prioridad.URGENTE, e.prioridad());
        assertEquals("Empeora", e.motivoCambioPrioridad());
        assertEquals(T0, e.fechaEntrada());
        assertEquals(EstadoListaEspera.EN_ESPERA, e.estado());
    }

    @Test
    @DisplayName("CP-CU15-27: actualizar la prioridad de una entrada inexistente, asignada o retirada devuelve false y no cambia nada (RN-09)")
    void actualizarPrioridadNoModificable() {
        long asignada = nueva(1, DNI, 5, Prioridad.ORDINARIO, T0).id();
        long retirada = nueva(2, DNI, 5, Prioridad.ORDINARIO, T0).id();
        dao.marcarAsignada(asignada, 9, T0);
        dao.marcarRetirada(retirada, "Motivo", T0);
        assertFalse(dao.actualizarPrioridad(asignada, Prioridad.URGENTE, "Motivo"));
        assertFalse(dao.actualizarPrioridad(retirada, Prioridad.URGENTE, "Motivo"));
        assertFalse(dao.actualizarPrioridad(999, Prioridad.URGENTE, "Motivo"));
        assertEquals(Prioridad.ORDINARIO, dao.buscarPorId(asignada).orElseThrow().prioridad());
        assertEquals(Prioridad.ORDINARIO, dao.buscarPorId(retirada).orElseThrow().prioridad());
    }

    @Test
    @DisplayName("CP-CU15-34: marcar como asignada guarda la cita y la fecha de resolución; una segunda vez devuelve false")
    void marcarAsignada() {
        long id = nueva(45, DNI, 5, Prioridad.URGENTE, T0).id();
        LocalDateTime resolucion = T0.plusDays(1);
        assertTrue(dao.marcarAsignada(id, 77, resolucion));
        EntradaListaEspera e = dao.buscarPorId(id).orElseThrow();
        assertEquals(EstadoListaEspera.ASIGNADA, e.estado());
        assertEquals(Long.valueOf(77), e.idCitaAsignada());
        assertEquals(resolucion, e.fechaResolucion());
        assertFalse(dao.marcarAsignada(id, 78, resolucion));
        assertEquals(Long.valueOf(77), dao.buscarPorId(id).orElseThrow().idCitaAsignada());
        assertFalse(dao.marcarAsignada(999, 1, resolucion));
    }

    @Test
    @DisplayName("CP-CU15-43: retirar es una baja lógica: la fila se conserva con estado RETIRADA, motivo y fecha; una segunda retirada devuelve false (RN-08)")
    void marcarRetirada() throws SQLException {
        long id = nueva(45, DNI, 5, Prioridad.URGENTE, T0).id();
        LocalDateTime resolucion = T0.plusDays(1);
        assertTrue(dao.marcarRetirada(id, "No acude", resolucion));
        EntradaListaEspera e = dao.buscarPorId(id).orElseThrow();
        assertEquals(EstadoListaEspera.RETIRADA, e.estado());
        assertEquals("No acude", e.motivoRetirada());
        assertEquals(resolucion, e.fechaResolucion());
        assertNull(e.idCitaAsignada());
        assertEquals(1, contar("lista_espera", "id = " + id));
        assertFalse(dao.marcarRetirada(id, "Otra vez", resolucion));
        assertEquals("No acude", dao.buscarPorId(id).orElseThrow().motivoRetirada());
    }

    @Test
    @DisplayName("CP-CU15-45: no se puede retirar una entrada ya asignada ni una inexistente (devuelve false)")
    void retirarNoModificable() {
        long id = nueva(45, DNI, 5, Prioridad.URGENTE, T0).id();
        dao.marcarAsignada(id, 9, T0);
        assertFalse(dao.marcarRetirada(id, "Motivo", T0));
        assertFalse(dao.marcarRetirada(999, "Motivo", T0));
        assertEquals(EstadoListaEspera.ASIGNADA, dao.buscarPorId(id).orElseThrow().estado());
    }

    // ---------------------------------------------------------------- Auxiliares

    private static List<Long> ids(List<EntradaListaEspera> entradas) {
        return entradas.stream().map(EntradaListaEspera::id).toList();
    }

    private int contar(String tabla, String condicion) throws SQLException {
        try (Connection c = conexiones.abrir();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tabla + " WHERE " + condicion)) {
            rs.next();
            return rs.getInt(1);
        }
    }
}

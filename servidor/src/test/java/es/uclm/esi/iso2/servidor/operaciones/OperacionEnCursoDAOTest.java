package es.uclm.esi.iso2.servidor.operaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas del DAO de CU22 sobre H2 en modo MySQL con el esquema real (DEC-093). */
class OperacionEnCursoDAOTest {

    private static final AtomicInteger CONTADOR = new AtomicInteger();
    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 10, 10, 0);

    private OperacionEnCursoDAO dao;

    @BeforeEach
    void preparar() {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:operaciones" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        dao = new OperacionEnCursoDAO(conexiones);
    }

    private static OperacionEnCurso nueva(String usuario, TipoOperacion tipo, Map<String, String> datos,
            LocalDateTime actualizada) {
        return new OperacionEnCurso(0, usuario, tipo, datos, EstadoOperacion.EN_CURSO, "", T, actualizada,
                actualizada.plusHours(24));
    }

    @Test
    @DisplayName("CP-CU22-41 Insertar y buscar devuelve la misma operación, con los datos y sus caracteres especiales")
    void insertarYBuscar() {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("dni", "12345678Z");
        datos.put("direccion", "C/ Mayor; 3\\2\nPiso \"B\"");
        OperacionEnCurso guardada = dao.insertar(nueva("recepcion1", TipoOperacion.ALTA_PACIENTE, datos, T));

        assertTrue(guardada.id() > 0);
        assertEquals(guardada, dao.buscarPorId(guardada.id()).orElseThrow());
        assertFalse(dao.buscarPorId(guardada.id() + 100).isPresent());
    }

    @Test
    @DisplayName("CP-CU22-42 Listar da las del usuario en curso y no caducadas, de la más reciente a la más antigua")
    void listar() {
        OperacionEnCurso vieja = dao.insertar(nueva("u1", TipoOperacion.ALTA_PACIENTE, Map.of("dni", "1"), T));
        OperacionEnCurso reciente = dao.insertar(
                nueva("u1", TipoOperacion.PROGRAMAR_CITA, Map.of("dni", "2"), T.plusHours(1)));
        dao.insertar(nueva("u2", TipoOperacion.ALTA_PACIENTE, Map.of("dni", "3"), T));
        OperacionEnCurso caducada = dao.insertar(
                nueva("u1", TipoOperacion.ALTA_PACIENTE, Map.of("dni", "4"), T.minusDays(2)));
        OperacionEnCurso confirmada = dao.insertar(nueva("u1", TipoOperacion.ALTA_PACIENTE, Map.of("dni", "5"), T));
        dao.actualizar(confirmada.conEstado(EstadoOperacion.CONFIRMADA, "ok", T));

        List<OperacionEnCurso> todas = dao.listarEnCurso("u1", null, T.plusHours(2));
        List<OperacionEnCurso> altas = dao.listarEnCurso("u1", TipoOperacion.ALTA_PACIENTE, T.plusHours(2));

        assertEquals(List.of(reciente.id(), vieja.id()), todas.stream().map(OperacionEnCurso::id).toList());
        assertEquals(List.of(vieja.id()), altas.stream().map(OperacionEnCurso::id).toList());
        assertFalse(todas.stream().anyMatch(o -> o.id() == caducada.id()));
    }

    @Test
    @DisplayName("CP-CU22-43 Actualizar cambia datos, estado y fechas, pero solo mientras siga EN_CURSO")
    void actualizar() {
        OperacionEnCurso o = dao.insertar(nueva("u1", TipoOperacion.ALTA_PACIENTE, Map.of("dni", "1"), T));

        OperacionEnCurso editada = o.conDatos(Map.of("dni", "2"), T.plusHours(1), T.plusHours(25));
        assertTrue(dao.actualizar(editada));
        assertEquals(Map.of("dni", "2"), dao.buscarPorId(o.id()).orElseThrow().datos());
        assertTrue(dao.actualizar(editada.conEstado(EstadoOperacion.DESCARTADA, "", T.plusHours(2))));
        assertFalse(dao.actualizar(o.conDatos(Map.of("dni", "3"), T.plusHours(3), T.plusHours(27))));
        assertEquals(EstadoOperacion.DESCARTADA, dao.buscarPorId(o.id()).orElseThrow().estado());
        assertEquals(Map.of("dni", "2"), dao.buscarPorId(o.id()).orElseThrow().datos());
    }

    @Test
    @DisplayName("CP-CU22-44 La base de datos rechaza un resultado de más de 255 caracteres")
    void restriccionDelResultado() {
        OperacionEnCurso resultadoLargo = new OperacionEnCurso(0, "u1", TipoOperacion.ALTA_PACIENTE, Map.of("dni", "1"),
                EstadoOperacion.EN_CURSO, "x".repeat(300), T, T, T.plusHours(24));

        assertThrows(RuntimeException.class, () -> dao.insertar(resultadoLargo));
    }
}

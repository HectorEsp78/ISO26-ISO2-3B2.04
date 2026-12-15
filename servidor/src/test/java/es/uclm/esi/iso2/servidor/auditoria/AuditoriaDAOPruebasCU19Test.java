package es.uclm.esi.iso2.servidor.auditoria;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.*;

/** Pruebas cruzadas de CU19 (DEC-052 y DEC-096): filtros y límites del periodo sobre H2 (RN-08, CA-05, CA-06). */
class AuditoriaDAOPruebasCU19Test {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 10);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 12);
    private static final LocalDateTime DENTRO = LocalDateTime.of(2026, 12, 11, 10, 0);

    private AuditoriaDAO dao;

    @BeforeEach
    void preparar() {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        dao = new AuditoriaDAO(conexiones);
    }

    private long insertar(LocalDateTime fecha, String usuario, String operacion, String modulo, String paciente,
            ResultadoEvento resultado, boolean clinico) {
        return dao.insertar(new EventoAuditoria(0, fecha, usuario, Rol.MEDICO, operacion, "", modulo, "", "",
                paciente, resultado, "", "", clinico));
    }

    private long insertar(LocalDateTime fecha) {
        return insertar(fecha, "medico1", "CREAR_SOLICITUD", "CU06", "12345678Z", ResultadoEvento.EXITO, true);
    }

    private List<Long> buscar(String usuario, String operacion, String modulo, String paciente,
            ResultadoEvento resultado, TipoAuditoria tipo) {
        FiltroAuditoria filtro =
                new FiltroAuditoria(DESDE, HASTA, usuario, operacion, modulo, paciente, resultado, tipo);
        return dao.buscar(filtro, 50, 0).stream().map(EventoAuditoria::id).toList();
    }

    private List<Long> buscarTodos() {
        return buscar("", "", "", "", null, TipoAuditoria.ACTIVIDADES);
    }

    @Test
    @DisplayName("CP-CU19-71: el primer segundo de desde y el último de hasta están dentro del periodo")
    void limitesDentroDelPeriodo() {
        // Preparar
        long primero = insertar(LocalDateTime.of(2026, 12, 10, 0, 0, 0));
        long ultimo = insertar(LocalDateTime.of(2026, 12, 12, 23, 59, 59));
        // Ejecutar
        List<Long> ids = buscarTodos();
        // Comprobar
        assertEquals(List.of(ultimo, primero), ids);
    }

    @Test
    @DisplayName("CP-CU19-72: el segundo anterior a desde y la medianoche siguiente a hasta quedan fuera")
    void limitesFueraDelPeriodo() {
        // Preparar
        insertar(LocalDateTime.of(2026, 12, 9, 23, 59, 59));
        insertar(LocalDateTime.of(2026, 12, 13, 0, 0, 0));
        // Ejecutar
        List<Long> ids = buscarTodos();
        // Comprobar
        assertTrue(ids.isEmpty());
    }

    @Test
    @DisplayName("CP-CU19-73: con los filtros opcionales vacíos salen todos los eventos del periodo")
    void sinFiltrosOpcionales() {
        // Preparar
        long a = insertar(DENTRO);
        long b = insertar(DENTRO.plusHours(1), "admin1", "CREAR_AGENDA", "CU14", "", ResultadoEvento.FALLO, false);
        // Ejecutar
        List<Long> ids = buscarTodos();
        // Comprobar
        assertEquals(List.of(b, a), ids);
    }

    @Test
    @DisplayName("CP-CU19-74: usuario, operación, paciente y resultado se combinan con «y»")
    void usuarioOperacionPacienteYResultado() {
        // Preparar: cada evento, salvo el primero, incumple un solo filtro
        long bueno = insertar(DENTRO);
        insertar(DENTRO, "medico2", "CREAR_SOLICITUD", "CU06", "12345678Z", ResultadoEvento.EXITO, true);
        insertar(DENTRO, "medico1", "OBTENER_SOLICITUD", "CU06", "12345678Z", ResultadoEvento.EXITO, true);
        insertar(DENTRO, "medico1", "CREAR_SOLICITUD", "CU06", "X1234567L", ResultadoEvento.EXITO, true);
        insertar(DENTRO, "medico1", "CREAR_SOLICITUD", "CU06", "12345678Z", ResultadoEvento.FALLO, true);
        // Ejecutar
        List<Long> ids = buscar("medico1", "CREAR_SOLICITUD", "", "12345678Z", ResultadoEvento.EXITO,
                TipoAuditoria.ACTIVIDADES);
        // Comprobar
        assertEquals(List.of(bueno), ids);
    }

    @Test
    @DisplayName("CP-CU19-75: módulo y resultado DENEGADO se combinan con «y»")
    void moduloYDenegado() {
        // Preparar
        long bueno = insertar(DENTRO, "medico1", "OBTENER_EVENTO", "CU19", "", ResultadoEvento.DENEGADO, false);
        insertar(DENTRO, "medico1", "OBTENER_EVENTO", "CU19", "", ResultadoEvento.FALLO, false);
        insertar(DENTRO, "medico1", "CREAR_AGENDA", "CU14", "", ResultadoEvento.DENEGADO, false);
        // Ejecutar
        List<Long> ids = buscar("", "", "CU19", "", ResultadoEvento.DENEGADO, TipoAuditoria.ACTIVIDADES);
        // Comprobar
        assertEquals(List.of(bueno), ids);
    }

    @Test
    @DisplayName("CP-CU19-76: la consulta de accesos clínicos solo devuelve los marcados como tales")
    void soloAccesosClinicos() {
        // Preparar
        long clinico = insertar(DENTRO);
        insertar(DENTRO, "admin1", "CREAR_AGENDA", "CU14", "", ResultadoEvento.EXITO, false);
        // Ejecutar
        List<Long> ids = buscar("", "", "", "", null, TipoAuditoria.ACCESOS_CLINICOS);
        // Comprobar
        assertEquals(List.of(clinico), ids);
    }
}

package es.uclm.esi.iso2.servidor.auditoria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuditoriaDAOTest {

    private AuditoriaDAO dao;

    @BeforeEach
    void preparar() {
        String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        FabricaConexiones conexiones = FabricaConexiones.jdbc(url, "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        dao = new AuditoriaDAO(conexiones);
    }

    private static EventoAuditoria evento(LocalDateTime fecha, String usuario, String operacion,
            String modulo, ResultadoEvento resultado, boolean acceso, String paciente) {
        return new EventoAuditoria(0, fecha, usuario, Rol.ADMINISTRADOR, operacion, "Descripci��n",
                modulo, "PACIENTE", "1", paciente, resultado, "", "", acceso);
    }

    private static FiltroAuditoria todos() {
        return new FiltroAuditoria(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                "", "", "", "", null, TipoAuditoria.ACTIVIDADES);
    }

    private static FiltroAuditoria filtro(String usuario, String operacion, String modulo,
            String paciente, ResultadoEvento resultado, TipoAuditoria tipo) {
        return new FiltroAuditoria(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                usuario, operacion, modulo, paciente, resultado, tipo);
    }

    @Test
    void insertarDevuelveElIdYElEventoSeRecuperaIgual() {
        EventoAuditoria original = evento(LocalDateTime.of(2026, 12, 15, 9, 30), "admin1",
                "ALTA_PACIENTE", "CU12", ResultadoEvento.EXITO, false, "12345678Z");
        long id = dao.insertar(original);
        assertTrue(id > 0);
        EventoAuditoria leido = dao.buscarPorId(id).orElseThrow();
        assertEquals(id, leido.id());
        assertEquals(original.fechaHora(), leido.fechaHora());
        assertEquals(original.idUsuario(), leido.idUsuario());
        assertEquals(original.operacion(), leido.operacion());
        assertEquals(original.paciente(), leido.paciente());
        assertEquals(original.accesoClinico(), leido.accesoClinico());
    }

    @Test
    void losEventosSeDevuelvenDelMasRecienteAlMasAntiguo() {
        long primero = dao.insertar(evento(LocalDateTime.of(2026, 1, 10, 10, 0), "admin1",
                "ALTA_PACIENTE", "CU12", ResultadoEvento.EXITO, false, "12345678Z"));
        long segundo = dao.insertar(evento(LocalDateTime.of(2026, 2, 10, 10, 0), "medico1",
                "CONSULTAR_HISTORIAL", "CU03", ResultadoEvento.FALLO, true, "12345678Z"));
        long tercero = dao.insertar(evento(LocalDateTime.of(2026, 3, 10, 10, 0), "admin1",
                "CONSULTAR_HISTORIAL", "CU03", ResultadoEvento.EXITO, true, ""));

        assertEquals(List.of(tercero, segundo, primero),
                dao.buscar(todos(), 10, 0).stream().map(EventoAuditoria::id).toList());
        assertEquals(List.of(segundo), dao.buscar(todos(), 1, 1).stream().map(EventoAuditoria::id).toList());
    }

    @Test
    void losFiltrosSeCombinanConY() {
        dao.insertar(evento(LocalDateTime.of(2026, 1, 10, 10, 0), "admin1",
                "ALTA_PACIENTE", "CU12", ResultadoEvento.EXITO, false, "12345678Z"));
        dao.insertar(evento(LocalDateTime.of(2026, 2, 10, 10, 0), "medico1",
                "CONSULTAR_HISTORIAL", "CU03", ResultadoEvento.FALLO, true, "12345678Z"));
        dao.insertar(evento(LocalDateTime.of(2026, 3, 10, 10, 0), "admin1",
                "CONSULTAR_HISTORIAL", "CU03", ResultadoEvento.EXITO, true, ""));

        assertEquals(2, dao.contar(filtro("admin1", "", "", "", null, TipoAuditoria.ACTIVIDADES)));
        assertEquals(2, dao.contar(filtro("", "CONSULTAR_HISTORIAL", "", "", null,
                TipoAuditoria.ACTIVIDADES)));
        assertEquals(2, dao.contar(filtro("", "", "CU03", "", null, TipoAuditoria.ACTIVIDADES)));
        assertEquals(1, dao.contar(filtro("", "", "", "12345678Z", ResultadoEvento.FALLO,
                TipoAuditoria.ACTIVIDADES)));
        assertEquals(2, dao.contar(filtro("", "", "", "12345678Z", null, TipoAuditoria.ACTIVIDADES)));
        assertEquals(2, dao.contar(filtro("", "", "", "", null, TipoAuditoria.ACCESOS_CLINICOS)));
    }

    @Test
    void elRangoDeFechasIncluyeElDiaFinal() {
        dao.insertar(evento(LocalDateTime.of(2026, 2, 1, 0, 0), "admin1",
                "ALTA_PACIENTE", "CU12", ResultadoEvento.EXITO, false, ""));
        dao.insertar(evento(LocalDateTime.of(2026, 2, 28, 23, 59, 59), "admin1",
                "ALTA_PACIENTE", "CU12", ResultadoEvento.EXITO, false, ""));
        dao.insertar(evento(LocalDateTime.of(2026, 3, 1, 0, 0), "admin1",
                "ALTA_PACIENTE", "CU12", ResultadoEvento.EXITO, false, ""));

        FiltroAuditoria febrero = new FiltroAuditoria(LocalDate.of(2026, 2, 1),
                LocalDate.of(2026, 2, 28), "", "", "", "", null, TipoAuditoria.ACTIVIDADES);
        assertEquals(2, dao.contar(febrero));
        assertEquals(2, dao.buscar(febrero, 10, 0).size());
    }

    @Test
    void contarSinResultadosYBuscarPorIdInexistente() {
        assertEquals(0, dao.contar(todos()));
        assertTrue(dao.buscar(todos(), 10, 0).isEmpty());
        assertTrue(dao.buscarPorId(99).isEmpty());
    }
}

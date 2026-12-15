package es.uclm.esi.iso2.servidor.auditoria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.DatosEventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuditoriaServiceTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 15);
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneOffset.UTC);

    private AuditoriaDAO dao;
    private AuditoriaService servicio;

    @BeforeEach
    void preparar() {
        String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        FabricaConexiones conexiones = FabricaConexiones.jdbc(url, "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        dao = new AuditoriaDAO(conexiones);
        servicio = new AuditoriaService(dao, pacientes(Set.of("12345678Z")), RELOJ);
    }

    private static IPacienteService pacientes(Set<String> existentes) {
        return new IPacienteService() {
            @Override
            public Paciente alta(Paciente paciente) {
                return paciente;
            }

            @Override
            public Paciente buscar(String dni) {
                return null;
            }

            @Override
            public Paciente modificar(Paciente paciente) {
                return paciente;
            }

            @Override
            public Paciente baja(String dni) {
                return null;
            }

            @Override
            public EstadoPaciente comprobar(String dni) {
                if (!existentes.contains(dni)) {
                    throw new PacienteException(CodigoError.PACIENTE_NO_ENCONTRADO);
                }
                return EstadoPaciente.ACTIVO;
            }
        };
    }

    private static DatosEventoAuditoria datos(String paciente, ResultadoEvento resultado) {
        return new DatosEventoAuditoria("admin1", Rol.ADMINISTRADOR, "CONSULTAR_HISTORIAL",
                "Consulta de historial", "CU03", "PACIENTE", "1", paciente, resultado, "", "", true);
    }

    private static FiltroAuditoria filtro(ResultadoEvento resultado, TipoAuditoria tipo) {
        return new FiltroAuditoria(HOY, HOY, "", "", "", "", resultado, tipo);
    }

    private static Sesion sesion(Rol rol) {
        return new Sesion("token", "usuario1", rol);
    }

    private static AuditoriaException error(org.junit.jupiter.api.function.Executable accion) {
        return assertThrows(AuditoriaException.class, accion);
    }

    private long insertar(String usuario, String operacion, String modulo, String paciente,
            ResultadoEvento resultado, boolean acceso, LocalDateTime fecha) {
        return dao.insertar(new EventoAuditoria(0, fecha, usuario, Rol.ADMINISTRADOR, operacion,
                "Descripci��n", modulo, "PACIENTE", "1", paciente, resultado, "", "", acceso));
    }

    @Test
    void registrarUsaElRelojYNormalizaLosCamposNulos() {
        DatosEventoAuditoria datos = new DatosEventoAuditoria(null, null, "ALTA_PACIENTE", null,
                "CU12", "PACIENTE", null, null, null, null, null, false);
        long id = servicio.registrar(datos);
        EventoAuditoria evento = dao.buscarPorId(id).orElseThrow();
        assertEquals(LocalDateTime.of(2026, 12, 15, 10, 0), evento.fechaHora());
        assertEquals("", evento.idUsuario());
        assertEquals(Rol.DESCONOCIDO, evento.rol());
        assertEquals(ResultadoEvento.FALLO, evento.resultado());
        assertEquals("", evento.paciente());
    }

    @Test
    void siFallaElDaoSeRespondeErrorInterno() {
        AuditoriaService roto = new AuditoriaService(new AuditoriaDAO(null) {
            @Override
            public long insertar(EventoAuditoria evento) {
                throw new ErrorPersistencia("fallo", null);
            }
        }, pacientes(Set.of()), RELOJ);
        assertEquals(CodigoError.ERROR_INTERNO,
                error(() -> roto.registrar(datos("", ResultadoEvento.EXITO))).codigo());
    }

    @Test
    void elAdministradorConsultaYSePaginaEnOrden() {
        insertar("admin1", "ALTA_PACIENTE", "CU12", "", ResultadoEvento.EXITO, false,
                LocalDateTime.of(2026, 12, 15, 9, 0));
        insertar("admin1", "ALTA_PACIENTE", "CU12", "", ResultadoEvento.EXITO, false,
                LocalDateTime.of(2026, 12, 15, 10, 0));
        insertar("admin1", "ALTA_PACIENTE", "CU12", "", ResultadoEvento.EXITO, false,
                LocalDateTime.of(2026, 12, 15, 11, 0));

        PaginaEventos pagina = servicio.consultar(sesion(Rol.ADMINISTRADOR), filtro(null,
                TipoAuditoria.ACTIVIDADES), 2, 2);
        assertEquals(3, pagina.total());
        assertEquals(2, pagina.pagina());
        assertEquals(2, pagina.tamano());
        assertEquals(1, pagina.eventos().size());
        assertEquals(LocalDateTime.of(2026, 12, 15, 9, 0), pagina.eventos().get(0).fechaHora());
        assertEquals(3, dao.contar(filtro(null, TipoAuditoria.ACTIVIDADES)));
    }

    @Test
    void unaConsultaSinResultadosDevuelvePaginaVacia() {
        PaginaEventos pagina = servicio.consultar(sesion(Rol.ADMINISTRADOR),
                filtro(ResultadoEvento.FALLO, TipoAuditoria.ACTIVIDADES), 1, 10);
        assertEquals(0, pagina.total());
        assertEquals(List.of(), pagina.eventos());
    }

    @Test
    void unNoAdministradorNoPuedeConsultarYSefirmaElIntentoDenegado() {
        AuditoriaException e = error(() -> servicio.consultar(sesion(Rol.MEDICO),
                filtro(null, TipoAuditoria.ACTIVIDADES), 1, 10));
        assertEquals(CodigoError.ACCESO_DENEGADO, e.codigo());
        assertEquals(1, dao.contar(filtro(ResultadoEvento.DENEGADO, TipoAuditoria.ACTIVIDADES)));
        EventoAuditoria denegado = dao.buscar(filtro(ResultadoEvento.DENEGADO,
                TipoAuditoria.ACTIVIDADES), 1, 0).get(0);
        assertEquals("usuario1", denegado.idUsuario());
        assertEquals(Rol.MEDICO, denegado.rol());
        assertEquals("CU19", denegado.modulo());
    }

    @Test
    void unaSesionNulaTambienSeRegistraComoDesconocida() {
        assertEquals(CodigoError.ACCESO_DENEGADO,
                error(() -> servicio.consultar(null, filtro(null, TipoAuditoria.ACCESOS_CLINICOS),
                        1, 10)).codigo());
        EventoAuditoria denegado = dao.buscar(filtro(ResultadoEvento.DENEGADO,
                TipoAuditoria.ACTIVIDADES), 1, 0).get(0);
        assertEquals("desconocido", denegado.idUsuario());
        assertEquals(Rol.DESCONOCIDO, denegado.rol());
        assertEquals("CONSULTAR_ACCESOS_CLINICOS", denegado.operacion());
    }

    @Test
    void losFiltrosYLaPaginacionSeValidan() {
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, error(() -> servicio.consultar(
                sesion(Rol.ADMINISTRADOR), null, 1, 10)).codigo());
        assertEquals("desde", error(() -> servicio.consultar(sesion(Rol.ADMINISTRADOR),
                new FiltroAuditoria(null, HOY, "", "", "", "", null, TipoAuditoria.ACTIVIDADES),
                1, 10)).detalle());
        assertEquals("hasta", error(() -> servicio.consultar(sesion(Rol.ADMINISTRADOR),
                new FiltroAuditoria(HOY, HOY.minusDays(1), "", "", "", "", null,
                        TipoAuditoria.ACTIVIDADES), 1, 10)).detalle());
        assertEquals("pagina", error(() -> servicio.consultar(sesion(Rol.ADMINISTRADOR),
                filtro(null, TipoAuditoria.ACTIVIDADES), 0, 10)).detalle());
        assertEquals("tamano", error(() -> servicio.consultar(sesion(Rol.ADMINISTRADOR),
                filtro(null, TipoAuditoria.ACTIVIDADES), 1, 0)).detalle());
    }

    @Test
    void elPacienteDelFiltroDebeExistir() {
        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, error(() -> servicio.consultar(
                sesion(Rol.ADMINISTRADOR), new FiltroAuditoria(HOY, HOY, "", "", "", "00000000T",
                        null, TipoAuditoria.ACTIVIDADES), 1, 10)).codigo());
    }

    @Test
    void unTipoDeFiltroNuloSeTrataComoActividades() {
        insertar("admin1", "ALTA_PACIENTE", "CU12", "", ResultadoEvento.EXITO, true,
                LocalDateTime.of(2026, 12, 15, 9, 0));
        PaginaEventos pagina = servicio.consultar(sesion(Rol.ADMINISTRADOR),
                new FiltroAuditoria(HOY, HOY, "", "", "", "", null, null), 1, 10);
        assertEquals(1, pagina.total());
    }

    @Test
    void obtenerDevuelveElEventoOSuError() {
        long id = insertar("admin1", "ALTA_PACIENTE", "CU12", "", ResultadoEvento.EXITO, false,
                LocalDateTime.of(2026, 12, 15, 9, 0));
        assertEquals(id, servicio.obtener(sesion(Rol.ADMINISTRADOR), id).id());
        assertEquals(CodigoError.EVENTO_NO_ENCONTRADO,
                error(() -> servicio.obtener(sesion(Rol.ADMINISTRADOR), 99)).codigo());
    }

    @Test
    void unNoAdministradorTampocoPuedeVerElDetalle() {
        long id = insertar("admin1", "ALTA_PACIENTE", "CU12", "", ResultadoEvento.EXITO, false,
                LocalDateTime.of(2026, 12, 15, 9, 0));
        assertEquals(CodigoError.ACCESO_DENEGADO,
                error(() -> servicio.obtener(sesion(Rol.ADMINISTRATIVO), id)).codigo());
        assertEquals(1, dao.contar(filtro(ResultadoEvento.DENEGADO, TipoAuditoria.ACTIVIDADES)));
    }
}

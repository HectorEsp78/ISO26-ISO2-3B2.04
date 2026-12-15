package es.uclm.esi.iso2.servidor.auditoria;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.pacientes.CancelacionCitas;
import es.uclm.esi.iso2.servidor.pacientes.PacienteDAO;
import es.uclm.esi.iso2.servidor.pacientes.PacienteService;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU19 (DEC-052 y DEC-096): reglas de la consulta sobre H2 con los scripts reales.
 * Los casos desactivados fallan por el defecto que indican; al corregirlo hay que quitar {@code @Disabled}.
 */
class AuditoriaServicePruebasCU19Test {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 15);
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneOffset.UTC);

    private AuditoriaDAO dao;
    private AuditoriaService servicio;
    private Sesion admin;

    @BeforeEach
    void preparar() {
        FabricaConexiones conexiones = baseDeDatosVacia();
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        servicio = servicio(conexiones);
        admin = new Sesion("token", "admin1", Rol.ADMINISTRADOR);
    }

    private static FabricaConexiones baseDeDatosVacia() {
        return FabricaConexiones.jdbc(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
    }

    private AuditoriaService servicio(FabricaConexiones conexiones) {
        dao = new AuditoriaDAO(conexiones);
        PacienteService pacientes = new PacienteService(new PacienteDAO(conexiones), CancelacionCitas.NINGUNA);
        return new AuditoriaService(dao, pacientes, RELOJ);
    }

    private static FiltroAuditoria filtro(String usuario, String operacion, String paciente) {
        return new FiltroAuditoria(HOY, HOY, usuario, operacion, "", paciente, null, TipoAuditoria.ACTIVIDADES);
    }

    private static FiltroAuditoria sinFiltros() {
        return filtro("", "", "");
    }

    /** Inserta eventos de hoy, cada uno un minuto después del anterior. */
    private void insertarEventos(int cuantos) {
        LocalDateTime inicio = HOY.atTime(8, 0);
        for (int i = 0; i < cuantos; i++) {
            dao.insertar(new EventoAuditoria(0, inicio.plusMinutes(i), "medico1", Rol.MEDICO, "CREAR_SOLICITUD",
                    "", "CU06", "SOLICITUD", "1", "12345678Z", ResultadoEvento.EXITO, "", "", true));
        }
    }

    private AuditoriaException errorAlConsultar(FiltroAuditoria filtro, int pagina, int tamano) {
        return assertThrows(AuditoriaException.class, () -> servicio.consultar(admin, filtro, pagina, tamano));
    }

    @Test
    @DisplayName("CP-CU19-77: 51 eventos se reparten en una página de 50 y otra de 1, del más reciente al más antiguo")
    void dosPaginas() {
        // Preparar
        insertarEventos(51);
        // Ejecutar
        PaginaEventos primera = servicio.consultar(admin, sinFiltros(), 1, 50);
        PaginaEventos segunda = servicio.consultar(admin, sinFiltros(), 2, 50);
        // Comprobar
        assertAll(
                () -> assertEquals(50, primera.eventos().size()),
                () -> assertEquals(1, segunda.eventos().size()),
                () -> assertEquals(51, primera.total()),
                () -> assertEquals(51, segunda.total()),
                () -> assertEquals(HOY.atTime(8, 50), primera.eventos().get(0).fechaHora()),
                () -> assertEquals(HOY.atTime(8, 1), primera.eventos().get(49).fechaHora()),
                () -> assertEquals(HOY.atTime(8, 0), segunda.eventos().get(0).fechaHora()));
    }

    @Test
    @DisplayName("CP-CU19-78: una página posterior a la última sale vacía y con el total correcto")
    void paginaPosteriorALaUltima() {
        // Preparar
        insertarEventos(3);
        // Ejecutar
        PaginaEventos pagina = servicio.consultar(admin, sinFiltros(), 2, 50);
        // Comprobar
        assertTrue(pagina.eventos().isEmpty());
        assertEquals(3, pagina.total());
    }

    @Test
    @DisplayName("CP-CU19-79: la página 0 no es válida")
    void paginaCero() {
        // Ejecutar
        AuditoriaException error = errorAlConsultar(sinFiltros(), 0, 50);
        // Comprobar
        assertEquals(CodigoError.CAMPO_NO_VALIDO, error.codigo());
        assertEquals("pagina", error.detalle());
    }

    @Test
    @DisplayName("CP-CU19-80: el tamaño 0 no es válido")
    void tamanoCero() {
        // Ejecutar
        AuditoriaException error = errorAlConsultar(sinFiltros(), 1, 0);
        // Comprobar
        assertEquals(CodigoError.CAMPO_NO_VALIDO, error.codigo());
        assertEquals("tamano", error.detalle());
    }

    @Test
    @Disabled("DEF-CU19-05: el servidor acepta páginas de más de 50 eventos")
    @DisplayName("CP-CU19-81: aunque se pidan 51, una página no tiene más de 50 eventos (RN-11)")
    void tamanoMayorQueElMaximo() {
        // Preparar
        insertarEventos(51);
        // Ejecutar
        PaginaEventos pagina = servicio.consultar(admin, sinFiltros(), 1, 51);
        // Comprobar
        assertEquals(50, pagina.eventos().size());
    }

    @Test
    @Disabled("DEF-CU19-06: con una página muy grande se desborda el cálculo del desplazamiento")
    @DisplayName("CP-CU19-82: la página 2147483647 sale vacía, como cualquier otra posterior a la última")
    void paginaMaxima() {
        // Preparar
        insertarEventos(1);
        // Ejecutar
        PaginaEventos pagina = servicio.consultar(admin, sinFiltros(), Integer.MAX_VALUE, 50);
        // Comprobar
        assertTrue(pagina.eventos().isEmpty());
        assertEquals(1, pagina.total());
    }

    @Test
    @DisplayName("CP-CU19-83: filtrar por un paciente que no existe da PACIENTE_NO_ENCONTRADO (FA-03)")
    void pacienteInexistente() {
        // Ejecutar
        AuditoriaException error = errorAlConsultar(filtro("", "", "99999999R"), 1, 50);
        // Comprobar
        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, error.codigo());
    }

    @Test
    @Disabled("DEF-CU19-04: un usuario que no existe da una lista vacía en vez de un error")
    @DisplayName("CP-CU19-84: filtrar por un usuario que no existe señala el campo usuario (FA-03)")
    void usuarioInexistente() {
        // Ejecutar
        AuditoriaException error = errorAlConsultar(filtro("noexiste", "", ""), 1, 50);
        // Comprobar
        assertEquals("usuario", error.detalle());
    }

    @Test
    @Disabled("DEF-CU19-04: una operación que no existe da una lista vacía en vez de un error")
    @DisplayName("CP-CU19-85: filtrar por una operación que no existe señala el campo operacion (FA-03)")
    void operacionInexistente() {
        // Ejecutar
        AuditoriaException error = errorAlConsultar(filtro("", "NO_EXISTE", ""), 1, 50);
        // Comprobar
        assertEquals("operacion", error.detalle());
    }

    @Test
    @DisplayName("CP-CU19-86: las consultas del administrador no añaden ni cambian eventos (CA-12)")
    void consultarNoEscribe() {
        // Preparar
        insertarEventos(2);
        PaginaEventos antes = servicio.consultar(admin, sinFiltros(), 1, 50);
        // Ejecutar
        EventoAuditoria detalle = servicio.obtener(admin, antes.eventos().get(0).id());
        PaginaEventos despues = servicio.consultar(admin, sinFiltros(), 1, 50);
        // Comprobar
        assertEquals(antes.eventos().get(0), detalle);
        assertEquals(antes, despues);
    }

    @Test
    @DisplayName("CP-CU19-87: si la base de datos falla al registrar, da ERROR_INTERNO")
    void registrarConLaBaseDeDatosCaida() {
        // Preparar: una base de datos sin tablas
        AuditoriaService sinTablas = servicio(baseDeDatosVacia());
        DatosEventoAuditoria datos = new DatosEventoAuditoria("medico1", Rol.MEDICO, "CREAR_SOLICITUD", "", "CU06",
                "SOLICITUD", "1", "12345678Z", ResultadoEvento.EXITO, "", "", true);
        // Ejecutar
        AuditoriaException error = assertThrows(AuditoriaException.class, () -> sinTablas.registrar(datos));
        // Comprobar
        assertEquals(CodigoError.ERROR_INTERNO, error.codigo());
    }
}

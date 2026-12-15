package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAuditoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaDAO;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU19 (DEC-052 y DEC-096) con el servidor completo: sockets, sesión, permisos y H2 con los
 * scripts reales. Usuarios de {@code 02_datos.sql}: {@code admin1}, {@code medico1} y {@code recepcion1}.
 */
class ServidorAuditoriaPruebasCU19Test {

    private static final String CLAVE = "Radio2026!";
    private static final String INDICACION = "Dolor lumbar persistente";

    private FabricaConexiones conexiones;
    private AuditoriaDAO dao;
    private Servidor servidor;
    private Socket socket;
    private PrintWriter salida;
    private BufferedReader entrada;

    @BeforeEach
    void arrancar() throws Exception {
        conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        dao = new AuditoriaDAO(conexiones);
        servidor = Servidor.crear(0, conexiones, Path.of("imagenes"), true);
        servidor.arrancar();
        socket = new Socket("localhost", servidor.puerto());
        salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
        entrada = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
    }

    @AfterEach
    void parar() throws Exception {
        socket.close();
        servidor.close();
    }

    private String pedir(String linea) throws IOException {
        salida.println(linea);
        return entrada.readLine();
    }

    private String pedirComo(String usuario, String operacion) throws IOException {
        String respuesta = pedir("INICIAR_SESION;" + usuario + ";" + CLAVE);
        assertTrue(respuesta.startsWith("OK;"), respuesta);
        return pedir(ProtocoloAcceso.envolver(Protocolo.descomponer(respuesta).get(1), operacion));
    }

    private static String crearSolicitud(String usuario) {
        return "CREAR_SOLICITUD;" + usuario + ";12345678Z;1;" + INDICACION + ";Descartar hernia;URGENTE";
    }

    private static String consulta(String desde, String hasta, String resultado) {
        return "CONSULTAR_ACTIVIDADES;" + desde + ";" + hasta + ";;;;" + resultado + ";1;50";
    }

    private List<EventoAuditoria> eventos() {
        return dao.buscar(new FiltroAuditoria(LocalDate.of(2020, 1, 1), LocalDate.of(2100, 1, 1), "", "", "", "",
                null, TipoAuditoria.ACTIVIDADES), 50, 0);
    }

    private EventoAuditoria unicoEvento() {
        List<EventoAuditoria> eventos = eventos();
        assertEquals(1, eventos.size());
        return eventos.get(0);
    }

    private void comprobarConsultaDenegada(String peticion, String operacion) throws IOException {
        // Ejecutar
        String respuesta = pedirComo("medico1", peticion);
        // Comprobar
        EventoAuditoria evento = unicoEvento();
        assertAll(
                () -> assertEquals("ERROR;ACCESO_DENEGADO", respuesta),
                () -> assertEquals(operacion, evento.operacion()),
                () -> assertEquals("medico1", evento.idUsuario()),
                () -> assertEquals(Rol.MEDICO, evento.rol()),
                () -> assertEquals(ResultadoEvento.DENEGADO, evento.resultado()));
    }

    @Test
    @DisplayName("CP-CU19-88: crear una solicitud registra quién, qué, cuándo y sobre quién, sin datos clínicos")
    void escrituraCorrecta() throws IOException {
        // Preparar
        LocalDateTime antes = LocalDateTime.now().minusSeconds(1);
        // Ejecutar
        String respuesta = pedirComo("medico1", crearSolicitud("medico1"));
        // Comprobar
        EventoAuditoria evento = unicoEvento();
        assertAll(
                () -> assertTrue(respuesta.startsWith("OK"), respuesta),
                () -> assertEquals("medico1", evento.idUsuario()),
                () -> assertEquals(Rol.MEDICO, evento.rol()),
                () -> assertEquals("CREAR_SOLICITUD", evento.operacion()),
                () -> assertEquals("CU06", evento.modulo()),
                () -> assertEquals("12345678Z", evento.paciente()),
                () -> assertEquals(ResultadoEvento.EXITO, evento.resultado()),
                () -> assertFalse(evento.fechaHora().isBefore(antes)),
                () -> assertFalse(evento.fechaHora().isAfter(LocalDateTime.now().plusSeconds(1))),
                () -> assertFalse(evento.toString().contains(INDICACION)));
    }

    @Test
    @DisplayName("CP-CU19-89: abrir una solicitud es un acceso clínico y guarda el DNI de su paciente")
    void lecturaClinica() throws IOException {
        // Preparar
        pedirComo("medico1", crearSolicitud("medico1"));
        // Ejecutar
        String respuesta = pedirComo("medico1", "OBTENER_SOLICITUD;medico1;1");
        // Comprobar: el último evento es la lectura
        EventoAuditoria evento = eventos().get(0);
        assertAll(
                () -> assertTrue(respuesta.startsWith("OK;"), respuesta),
                () -> assertEquals("OBTENER_SOLICITUD", evento.operacion()),
                () -> assertTrue(evento.accesoClinico()),
                () -> assertEquals("12345678Z", evento.paciente()));
    }

    @Test
    @DisplayName("CP-CU19-90: abrir una solicitud que no existe se registra como FALLO con su motivo")
    void operacionFallida() throws IOException {
        // Ejecutar
        pedirComo("medico1", "OBTENER_SOLICITUD;medico1;999");
        // Comprobar
        EventoAuditoria evento = unicoEvento();
        assertEquals(ResultadoEvento.FALLO, evento.resultado());
        assertEquals("SOLICITUD_NO_ENCONTRADA", evento.motivo());
    }

    @Test
    @DisplayName("CP-CU19-91: una operación denegada por permisos se registra como DENEGADO (CA-03)")
    void operacionDenegada() throws IOException {
        // Ejecutar
        String respuesta = pedirComo("recepcion1", crearSolicitud("recepcion1"));
        // Comprobar
        assertTrue(respuesta.startsWith("ERROR;ACCESO_DENEGADO"), respuesta);
        EventoAuditoria evento = unicoEvento();
        assertEquals("ACCESO_DENEGADO", evento.motivo());
        assertEquals(ResultadoEvento.DENEGADO, evento.resultado());
    }

    @Test
    @DisplayName("CP-CU19-92: desactivar un usuario queda registrado (CA-01)")
    void desactivarUsuario() throws IOException {
        // Ejecutar
        String respuesta = pedirComo("admin1", "CAMBIAR_ESTADO_USUARIO;recepcion1;false");
        // Comprobar
        assertTrue(respuesta.startsWith("OK"), respuesta);
        assertEquals("CAMBIAR_ESTADO_USUARIO", unicoEvento().operacion());
    }

    @Test
    @DisplayName("CP-CU19-93: un médico no puede consultar las actividades y el intento queda registrado (FA-05)")
    void medicoConsultaActividades() throws IOException {
        comprobarConsultaDenegada(consulta("2026-01-01", "2026-12-31", ""), "CONSULTAR_ACTIVIDADES");
    }

    @Test
    @DisplayName("CP-CU19-94: un médico no puede consultar los accesos clínicos y el intento queda registrado (FA-05)")
    void medicoConsultaAccesosClinicos() throws IOException {
        comprobarConsultaDenegada("CONSULTAR_ACCESOS_CLINICOS;2026-01-01;2026-12-31;;;;;1;50",
                "CONSULTAR_ACCESOS_CLINICOS");
    }

    @Test
    @DisplayName("CP-CU19-95: un médico no puede ver un evento y el intento queda registrado (FA-05)")
    void medicoPideUnEvento() throws IOException {
        comprobarConsultaDenegada("OBTENER_EVENTO;1", "OBTENER_EVENTO");
    }

    @Test
    @DisplayName("CP-CU19-96: sin sesión no se puede consultar la auditoría (RN-01)")
    void sinSesion() throws IOException {
        // Ejecutar
        String respuesta = pedir(consulta("2026-01-01", "2026-12-31", ""));
        // Comprobar
        assertEquals("ERROR;SESION_NO_VALIDA", respuesta);
    }

    @Test
    @DisplayName("CP-CU19-97: si falta desde, el error señala ese campo (FA-01)")
    void faltaDesde() throws IOException {
        // Ejecutar
        String respuesta = pedirComo("admin1", consulta("", "2026-12-31", ""));
        // Comprobar
        assertEquals("ERROR;CAMPO_OBLIGATORIO;desde", respuesta);
    }

    @Test
    @DisplayName("CP-CU19-98: si falta hasta, el error señala ese campo (FA-01)")
    void faltaHasta() throws IOException {
        // Ejecutar
        String respuesta = pedirComo("admin1", consulta("2026-01-01", "", ""));
        // Comprobar
        assertEquals("ERROR;CAMPO_OBLIGATORIO;hasta", respuesta);
    }

    @Test
    @DisplayName("CP-CU19-99: un día que no existe da un error que señala desde (FA-01, CA-08)")
    void fechaInexistente() throws IOException {
        // Ejecutar
        String respuesta = pedirComo("admin1", consulta("2026-02-30", "2026-12-31", ""));
        // Comprobar
        assertEquals("ERROR;CAMPO_NO_VALIDO;desde", respuesta);
    }

    @Test
    @DisplayName("CP-CU19-100: un resultado desconocido da un error que señala resultado (FA-01, CA-08)")
    void resultadoDesconocido() throws IOException {
        // Ejecutar
        String respuesta = pedirComo("admin1", consulta("2026-01-01", "2026-12-31", "REGULAR"));
        // Comprobar
        assertEquals("ERROR;CAMPO_NO_VALIDO;resultado", respuesta);
    }

    @Test
    @DisplayName("CP-CU19-101: pedir un evento sin identificador da CAMPO_OBLIGATORIO")
    void eventoSinIdentificador() throws IOException {
        // Ejecutar
        String respuesta = pedirComo("admin1", "OBTENER_EVENTO;");
        // Comprobar
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idEvento", respuesta);
    }

    @Test
    @DisplayName("CP-CU19-102: pedir un evento con un identificador no numérico da CAMPO_NO_VALIDO")
    void eventoConLetras() throws IOException {
        // Ejecutar
        String respuesta = pedirComo("admin1", "OBTENER_EVENTO;abc");
        // Comprobar
        assertEquals("ERROR;CAMPO_NO_VALIDO;idEvento", respuesta);
    }

    @Test
    @DisplayName("CP-CU19-103: pedir el evento 0 da EVENTO_NO_ENCONTRADO")
    void eventoCero() throws IOException {
        // Ejecutar
        String respuesta = pedirComo("admin1", "OBTENER_EVENTO;0");
        // Comprobar
        assertEquals("ERROR;EVENTO_NO_ENCONTRADO", respuesta);
    }

    @Test
    @DisplayName("CP-CU19-104: el detalle de un evento devuelve sus 14 campos (CA-07)")
    void detalleCompleto() throws IOException {
        // Preparar
        LocalDateTime fecha = LocalDateTime.of(2026, 12, 15, 9, 30, 5);
        long id = dao.insertar(new EventoAuditoria(0, fecha, "medico1", Rol.MEDICO, "OBTENER_SOLICITUD",
                "Detalle de solicitud", "CU06", "SOLICITUD", "999", "12345678Z", ResultadoEvento.FALLO,
                "SOLICITUD_NO_ENCONTRADA", "solicitud", true));
        // Ejecutar
        List<String> campos = Protocolo.descomponer(pedirComo("admin1", "OBTENER_EVENTO;" + id));
        // Comprobar: el «OK» y los 14 campos
        assertEquals(15, campos.size());
        assertEquals(new EventoAuditoria(id, fecha, "medico1", Rol.MEDICO, "OBTENER_SOLICITUD",
                "Detalle de solicitud", "CU06", "SOLICITUD", "999", "12345678Z", ResultadoEvento.FALLO,
                "SOLICITUD_NO_ENCONTRADA", "solicitud", true), ProtocoloAuditoria.eventoDesdeCampos(campos, 1));
    }

    @Test
    @DisplayName("CP-CU19-105: un inicio de sesión fallido se registra sin la contraseña escrita (RN-06)")
    void inicioDeSesionFallido() throws IOException {
        // Ejecutar
        pedir("INICIAR_SESION;medico1;claveEquivocada");
        // Comprobar
        EventoAuditoria evento = unicoEvento();
        assertAll(
                () -> assertEquals("INICIAR_SESION", evento.operacion()),
                () -> assertEquals(Rol.DESCONOCIDO, evento.rol()),
                () -> assertEquals(ResultadoEvento.FALLO, evento.resultado()),
                () -> assertFalse(evento.toString().contains("claveEquivocada")));
    }

    @Test
    @DisplayName("CP-CU19-106: si la auditoría falla, la operación se hace igualmente (RN-07)")
    void laAuditoriaNoImpideLaOperacion() throws IOException, SQLException {
        // Preparar
        try (Connection conexion = conexiones.abrir(); Statement sentencia = conexion.createStatement()) {
            sentencia.execute("DROP TABLE auditoria");
        }
        // Ejecutar
        String respuesta = pedirComo("recepcion1", "BAJA_PACIENTE;X1234567L");
        // Comprobar
        assertTrue(respuesta.startsWith("OK"), respuesta);
        assertEquals("OK;BAJA", pedirComo("recepcion1", "COMPROBAR_PACIENTE;X1234567L"));
    }

    @Test
    @DisplayName("CP-CU19-119: se puede filtrar por el usuario de un inicio fallido aunque no esté dado de alta")
    void filtrarPorUnUsuarioSoloConIntentosFallidos() throws IOException {
        // Preparar
        pedir("INICIAR_SESION;intruso;claveEquivocada");
        String desde = LocalDate.now().minusDays(1).toString();
        String hasta = LocalDate.now().plusDays(1).toString();
        // Ejecutar
        String respuesta = pedirComo("admin1",
                "CONSULTAR_ACTIVIDADES;" + desde + ";" + hasta + ";intruso;;;;1;50");
        // Comprobar
        assertTrue(respuesta.startsWith("OK;1;1;50;"), respuesta);
    }

    @Test
    @DisplayName("CP-CU19-120: los cambios de CU18 guardan sobre qué usuario o rol se han hecho (RN-04)")
    void identificadorDeUsuarioYDeRol() throws IOException {
        // Ejecutar
        pedirComo("admin1", "CAMBIAR_ESTADO_USUARIO;recepcion1;false");
        pedirComo("admin1", "ACTUALIZAR_PERMISOS_ROL;MEDICO;0");
        // Comprobar
        List<EventoAuditoria> eventos = eventos();
        assertEquals(2, eventos.size());
        assertAll(
                () -> assertEquals("ROL", eventos.get(0).entidad()),
                () -> assertEquals("MEDICO", eventos.get(0).idEntidad()),
                () -> assertEquals("USUARIO", eventos.get(1).entidad()),
                () -> assertEquals("recepcion1", eventos.get(1).idEntidad()));
    }
}

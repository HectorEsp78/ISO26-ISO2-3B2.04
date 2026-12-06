package es.uclm.esi.iso2.servidor.solicitudes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU06 (DEC-096) sobre {@link SolicitudService}: una prueba por identificador
 * {@code CP-CU06-nn}. Usa H2 con los scripts de MySQL y el paciente simulado de las pruebas de
 * CU06. «Ahora» es el 7/12/2026 a las 09:30.
 */
class SolicitudServicePruebasCU06Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 7, 9, 30);
    private static final String MEDICO = "dr.lopez";

    private FabricaConexiones conexiones;
    private SolicitudService servicio;

    @BeforeEach
    void preparar() {
        conexiones = BaseDatosSolicitudes.nueva();
        servicio = nuevoServicio();
    }

    private SolicitudService nuevoServicio() {
        Clock reloj = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);
        return new SolicitudService(new SolicitudDAO(conexiones), new PacientesSolicitudes(),
                new CatalogoPruebas(new CatalogoPruebasDAO(conexiones)), reloj);
    }

    private Solicitud crear(String dni, int tipo, String indicacion, String justificacion,
            Prioridad prioridad) {
        return servicio.crearSolicitud(MEDICO, new DatosSolicitud(dni, tipo, indicacion, justificacion, prioridad));
    }

    private Solicitud crearValida(Prioridad prioridad) {
        return crear(PacientesSolicitudes.ACTIVO, 1, "Tos persistente", "Descartar neumonía", prioridad);
    }

    private void assertRechazo(CodigoError codigo, String campo, Operacion operacion) {
        SolicitudException e = assertThrows(SolicitudException.class, operacion::ejecutar);
        assertEquals(codigo, e.codigo());
        assertEquals(campo, e.detalle());
        assertTrue(servicio.buscarSolicitudes(MEDICO, FiltroSolicitudes.SIN_FILTROS).isEmpty(),
                "Un rechazo no debe dejar ninguna solicitud registrada");
    }

    @FunctionalInterface
    private interface Operacion {
        void ejecutar();
    }

    private long contar(String tabla) throws SQLException {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM " + tabla);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private void desactivarTipo(int id) throws SQLException {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement("UPDATE tipo_prueba SET activo = FALSE WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    // ---- Caminos correctos ----

    @Test
    void cp01SolicitudValidaQuedaPendienteDeCitar() {
        Solicitud s = crearValida(Prioridad.ORDINARIO);

        assertAll(
                () -> assertTrue(s.id() > 0),
                () -> assertEquals(EstadoSolicitud.PENDIENTE_DE_CITAR, s.estado()),
                () -> assertEquals(AHORA, s.fechaSolicitud()),
                () -> assertEquals(MEDICO, s.idMedico()),
                () -> assertEquals(PacientesSolicitudes.ACTIVO, s.dniPaciente()),
                () -> assertEquals(Prioridad.ORDINARIO, s.prioridad()),
                () -> assertNull(s.idCita()));
    }

    @Test
    void cp02PrioridadUrgenteSeAceptaYSePersiste() {
        Solicitud s = crearValida(Prioridad.URGENTE);
        assertEquals(Prioridad.URGENTE, servicio.obtenerSolicitud(s.id()).prioridad());
    }

    @Test
    void cp03PrioridadPreferenteSeAceptaYSePersiste() {
        Solicitud s = crearValida(Prioridad.PREFERENTE);
        assertEquals(Prioridad.PREFERENTE, servicio.obtenerSolicitud(s.id()).prioridad());
    }

    // ---- Rechazos aislados ----

    @Test
    void cp04PrioridadNulaSeRechaza() {
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_PRIORIDAD,
                () -> crear(PacientesSolicitudes.ACTIVO, 1, "x", "y", null));
    }

    @Test
    void cp05DniVacioSeRechaza() {
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_DNI,
                () -> crear("", 1, "x", "y", Prioridad.URGENTE));
    }

    @Test
    void cp06DniConFormatoIncorrectoSeRechaza() {
        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloSolicitudes.CAMPO_DNI,
                () -> crear("1234", 1, "x", "y", Prioridad.URGENTE));
    }

    @Test
    void cp07PacienteNoRegistradoSeRechaza() {
        assertRechazo(CodigoError.PACIENTE_NO_ENCONTRADO, null,
                () -> crear(PacientesSolicitudes.NO_EXISTE, 1, "x", "y", Prioridad.URGENTE));
    }

    @Test
    void cp08PacienteDeBajaSeRechaza() {
        assertRechazo(CodigoError.PACIENTE_DE_BAJA, ProtocoloSolicitudes.CAMPO_DNI,
                () -> crear(PacientesSolicitudes.DE_BAJA, 1, "x", "y", Prioridad.URGENTE));
    }

    @Test
    void cp09TipoNoInformadoSeRechaza() {
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA,
                () -> crear(PacientesSolicitudes.ACTIVO, 0, "x", "y", Prioridad.URGENTE));
    }

    @Test
    void cp10TipoNegativoSeRechaza() {
        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA,
                () -> crear(PacientesSolicitudes.ACTIVO, -1, "x", "y", Prioridad.URGENTE));
    }

    @Test
    void cp11TipoInexistenteSeRechaza() {
        assertRechazo(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, null,
                () -> crear(PacientesSolicitudes.ACTIVO, 999, "x", "y", Prioridad.URGENTE));
    }

    @Test
    void cp12TipoInactivoSeRechaza() throws SQLException {
        desactivarTipo(4);
        assertRechazo(CodigoError.TIPO_PRUEBA_INACTIVO, ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA,
                () -> crear(PacientesSolicitudes.ACTIVO, 4, "x", "y", Prioridad.URGENTE));
    }

    @Test
    void cp12bTipoInactivoNoApareceEnElCatalogoActivo() throws SQLException {
        CatalogoPruebas catalogo = new CatalogoPruebas(new CatalogoPruebasDAO(conexiones));
        assertEquals(5, catalogo.listarTiposPruebaActivos().size());

        desactivarTipo(4);

        assertTrue(catalogo.listarTiposPruebaActivos().stream().noneMatch(t -> t.id() == 4));
    }

    @Test
    void cp13IndicacionVaciaSeRechaza() {
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_INDICACION,
                () -> crear(PacientesSolicitudes.ACTIVO, 1, "", "y", Prioridad.URGENTE));
    }

    @Test
    void cp14IndicacionSoloEspaciosSeRechaza() {
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_INDICACION,
                () -> crear(PacientesSolicitudes.ACTIVO, 1, "     ", "y", Prioridad.URGENTE));
    }

    @Test
    void cp15IndicacionDe500CaracteresSeGuardaCompleta() {
        String texto = "i".repeat(500);
        Solicitud s = crear(PacientesSolicitudes.ACTIVO, 1, texto, "y", Prioridad.URGENTE);
        assertEquals(texto, servicio.obtenerSolicitud(s.id()).indicacionClinica());
    }

    @Test
    void cp16IndicacionDe501CaracteresSeRechaza() {
        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloSolicitudes.CAMPO_INDICACION,
                () -> crear(PacientesSolicitudes.ACTIVO, 1, "i".repeat(501), "y", Prioridad.URGENTE));
    }

    @Test
    void cp17JustificacionVaciaOSoloEspaciosSeRechaza() {
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_JUSTIFICACION,
                () -> crear(PacientesSolicitudes.ACTIVO, 1, "x", "", Prioridad.URGENTE));
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_JUSTIFICACION,
                () -> crear(PacientesSolicitudes.ACTIVO, 1, "x", "   ", Prioridad.URGENTE));
    }

    @Test
    void cp18JustificacionFronteras500Y501() {
        String texto = "j".repeat(500);
        Solicitud s = crear(PacientesSolicitudes.ACTIVO, 1, "x", texto, Prioridad.URGENTE);
        assertEquals(texto, servicio.obtenerSolicitud(s.id()).justificacion());

        SolicitudException e = assertThrows(SolicitudException.class,
                () -> crear(PacientesSolicitudes.ACTIVO, 1, "x", "j".repeat(501), Prioridad.URGENTE));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals(ProtocoloSolicitudes.CAMPO_JUSTIFICACION, e.detalle());
    }

    @Test
    void cp19MedicoVacioOQueExcedeLaLongitudSeRechaza() {
        DatosSolicitud d = new DatosSolicitud(PacientesSolicitudes.ACTIVO, 1, "x", "y", Prioridad.URGENTE);

        SolicitudException vacio = assertThrows(SolicitudException.class, () -> servicio.crearSolicitud("", d));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, vacio.codigo());
        assertEquals(ProtocoloSolicitudes.CAMPO_MEDICO, vacio.detalle());

        SolicitudException largo = assertThrows(SolicitudException.class,
                () -> servicio.crearSolicitud("m".repeat(21), d));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, largo.codigo());
        assertEquals(ProtocoloSolicitudes.CAMPO_MEDICO, largo.detalle());

        assertTrue(servicio.buscarSolicitudes(MEDICO, FiltroSolicitudes.SIN_FILTROS).isEmpty());
    }

    // ---- Normalización, reglas de negocio y persistencia ----

    @Test
    void cp20LosEspaciosDelPrincipioYDelFinalNoSeGuardan() {
        Solicitud s = servicio.crearSolicitud("  " + MEDICO + " ",
                new DatosSolicitud(" 12345678z ", 2, "  Dolor abdominal  ", "\tEstudio\t", Prioridad.PREFERENTE));

        Solicitud guardada = servicio.obtenerSolicitud(s.id());
        assertAll(
                () -> assertEquals(MEDICO, guardada.idMedico()),
                () -> assertEquals(PacientesSolicitudes.ACTIVO, guardada.dniPaciente()),
                () -> assertEquals("Dolor abdominal", guardada.indicacionClinica()),
                () -> assertEquals("Estudio", guardada.justificacion()));
    }

    @Test
    void cp21RegistrarUnaSolicitudNoCreaNingunaCita() throws SQLException {
        long citasAntes = contar("cita");

        Solicitud s = crearValida(Prioridad.URGENTE);

        assertAll(
                () -> assertEquals(citasAntes, contar("cita")),
                () -> assertNull(s.idCita()),
                () -> assertEquals(EstadoSolicitud.PENDIENTE_DE_CITAR, s.estado()),
                () -> assertEquals(1, contar("solicitud")));
    }

    @Test
    void cp22ConVariosDatosInvalidosSeInformaDelPrimeroSegunElOrden() {
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_DNI,
                () -> crear("", 0, "", "", null));
    }

    @Test
    void cp22bLasValidacionesDeFormatoVanAntesQueLaComprobacionDelPaciente() {
        // Con un tipo 0 y un paciente de baja, informa del tipo (formato) y no de la baja.
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA,
                () -> crear(PacientesSolicitudes.DE_BAJA, 0, "x", "y", Prioridad.URGENTE));
    }

    @Test
    void cp26LaSolicitudSigueDisponibleTrasCrearOtroServicioSobreLaMismaBaseDeDatos() {
        Solicitud s = crearValida(Prioridad.URGENTE);

        SolicitudService reiniciado = nuevoServicio();

        Solicitud leida = reiniciado.obtenerSolicitud(s.id());
        assertEquals(s, leida);
        List<Solicitud> delMedico = reiniciado.buscarSolicitudes(MEDICO, FiltroSolicitudes.SIN_FILTROS);
        assertEquals(1, delMedico.size());
        assertNotNull(delMedico.get(0).fechaSolicitud());
    }

    @Test
    void cp26bLosIdentificadoresSonConsecutivosYUnicos() {
        Solicitud a = crearValida(Prioridad.URGENTE);
        Solicitud b = crearValida(Prioridad.ORDINARIO);
        assertTrue(b.id() > a.id());
    }

    @Test
    void cp27BuscarLasSolicitudesDeOtroMedicoNoDevuelveLasMias() {
        crearValida(Prioridad.URGENTE);
        assertTrue(servicio.buscarSolicitudes("otro.medico", FiltroSolicitudes.SIN_FILTROS).isEmpty());
    }
}

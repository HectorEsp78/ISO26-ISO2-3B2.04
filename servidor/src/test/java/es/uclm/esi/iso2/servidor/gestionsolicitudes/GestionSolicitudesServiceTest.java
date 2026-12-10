package es.uclm.esi.iso2.servidor.gestionsolicitudes;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DatosCita;
import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloGestionSolicitudes;
import es.uclm.esi.iso2.servidor.citas.CitaDAO;
import es.uclm.esi.iso2.servidor.citas.CitaService;
import es.uclm.esi.iso2.servidor.pacientes.CancelacionCitas;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteDAO;
import es.uclm.esi.iso2.servidor.pacientes.PacienteService;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebasDAO;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudDAO;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudService;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.*;

/**
 * Pruebas de CU08 en el servidor: detalle y cancelación de las solicitudes del médico, con los
 * servicios reales de CU06 y CU13 sobre una base de datos H2 creada con los scripts de MySQL.
 */
class GestionSolicitudesServiceTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    /** Hoy, para las pruebas: jueves 26/11/2026 a las 10:00. */
    private static final LocalDateTime HOY = LocalDateTime.of(2026, 11, 26, 10, 0);
    /** Martes 01/12/2026 a las 10:00, dentro del horario de citas. */
    private static final LocalDateTime INICIO_CITA = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final String MEDICO = "medico1";
    private static final String OTRO_MEDICO = "medico2";
    private static final String DNI = "12345678Z";

    private static int contador;

    private FabricaConexiones conexiones;
    private IPacienteService pacientes;
    private SolicitudService solicitudes;
    private CitaService citas;
    private GestionSolicitudesService servicio;

    @BeforeEach
    void setUp() {
        contador++;
        conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:gestionsolicitudes" + contador + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        pacientes = new PacienteService(new PacienteDAO(conexiones), CancelacionCitas.NINGUNA);
        CatalogoPruebas catalogo = new CatalogoPruebas(new CatalogoPruebasDAO(conexiones));
        solicitudes = new SolicitudService(new SolicitudDAO(conexiones), pacientes, catalogo, reloj(HOY));
        citas = new CitaService(new CitaDAO(conexiones), pacientes::comprobar, reloj(HOY), solicitudes);
        servicio = new GestionSolicitudesService(solicitudes, citas, catalogo);
    }

    @AfterEach
    void tearDown() {
        servicio = null;
        citas = null;
        solicitudes = null;
        pacientes = null;
        conexiones = null;
    }

    @Test
    @DisplayName("GS-01 El detalle de una solicitud pendiente trae el nombre del tipo y no tiene cita")
    void detalleDeSolicitudPendiente() {
        // Preparar
        Solicitud creada = crearSolicitud(MEDICO);
        // Ejecutar
        DetalleSolicitud detalle = servicio.obtenerDetalle(MEDICO, creada.id());
        // Comprobar
        assertAll(
                () -> assertEquals(creada.id(), detalle.solicitud().id()),
                () -> assertEquals("Radiografía de tórax", detalle.nombreTipoPrueba()),
                () -> assertFalse(detalle.tieneCita()));
    }

    @Test
    @DisplayName("GS-02 El detalle de una solicitud citada trae la cita y el nombre del recurso")
    void detalleDeSolicitudCitada() {
        // Preparar
        Solicitud creada = crearSolicitud(MEDICO);
        Cita cita = citar(creada);
        // Ejecutar
        DetalleSolicitud detalle = servicio.obtenerDetalle(MEDICO, creada.id());
        // Comprobar
        assertAll(
                () -> assertTrue(detalle.tieneCita()),
                () -> assertEquals(cita.id(), detalle.cita().id()),
                () -> assertEquals(INICIO_CITA, detalle.cita().inicio()),
                () -> assertEquals("Sala de rayos X 1", detalle.nombreRecurso()));
    }

    @Test
    @DisplayName("GS-03 Un médico no puede ver la solicitud de otro médico (RN-01)")
    void detalleDeSolicitudDeOtroMedico() {
        // Preparar
        Solicitud ajena = crearSolicitud(OTRO_MEDICO);
        // Ejecutar
        SolicitudException ex = assertThrows(SolicitudException.class,
                () -> servicio.obtenerDetalle(MEDICO, ajena.id()));
        // Comprobar
        assertEquals(CodigoError.SOLICITUD_NO_ENCONTRADA, ex.codigo());
    }

    @Test
    @DisplayName("GS-04 Sin identificador de médico no se consulta nada")
    void detalleSinMedico() {
        // Preparar
        Solicitud creada = crearSolicitud(MEDICO);
        // Ejecutar
        SolicitudException ex = assertThrows(SolicitudException.class,
                () -> servicio.obtenerDetalle("", creada.id()));
        // Comprobar
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, ex.codigo());
    }

    @Test
    @DisplayName("GS-05 Cancelar una solicitud pendiente la deja cancelada")
    void cancelarPendiente() {
        // Preparar
        Solicitud creada = crearSolicitud(MEDICO);
        // Ejecutar
        Solicitud cancelada = servicio.cancelarSolicitud(MEDICO, creada.id());
        // Comprobar
        assertEquals(EstadoSolicitud.CANCELADA, cancelada.estado());
    }

    @Test
    @DisplayName("GS-06 Cancelar una solicitud citada cancela también su cita con el motivo (RN-04)")
    void cancelarCitada() {
        // Preparar
        Solicitud creada = crearSolicitud(MEDICO);
        Cita cita = citar(creada);
        // Ejecutar
        Solicitud cancelada = servicio.cancelarSolicitud(MEDICO, creada.id());
        // Comprobar
        Cita citaDespues = citas.obtenerCita(cita.id());
        assertAll(
                () -> assertEquals(EstadoSolicitud.CANCELADA, cancelada.estado()),
                () -> assertEquals(EstadoCita.CANCELADA, citaDespues.estado()),
                () -> assertEquals(ProtocoloGestionSolicitudes.MOTIVO_CANCELACION, citaDespues.motivoCancelacion()));
    }

    @Test
    @DisplayName("GS-07 Una solicitud ya cancelada no se puede volver a cancelar (RN-03)")
    void cancelarDosVeces() {
        // Preparar
        Solicitud creada = crearSolicitud(MEDICO);
        servicio.cancelarSolicitud(MEDICO, creada.id());
        // Ejecutar
        SolicitudException ex = assertThrows(SolicitudException.class,
                () -> servicio.cancelarSolicitud(MEDICO, creada.id()));
        // Comprobar
        assertEquals(CodigoError.SOLICITUD_NO_MODIFICABLE, ex.codigo());
    }

    @Test
    @DisplayName("GS-08 Si la cita ya ha empezado no se cancela nada y la solicitud sigue citada (FA-07)")
    void cancelarConCitaEmpezada() {
        // Preparar: la cita se pide hoy y se intenta cancelar media hora después de empezar
        Solicitud creada = crearSolicitud(MEDICO);
        citar(creada);
        CitaService citasMasTarde = new CitaService(new CitaDAO(conexiones), pacientes::comprobar,
                reloj(INICIO_CITA.plusMinutes(30)), solicitudes);
        GestionSolicitudesService servicioMasTarde = new GestionSolicitudesService(solicitudes, citasMasTarde,
                new CatalogoPruebas(new CatalogoPruebasDAO(conexiones)));
        // Ejecutar
        SolicitudException ex = assertThrows(SolicitudException.class,
                () -> servicioMasTarde.cancelarSolicitud(MEDICO, creada.id()));
        // Comprobar
        assertAll(
                () -> assertEquals(CodigoError.CITA_NO_MODIFICABLE, ex.codigo()),
                () -> assertEquals(EstadoSolicitud.CITADA, solicitudes.obtenerSolicitud(creada.id()).estado()));
    }

    // ---- Auxiliares ----

    private Solicitud crearSolicitud(String medico) {
        return solicitudes.crearSolicitud(medico,
                new DatosSolicitud(DNI, 1, "Dolor torácico", "Descartar neumonía", Prioridad.URGENTE));
    }

    private Cita citar(Solicitud solicitud) {
        return citas.asignarCita(new DatosCita(DNI, 1, 1, INICIO_CITA, null, solicitud.id()));
    }

    private static Clock reloj(LocalDateTime ahora) {
        return Clock.fixed(ahora.atZone(ZONA).toInstant(), ZONA);
    }
}

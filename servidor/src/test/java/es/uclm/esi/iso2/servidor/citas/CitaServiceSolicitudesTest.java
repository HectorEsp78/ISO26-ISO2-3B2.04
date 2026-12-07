package es.uclm.esi.iso2.servidor.citas;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DatosCita;
import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.pacientes.CancelacionCitas;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteDAO;
import es.uclm.esi.iso2.servidor.pacientes.PacienteService;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebasDAO;
import es.uclm.esi.iso2.servidor.solicitudes.ISolicitudService;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudDAO;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudService;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del enlace entre citas (CU13) y solicitudes (CU06) según DEC-088 y DEC-089.
 */
class CitaServiceSolicitudesTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final Clock RELOJ = Clock.fixed(
            LocalDateTime.of(2026, 11, 26, 10, 0).atZone(ZONA).toInstant(), ZONA);
    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 1, 10, 0);

    private CitaDAO citaDao;
    private ComprobacionPaciente comprobacionPacientes;
    private ISolicitudService solicitudService;
    private CitaService citaService;

    @BeforeEach
    void preparar() {
        FabricaConexiones conexiones = BaseDatosCitas.nueva();
        citaDao = new CitaDAO(conexiones);
        IPacienteService pacientes = new PacienteService(new PacienteDAO(conexiones), CancelacionCitas.NINGUNA);
        comprobacionPacientes = pacientes::comprobar;
        solicitudService = new SolicitudService(
                new SolicitudDAO(conexiones),
                pacientes,
                new CatalogoPruebas(new CatalogoPruebasDAO(conexiones)),
                RELOJ);
        citaService = new CitaService(citaDao, comprobacionPacientes, RELOJ, solicitudService);
    }

    @Test
    void asignarEnlazaSolicitudYCancelarLaLibera() {
        Solicitud creada = solicitudService.crearSolicitud("MED01",
                new DatosSolicitud("12345678Z", 1, "Dolor torácico", "Descartar lesión", Prioridad.URGENTE));

        Cita cita = citaService.asignarCita(new DatosCita("12345678Z", 1, 1, INICIO, null, creada.id()));
        Solicitud citada = solicitudService.obtenerSolicitud(creada.id());
        assertEquals(EstadoSolicitud.CITADA, citada.estado());
        assertEquals(cita.id(), citada.idCita());

        citaService.cancelarCita(cita.id(), "El paciente no puede acudir");
        Solicitud liberada = solicitudService.obtenerSolicitud(creada.id());
        assertEquals(EstadoSolicitud.PENDIENTE_DE_CITAR, liberada.estado());
        assertNull(liberada.idCita());
    }

    @Test
    void asignarRechazaSolicitudInexistenteONoPendiente() {
        CitaException noEncontrada = assertThrows(CitaException.class,
                () -> citaService.asignarCita(new DatosCita("12345678Z", 1, 1, INICIO, null, 999L)));
        assertEquals(CodigoError.SOLICITUD_NO_ENCONTRADA, noEncontrada.codigo());

        Solicitud creada = solicitudService.crearSolicitud("MED01",
                new DatosSolicitud("12345678Z", 1, "Dolor", "Justificación", Prioridad.ORDINARIO));
        solicitudService.marcarCancelada(creada.id());

        CitaException noModificable = assertThrows(CitaException.class,
                () -> citaService.asignarCita(new DatosCita("12345678Z", 1, 1, INICIO, null, creada.id())));
        assertEquals(CodigoError.SOLICITUD_NO_MODIFICABLE, noModificable.codigo());
    }

    @Test
    void compensaBorrandoCitaSiFallaElEnlaceConSolicitud() {
        ISolicitudService fallaAlEnlazar = new StubSolicitudPendiente() {
            @Override
            public Solicitud asignarCita(long idSolicitud, long idCita) {
                throw new SolicitudException(CodigoError.SOLICITUD_NO_MODIFICABLE);
            }
        };
        CitaService servicio = new CitaService(citaDao, comprobacionPacientes, RELOJ, fallaAlEnlazar);

        CitaException ex = assertThrows(CitaException.class,
                () -> servicio.asignarCita(new DatosCita("12345678Z", 1, 1, INICIO, null, 1L)));
        assertEquals(CodigoError.SOLICITUD_NO_MODIFICABLE, ex.codigo());
        assertTrue(citaDao.buscar("12345678Z", null, null, null).isEmpty());
    }

    @Test
    void compensaSiFallaConErrorInesperado() {
        ISolicitudService fallaInesperado = new StubSolicitudPendiente() {
            @Override
            public Solicitud asignarCita(long idSolicitud, long idCita) {
                throw new IllegalStateException("Fallo inesperado");
            }
        };
        CitaService servicio = new CitaService(citaDao, comprobacionPacientes, RELOJ, fallaInesperado);

        assertThrows(IllegalStateException.class,
                () -> servicio.asignarCita(new DatosCita("12345678Z", 1, 1, INICIO, null, 1L)));
        assertTrue(citaDao.buscar("12345678Z", null, null, null).isEmpty());
    }

    @Test
    void cancelarMantieneCitaCanceladaSiFallaLiberacionDeSolicitud() {
        ISolicitudService fallaAlLiberar = new StubSolicitudPendiente() {
            @Override
            public void desasignarCita(long idCita) {
                throw new IllegalStateException("Error temporal");
            }
        };
        CitaService servicio = new CitaService(citaDao, comprobacionPacientes, RELOJ, fallaAlLiberar);
        Cita cita = servicio.asignarCita(new DatosCita("12345678Z", 1, 1, INICIO, null));

        Cita cancelada = servicio.cancelarCita(cita.id(), "Motivo válido");
        assertEquals("Motivo válido", cancelada.motivoCancelacion());
    }

    private static class StubSolicitudPendiente implements ISolicitudService {
        private static final Solicitud PENDIENTE = new Solicitud(
                1L, "12345678Z", "MED01", 1, "Indicación", "Justificación",
                Prioridad.URGENTE, LocalDateTime.of(2026, 11, 26, 9, 0),
                EstadoSolicitud.PENDIENTE_DE_CITAR, null);

        @Override
        public Solicitud crearSolicitud(String idMedico, DatosSolicitud datos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Solicitud obtenerSolicitud(long id) {
            return PENDIENTE;
        }

        @Override
        public List<Solicitud> buscarSolicitudes(String idMedico, FiltroSolicitudes filtro) {
            return List.of();
        }

        @Override
        public List<Solicitud> solicitudesConCita(String idMedico, String dni) {
            return List.of();
        }

        @Override
        public Solicitud asignarCita(long idSolicitud, long idCita) {
            return PENDIENTE;
        }

        @Override
        public Solicitud marcarRealizada(long idSolicitud) {
            return PENDIENTE;
        }

        @Override
        public Solicitud marcarCancelada(long idSolicitud) {
            return PENDIENTE;
        }

        @Override
        public void desasignarCita(long idCita) {
        }
    }
}

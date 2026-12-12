package es.uclm.esi.iso2.servidor.gestionsolicitudes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DatosCita;
import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloGestionSolicitudes;
import es.uclm.esi.iso2.servidor.citas.CitaException;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.solicitudes.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.ISolicitudService;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU08 (DEC-052, DEC-109 y DEC-124) sobre el servicio del servidor. */
class GestionSolicitudesServicePruebasCU08Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 11, 9, 0);
    private static final String MEDICO = "medico1";
    private static final String OTRO_MEDICO = "medico2";

    private SolicitudesFalsas solicitudes;
    private CitasFalsas citas;
    private CatalogoFalso catalogo;
    private GestionSolicitudesService servicio;

    @BeforeEach
    void setUp() {
        solicitudes = new SolicitudesFalsas();
        citas = new CitasFalsas();
        catalogo = new CatalogoFalso();
        servicio = new GestionSolicitudesService(solicitudes, citas, catalogo);
    }

    private static Solicitud solicitud(long id, String medico, EstadoSolicitud estado, Long idCita) {
        return new Solicitud(id, "12345678Z", medico, 1, "Dolor torácico", "Descartar neumonía",
                Prioridad.URGENTE, FECHA, estado, idCita);
    }

    private static Cita cita(long id, int recurso, EstadoCita estado, LocalDateTime inicio) {
        return new Cita(id, "12345678Z", 1, recurso, inicio, 30, estado, "");
    }

    @Test
    @DisplayName("CP-CU08-13: El detalle de una solicitud pendiente trae el tipo y no tiene cita (CEV-6)")
    void cp13DetallePendiente() {
        solicitudes.guardar(solicitud(1, MEDICO, EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        catalogo.guardar(new TipoPrueba(1, "Radiografía de tórax", 15));

        DetalleSolicitud detalle = servicio.obtenerDetalle(MEDICO, 1);

        assertEquals(1, detalle.solicitud().id());
        assertEquals("Radiografía de tórax", detalle.nombreTipoPrueba());
        assertFalse(detalle.tieneCita());
    }

    @Test
    @DisplayName("CP-CU08-14: El detalle de una solicitud citada trae la cita y el recurso (CEV-7)")
    void cp14DetalleCitada() {
        solicitudes.guardar(solicitud(2, MEDICO, EstadoSolicitud.CITADA, 5L));
        catalogo.guardar(new TipoPrueba(1, "Radiografía de tórax", 15));
        citas.guardar(cita(5, 1, EstadoCita.PROGRAMADA, FECHA.plusDays(3)));
        citas.recursos.add(new Recurso(1, "Sala de rayos X 1"));

        DetalleSolicitud detalle = servicio.obtenerDetalle("  medico1  ", 2);

        assertTrue(detalle.tieneCita());
        assertEquals(5, detalle.cita().id());
        assertEquals("Sala de rayos X 1", detalle.nombreRecurso());
    }

    @Test
    @DisplayName("CP-CU08-15: Si el recurso no está en el catálogo el nombre queda vacío (CEV-8)")
    void cp15RecursoDesconocido() {
        solicitudes.guardar(solicitud(3, MEDICO, EstadoSolicitud.CITADA, 5L));
        catalogo.guardar(new TipoPrueba(1, "Radiografía de tórax", 15));
        citas.guardar(cita(5, 99, EstadoCita.PROGRAMADA, FECHA.plusDays(3)));

        DetalleSolicitud detalle = servicio.obtenerDetalle(MEDICO, 3);

        assertEquals("", detalle.nombreRecurso());
    }

    @Test
    @DisplayName("CP-CU08-16: Cancelar una solicitud pendiente la deja cancelada sin tocar citas (CEV-9)")
    void cp16CancelarPendiente() {
        solicitudes.guardar(solicitud(4, MEDICO, EstadoSolicitud.PENDIENTE_DE_CITAR, null));

        Solicitud cancelada = servicio.cancelarSolicitud(MEDICO, 4);

        assertEquals(EstadoSolicitud.CANCELADA, cancelada.estado());
        assertNull(cancelada.idCita());
        assertTrue(citas.canceladas.isEmpty());
        assertEquals(List.of(4L), solicitudes.marcadas);
    }

    @Test
    @DisplayName("CP-CU08-17: Cancelar una solicitud citada cancela la cita con el motivo de RN-04 (CEV-10)")
    void cp17CancelarCitada() {
        solicitudes.guardar(solicitud(5, MEDICO, EstadoSolicitud.CITADA, 7L));
        citas.guardar(cita(7, 1, EstadoCita.PROGRAMADA, FECHA.plusDays(3)));

        Solicitud cancelada = servicio.cancelarSolicitud(MEDICO, 5);

        assertEquals(EstadoSolicitud.CANCELADA, cancelada.estado());
        assertEquals(1, citas.canceladas.size());
        assertEquals("7|" + ProtocoloGestionSolicitudes.MOTIVO_CANCELACION, citas.canceladas.get(0));
    }

    @Test
    @DisplayName("CP-CU08-18: Una solicitud CITADA sin idCita se cancela sin llamar a CU13 (CEV-11)")
    void cp18CitadaSinIdCita() {
        solicitudes.guardar(solicitud(6, MEDICO, EstadoSolicitud.CITADA, null));

        Solicitud cancelada = servicio.cancelarSolicitud(MEDICO, 6);

        assertEquals(EstadoSolicitud.CANCELADA, cancelada.estado());
        assertTrue(citas.canceladas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU08-19: Una solicitud inexistente no se encuentra (CEI-7, FA-04)")
    void cp19SolicitudInexistente() {
        SolicitudException e = assertThrows(SolicitudException.class, () -> servicio.obtenerDetalle(MEDICO, 99));

        assertEquals(CodigoError.SOLICITUD_NO_ENCONTRADA, e.codigo());
    }

    @Test
    @DisplayName("CP-CU08-20: La solicitud de otro médico se trata como inexistente (CEI-8, RN-01)")
    void cp20SolicitudDeOtroMedico() {
        solicitudes.guardar(solicitud(7, OTRO_MEDICO, EstadoSolicitud.PENDIENTE_DE_CITAR, null));

        SolicitudException detalle = assertThrows(SolicitudException.class,
                () -> servicio.obtenerDetalle(MEDICO, 7));
        SolicitudException cancelar = assertThrows(SolicitudException.class,
                () -> servicio.cancelarSolicitud(MEDICO, 7));

        assertEquals(CodigoError.SOLICITUD_NO_ENCONTRADA, detalle.codigo());
        assertEquals(CodigoError.SOLICITUD_NO_ENCONTRADA, cancelar.codigo());
    }

    @Test
    @DisplayName("CP-CU08-21: Sin identificador de médico no se consulta nada (CEI-9, AVL-I2)")
    void cp21MedicoObligatorio() {
        solicitudes.guardar(solicitud(8, MEDICO, EstadoSolicitud.PENDIENTE_DE_CITAR, null));

        SolicitudException nulo = assertThrows(SolicitudException.class,
                () -> servicio.obtenerDetalle(null, 8));
        SolicitudException vacio = assertThrows(SolicitudException.class,
                () -> servicio.obtenerDetalle("   ", 8));

        assertEquals(CodigoError.CAMPO_OBLIGATORIO, nulo.codigo());
        assertEquals("idMedico", nulo.detalle());
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, vacio.codigo());
    }

    @Test
    @DisplayName("CP-CU08-22: Un identificador de médico de 21 caracteres no es válido (CEI-10, AVL-I3)")
    void cp22MedicoDemasiadoLargo() {
        solicitudes.guardar(solicitud(9, MEDICO, EstadoSolicitud.PENDIENTE_DE_CITAR, null));

        SolicitudException e = assertThrows(SolicitudException.class,
                () -> servicio.cancelarSolicitud("m".repeat(21), 9));

        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("idMedico", e.detalle());
    }

    @Test
    @DisplayName("CP-CU08-23: Si el tipo de prueba no existe se propaga TIPO_PRUEBA_NO_ENCONTRADO (CEI-11)")
    void cp23TipoInexistente() {
        solicitudes.guardar(solicitud(10, MEDICO, EstadoSolicitud.PENDIENTE_DE_CITAR, null));

        SolicitudException e = assertThrows(SolicitudException.class,
                () -> servicio.obtenerDetalle(MEDICO, 10));

        assertEquals(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, e.codigo());
    }

    @Test
    @DisplayName("CP-CU08-24: Si la cita de la solicitud no existe se propaga CITA_NO_ENCONTRADA (CEI-12)")
    void cp24CitaInexistente() {
        solicitudes.guardar(solicitud(11, MEDICO, EstadoSolicitud.CITADA, 77L));
        catalogo.guardar(new TipoPrueba(1, "Radiografía de tórax", 15));

        SolicitudException e = assertThrows(SolicitudException.class,
                () -> servicio.obtenerDetalle(MEDICO, 11));

        assertEquals(CodigoError.CITA_NO_ENCONTRADA, e.codigo());
    }

    @Test
    @DisplayName("CP-CU08-25: Un error de la cita conserva su código y detalle (CEI-13, FA-07)")
    void cp25ErrorDeCitaEnDetalle() {
        solicitudes.guardar(solicitud(12, MEDICO, EstadoSolicitud.CITADA, 78L));
        catalogo.guardar(new TipoPrueba(1, "Radiografía de tórax", 15));
        citas.errorObtener = new CitaException(CodigoError.CITA_NO_MODIFICABLE, "inicio");

        SolicitudException e = assertThrows(SolicitudException.class,
                () -> servicio.obtenerDetalle(MEDICO, 12));

        assertEquals(CodigoError.CITA_NO_MODIFICABLE, e.codigo());
        assertEquals("inicio", e.detalle());
    }

    @Test
    @DisplayName("CP-CU08-26: Una solicitud REALIZADA no se puede cancelar (CEI-14, RN-03)")
    void cp26CancelarRealizada() {
        solicitudes.guardar(solicitud(13, MEDICO, EstadoSolicitud.REALIZADA, null));

        SolicitudException e = assertThrows(SolicitudException.class,
                () -> servicio.cancelarSolicitud(MEDICO, 13));

        assertEquals(CodigoError.SOLICITUD_NO_MODIFICABLE, e.codigo());
        assertTrue(solicitudes.marcadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU08-27: Una solicitud CANCELADA no se puede volver a cancelar (CEI-15, RN-03)")
    void cp27CancelarCancelada() {
        solicitudes.guardar(solicitud(14, MEDICO, EstadoSolicitud.CANCELADA, null));

        SolicitudException e = assertThrows(SolicitudException.class,
                () -> servicio.cancelarSolicitud(MEDICO, 14));

        assertEquals(CodigoError.SOLICITUD_NO_MODIFICABLE, e.codigo());
        assertTrue(solicitudes.marcadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU08-28: Si la cita no se puede cancelar la solicitud no cambia (CEI-16, FA-07)")
    void cp28CitaNoModificable() {
        solicitudes.guardar(solicitud(15, MEDICO, EstadoSolicitud.CITADA, 80L));
        citas.guardar(cita(80, 1, EstadoCita.CANCELADA, FECHA.plusDays(3)));

        SolicitudException e = assertThrows(SolicitudException.class,
                () -> servicio.cancelarSolicitud(MEDICO, 15));

        assertEquals(CodigoError.CITA_NO_MODIFICABLE, e.codigo());
        assertTrue(solicitudes.marcadas.isEmpty());
        assertEquals(EstadoSolicitud.CITADA, solicitudes.obtenerSolicitud(15).estado());
    }

    @Test
    @DisplayName("CP-CU08-29: Si la cita de una CITADA no existe no se cancela la solicitud (CEI-17)")
    void cp29CitaInexistenteAlCancelar() {
        solicitudes.guardar(solicitud(16, MEDICO, EstadoSolicitud.CITADA, 81L));

        SolicitudException e = assertThrows(SolicitudException.class,
                () -> servicio.cancelarSolicitud(MEDICO, 16));

        assertEquals(CodigoError.CITA_NO_ENCONTRADA, e.codigo());
        assertTrue(solicitudes.marcadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU08-30: Un error al marcar cancelada se propaga sin cambiar la solicitud (CEI-18)")
    void cp30ErrorAlMarcarCancelada() {
        solicitudes.guardar(solicitud(17, MEDICO, EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        solicitudes.errorMarcar = new SolicitudException(CodigoError.SOLICITUD_NO_MODIFICABLE);

        SolicitudException e = assertThrows(SolicitudException.class,
                () -> servicio.cancelarSolicitud(MEDICO, 17));

        assertEquals(CodigoError.SOLICITUD_NO_MODIFICABLE, e.codigo());
        assertEquals(EstadoSolicitud.PENDIENTE_DE_CITAR, solicitudes.obtenerSolicitud(17).estado());
    }

    private static final class SolicitudesFalsas implements ISolicitudService {

        private final Map<Long, Solicitud> datos = new LinkedHashMap<>();
        private final List<Long> marcadas = new ArrayList<>();
        private RuntimeException errorMarcar;

        void guardar(Solicitud solicitud) {
            datos.put(solicitud.id(), solicitud);
        }

        @Override
        public Solicitud crearSolicitud(String idMedico, DatosSolicitud datos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Solicitud obtenerSolicitud(long id) {
            Solicitud solicitud = datos.get(id);
            if (solicitud == null) {
                throw new SolicitudException(CodigoError.SOLICITUD_NO_ENCONTRADA);
            }
            return solicitud;
        }

        @Override
        public List<Solicitud> buscarSolicitudes(String idMedico, FiltroSolicitudes filtro) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Solicitud> solicitudesConCita(String idMedico, String dni) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Solicitud asignarCita(long idSolicitud, long idCita) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Solicitud marcarRealizada(long idSolicitud) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Solicitud marcarCancelada(long idSolicitud) {
            if (errorMarcar != null) {
                throw errorMarcar;
            }
            marcadas.add(idSolicitud);
            Solicitud actual = obtenerSolicitud(idSolicitud);
            Solicitud cancelada = new Solicitud(actual.id(), actual.dniPaciente(), actual.idMedico(),
                    actual.idTipoPrueba(), actual.indicacionClinica(), actual.justificacion(),
                    actual.prioridad(), actual.fechaSolicitud(), EstadoSolicitud.CANCELADA, null);
            datos.put(idSolicitud, cancelada);
            return cancelada;
        }

        @Override
        public void desasignarCita(long idCita) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class CitasFalsas implements ICitaService {

        private final Map<Long, Cita> datos = new LinkedHashMap<>();
        private final List<Recurso> recursos = new ArrayList<>();
        private final List<String> canceladas = new ArrayList<>();
        private RuntimeException errorObtener;
        private RuntimeException errorCancelar;

        void guardar(Cita cita) {
            datos.put(cita.id(), cita);
        }

        @Override
        public Cita asignarCita(DatosCita datos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Cita> buscarCitas(String dni, LocalDate desde, LocalDate hasta, EstadoCita estado) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Cita reprogramarCita(long id, Integer idRecurso, LocalDateTime inicio, Integer duracionMinutos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Cita cancelarCita(long id, String motivo) {
            if (errorCancelar != null) {
                throw errorCancelar;
            }
            Cita actual = obtenerCita(id);
            if (actual.estado() != EstadoCita.PROGRAMADA || !actual.inicio().isAfter(FECHA.plusDays(1))) {
                throw new CitaException(CodigoError.CITA_NO_MODIFICABLE);
            }
            canceladas.add(id + "|" + motivo);
            Cita cancelada = actual.conEstado(EstadoCita.CANCELADA, motivo);
            datos.put(id, cancelada);
            return cancelada;
        }

        @Override
        public List<TipoPrueba> listarTiposPrueba() {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Recurso> listarRecursos() {
            return recursos;
        }

        @Override
        public Cita obtenerCita(long id) {
            if (errorObtener != null) {
                throw errorObtener;
            }
            Cita cita = datos.get(id);
            if (cita == null) {
                throw new CitaException(CodigoError.CITA_NO_ENCONTRADA);
            }
            return cita;
        }

        @Override
        public Cita marcarRealizada(long id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Cita marcarCancelada(long id, String motivo) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int cancelarCitasPendientes(String dni, String motivo) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class CatalogoFalso implements ICatalogoPruebas {

        private final Map<Integer, TipoPrueba> tipos = new LinkedHashMap<>();

        void guardar(TipoPrueba tipo) {
            tipos.put(tipo.id(), tipo);
        }

        @Override
        public List<TipoPrueba> listarTiposPruebaActivos() {
            return List.copyOf(tipos.values());
        }

        @Override
        public TipoPrueba obtenerTipoPrueba(int id) {
            return Optional.ofNullable(tipos.get(id))
                    .orElseThrow(() -> new SolicitudException(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO));
        }
    }
}

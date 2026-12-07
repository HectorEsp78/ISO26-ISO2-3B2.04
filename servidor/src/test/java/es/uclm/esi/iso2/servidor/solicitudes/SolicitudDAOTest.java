package es.uclm.esi.iso2.servidor.solicitudes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de {@link SolicitudDAO} sobre H2.
 */
class SolicitudDAOTest {

    private static final LocalDateTime DIA = LocalDateTime.of(2026, 11, 26, 10, 0);
    private static final String MEDICO = "dr.garcia";
    private static final String OTRO_MEDICO = "dr.lopez";
    private static final String ACTIVO = "12345678Z";
    private static final String OTRO_ACTIVO = "X1234567L";

    private SolicitudDAO dao;

    @BeforeEach
    void preparar() {
        dao = new SolicitudDAO(BaseDatosSolicitudes.nueva());
    }

    @Test
    void insertarAsignaIdYSePuedeBuscar() {
        Solicitud guardada = dao.insertar(nueva(ACTIVO, MEDICO, 1, Prioridad.URGENTE, DIA,
                EstadoSolicitud.PENDIENTE_DE_CITAR, null));

        assertTrue(guardada.id() > 0);
        Solicitud leida = dao.buscarPorId(guardada.id()).orElseThrow();
        assertEquals(guardada, leida);
    }

    @Test
    void buscarPorIdInexistenteDevuelveVacio() {
        assertTrue(dao.buscarPorId(999).isEmpty());
    }

    @Test
    void buscarOrdenaYFiltra() {
        Solicitud s1 = dao.insertar(nueva(ACTIVO, MEDICO, 1, Prioridad.URGENTE, DIA,
                EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        Solicitud s2 = dao.insertar(nueva(OTRO_ACTIVO, MEDICO, 2, Prioridad.PREFERENTE,
                DIA.plusHours(1), EstadoSolicitud.CITADA, 100L));
        Solicitud s3 = dao.insertar(nueva(ACTIVO, MEDICO, 3, Prioridad.ORDINARIO,
                DIA.plusHours(2), EstadoSolicitud.CANCELADA, null));
        dao.insertar(nueva(ACTIVO, OTRO_MEDICO, 1, Prioridad.URGENTE, DIA,
                EstadoSolicitud.PENDIENTE_DE_CITAR, null));

        assertEquals(List.of(s1, s2, s3), dao.buscar(MEDICO, FiltroSolicitudes.SIN_FILTROS));
        assertEquals(List.of(s1, s3), dao.buscar(MEDICO,
                new FiltroSolicitudes(ACTIVO, null, null, null)));
        assertEquals(List.of(s2), dao.buscar(MEDICO,
                new FiltroSolicitudes(null, EstadoSolicitud.CITADA, null, null)));
        assertEquals(List.of(s1, s2, s3), dao.buscar(MEDICO,
                new FiltroSolicitudes(null, null, DIA.toLocalDate(), DIA.toLocalDate())));
        assertEquals(List.of(s1), dao.buscar(MEDICO, new FiltroSolicitudes(ACTIVO,
                EstadoSolicitud.PENDIENTE_DE_CITAR, DIA.toLocalDate(), DIA.toLocalDate())));
        assertTrue(dao.buscar(MEDICO, new FiltroSolicitudes(null, null,
                DIA.toLocalDate().plusDays(1), null)).isEmpty());
        assertTrue(dao.buscar(MEDICO, new FiltroSolicitudes(null, null, null,
                DIA.toLocalDate().minusDays(1))).isEmpty());
        assertEquals(1, dao.buscar(OTRO_MEDICO, FiltroSolicitudes.SIN_FILTROS).size());
    }

    @Test
    void conCitaFiltraPorMedicoYDni() {
        Solicitud citada = dao.insertar(nueva(OTRO_ACTIVO, MEDICO, 2, Prioridad.PREFERENTE,
                DIA, EstadoSolicitud.CITADA, 100L));
        dao.insertar(nueva(ACTIVO, MEDICO, 1, Prioridad.URGENTE, DIA,
                EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        dao.insertar(nueva(ACTIVO, OTRO_MEDICO, 1, Prioridad.URGENTE, DIA,
                EstadoSolicitud.CITADA, 200L));

        assertEquals(List.of(citada), dao.conCita(MEDICO, null));
        assertEquals(List.of(citada), dao.conCita(MEDICO, OTRO_ACTIVO));
        assertTrue(dao.conCita(MEDICO, ACTIVO).isEmpty());
        assertTrue(dao.conCita(OTRO_MEDICO, ACTIVO).size() == 1);
    }

    @Test
    void asignarCitaSoloSiEstaPendiente() {
        Solicitud pendiente = dao.insertar(nueva(ACTIVO, MEDICO, 1, Prioridad.URGENTE, DIA,
                EstadoSolicitud.PENDIENTE_DE_CITAR, null));

        assertTrue(dao.asignarCita(pendiente.id(), 77));
        Solicitud citada = dao.buscarPorId(pendiente.id()).orElseThrow();
        assertEquals(EstadoSolicitud.CITADA, citada.estado());
        assertEquals(77L, citada.idCita());
        assertFalse(dao.asignarCita(pendiente.id(), 78));
        assertFalse(dao.asignarCita(999, 79));
    }

    @Test
    void asignarLaMismaCitaADosSolicitudesLanzaNoModificable() {
        Solicitud primera = dao.insertar(nueva(ACTIVO, MEDICO, 1, Prioridad.URGENTE, DIA,
                EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        Solicitud segunda = dao.insertar(nueva(OTRO_ACTIVO, MEDICO, 2, Prioridad.PREFERENTE, DIA,
                EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        assertTrue(dao.asignarCita(primera.id(), 88));

        SolicitudException e = assertThrows(SolicitudException.class,
                () -> dao.asignarCita(segunda.id(), 88));
        assertEquals(CodigoError.SOLICITUD_NO_MODIFICABLE, e.codigo());
    }

    @Test
    void marcarRealizadaSoloSiEstaCitada() {
        Solicitud pendiente = dao.insertar(nueva(ACTIVO, MEDICO, 1, Prioridad.URGENTE, DIA,
                EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        assertFalse(dao.marcarRealizada(pendiente.id()));

        assertTrue(dao.asignarCita(pendiente.id(), 99));
        assertTrue(dao.marcarRealizada(pendiente.id()));
        assertEquals(EstadoSolicitud.REALIZADA, dao.buscarPorId(pendiente.id()).orElseThrow().estado());
        assertFalse(dao.marcarRealizada(pendiente.id()));
    }

    @Test
    void marcarCanceladaDesdePendienteYCitada() {
        Solicitud pendiente = dao.insertar(nueva(ACTIVO, MEDICO, 1, Prioridad.URGENTE, DIA,
                EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        Solicitud citada = dao.insertar(nueva(OTRO_ACTIVO, MEDICO, 2, Prioridad.PREFERENTE, DIA,
                EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        dao.asignarCita(citada.id(), 101);

        assertTrue(dao.marcarCancelada(pendiente.id()));
        assertTrue(dao.marcarCancelada(citada.id()));
        assertEquals(EstadoSolicitud.CANCELADA, dao.buscarPorId(pendiente.id()).orElseThrow().estado());
        assertEquals(EstadoSolicitud.CANCELADA, dao.buscarPorId(citada.id()).orElseThrow().estado());
        assertFalse(dao.marcarCancelada(pendiente.id()));
    }

    @Test
    void desasignarCitaDevuelveLaSolicitudAPendiente() {
        Solicitud pendiente = dao.insertar(nueva(ACTIVO, MEDICO, 1, Prioridad.URGENTE, DIA,
                EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        dao.asignarCita(pendiente.id(), 55);
        assertTrue(dao.buscarPorCita(55).isPresent());

        assertTrue(dao.desasignarCita(55));
        Solicitud liberada = dao.buscarPorId(pendiente.id()).orElseThrow();
        assertEquals(EstadoSolicitud.PENDIENTE_DE_CITAR, liberada.estado());
        assertNull(liberada.idCita());
        assertTrue(dao.buscarPorCita(55).isEmpty());
        assertFalse(dao.desasignarCita(55));
    }

    private static Solicitud nueva(String dni, String medico, int tipo, Prioridad prioridad,
            LocalDateTime fecha, EstadoSolicitud estado, Long idCita) {
        return new Solicitud(0, dni, medico, tipo, "Indicación", "Justificación", prioridad, fecha,
                estado, idCita);
    }
}

package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloGestionSolicitudes;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU08 (DEC-052, DEC-059 y DEC-109) sobre el servicio en memoria. */
class ServicioGestionSolicitudesEnMemoriaPruebasCU08Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime HOY = LocalDateTime.of(2026, 12, 11, 10, 0);
    private static final String MEDICO = "medico1";

    private ServicioGestionSolicitudesEnMemoria servicio;

    @BeforeEach
    void setUp() {
        servicio = new ServicioGestionSolicitudesEnMemoria(
                Clock.fixed(HOY.atZone(ZONA).toInstant(), ZONA));
        servicio.anadirCita(new Cita(1, "12345678Z", 2, 2, HOY.plusDays(5), 30,
                EstadoCita.PROGRAMADA, ""));
        servicio.anadirCita(new Cita(2, "12345678Z", 4, 4, HOY.minusDays(1), 30,
                EstadoCita.REALIZADA, ""));
        servicio.anadirCita(new Cita(3, "12345678Z", 1, 1, HOY.plusDays(2), 30,
                EstadoCita.CANCELADA, "Cancelada"));
        servicio.anadirCita(new Cita(4, "12345678Z", 4, 4, HOY.plusDays(2), 30,
                EstadoCita.REALIZADA, ""));
        servicio.anadirCita(new Cita(5, "12345678Z", 1, 1, HOY.minusDays(1), 30,
                EstadoCita.PROGRAMADA, ""));
        servicio.anadirSolicitud(solicitud(1, MEDICO, 1, EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        servicio.anadirSolicitud(solicitud(2, MEDICO, 2, EstadoSolicitud.CITADA, 1L));
        servicio.anadirSolicitud(solicitud(3, MEDICO, 4, EstadoSolicitud.REALIZADA, 2L));
        servicio.anadirSolicitud(solicitud(4, "medico2", 3, EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        servicio.anadirSolicitud(solicitud(5, MEDICO, 2, EstadoSolicitud.CITADA, 99L));
        servicio.anadirSolicitud(solicitud(7, MEDICO, 99, EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        servicio.anadirSolicitud(solicitud(8, MEDICO, 1, EstadoSolicitud.CITADA, 3L));
        servicio.anadirSolicitud(solicitud(9, MEDICO, 4, EstadoSolicitud.CITADA, 4L));
        servicio.anadirSolicitud(solicitud(10, MEDICO, 1, EstadoSolicitud.CITADA, 5L));
        servicio.anadirSolicitud(solicitud(11, MEDICO, 2, EstadoSolicitud.CITADA, 98L));
        servicio.anadirSolicitud(solicitud(12, MEDICO, 1, EstadoSolicitud.CITADA, null));
    }

    private static Solicitud solicitud(long id, String medico, int tipo, EstadoSolicitud estado, Long idCita) {
        return new Solicitud(id, "12345678Z", medico, tipo, "Dolor torácico", "Descartar neumonía",
                Prioridad.URGENTE, HOY.minusDays(2), estado, idCita);
    }

    @Test
    @DisplayName("CP-CU08-84: El catálogo en memoria tiene los cinco tipos activos (CEV-41)")
    void cp84ListarTipos() {
        List<String> nombres = servicio.listarTiposPrueba().stream().map(t -> t.nombre()).toList();

        assertEquals(5, nombres.size());
        assertTrue(nombres.contains("Radiografía de tórax"));
        assertTrue(nombres.contains("Ecografía abdominal"));
        assertTrue(nombres.contains("Mamografía"));
        assertTrue(nombres.contains("TAC craneal"));
        assertTrue(nombres.contains("Resonancia magnética de rodilla"));
    }

    @Test
    @DisplayName("CP-CU08-85: Los datos de ejemplo dejan tres solicitudes al médico y una fuera (CEV-42)")
    void cp85DatosDeEjemplo() {
        ServicioGestionSolicitudesEnMemoria ejemplo = ServicioGestionSolicitudesEnMemoria
                .conDatosDeEjemplo(MEDICO);

        assertEquals(3, ejemplo.buscar(MEDICO, FiltroSolicitudes.SIN_FILTROS).size());
        assertEquals(0, ejemplo.buscar("medico9", FiltroSolicitudes.SIN_FILTROS).size());
    }

    @Test
    @DisplayName("CP-CU08-86: El detalle pendiente trae el nombre del tipo y no tiene cita (CEV-43)")
    void cp86DetallePendiente() {
        DetalleSolicitud detalle = servicio.obtenerDetalle(MEDICO, 1);

        assertEquals("Radiografía de tórax", detalle.nombreTipoPrueba());
        assertFalse(detalle.tieneCita());
    }

    @Test
    @DisplayName("CP-CU08-87: El detalle citado trae la cita y el nombre del recurso (CEV-44)")
    void cp87DetalleCitada() {
        DetalleSolicitud detalle = servicio.obtenerDetalle(MEDICO, 2);

        assertTrue(detalle.tieneCita());
        assertEquals(1, detalle.cita().id());
        assertEquals("Ecógrafo 1", detalle.nombreRecurso());
    }

    @Test
    @DisplayName("CP-CU08-88: Un tipo desconocido deja el nombre del tipo vacío (CEV-45)")
    void cp88TipoDesconocido() {
        DetalleSolicitud detalle = servicio.obtenerDetalle(MEDICO, 7);

        assertEquals("", detalle.nombreTipoPrueba());
        assertFalse(detalle.tieneCita());
    }

    @Test
    @DisplayName("CP-CU08-89: Si la cita no está en memoria el detalle se muestra sin cita (CEV-46)")
    void cp89CitaDesconocida() {
        DetalleSolicitud detalle = servicio.obtenerDetalle(MEDICO, 5);

        assertFalse(detalle.tieneCita());
        assertEquals("", detalle.nombreRecurso());
    }

    @Test
    @DisplayName("CP-CU08-90: La solicitud de otro médico no existe para este médico (CEI-43, RN-01)")
    void cp90OtroMedico() {
        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicio.obtenerDetalle(MEDICO, 4));

        assertEquals(CodigoError.SOLICITUD_NO_ENCONTRADA, e.codigo());
    }

    @Test
    @DisplayName("CP-CU08-91: Una solicitud inexistente no se encuentra (CEI-44, FA-04)")
    void cp91Inexistente() {
        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicio.obtenerDetalle(MEDICO, 99));

        assertEquals(CodigoError.SOLICITUD_NO_ENCONTRADA, e.codigo());
    }

    @Test
    @DisplayName("CP-CU08-92: Sin identificador de médico no se consulta nada (CEI-45, AVL-I7)")
    void cp92MedicoObligatorio() {
        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicio.obtenerDetalle("  ", 1));

        assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
        assertEquals("idMedico", e.detalle());
    }

    @Test
    @DisplayName("CP-CU08-93: Un médico de 21 caracteres no es válido (CEI-46, AVL-I8)")
    void cp93MedicoDemasiadoLargo() {
        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicio.cancelar("m".repeat(21), 1));

        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("idMedico", e.detalle());
    }

    @Test
    @DisplayName("CP-CU08-94: Cancelar una solicitud pendiente la deja cancelada (CEV-47)")
    void cp94CancelarPendiente() {
        Solicitud cancelada = servicio.cancelar(MEDICO, 1);

        assertEquals(EstadoSolicitud.CANCELADA, cancelada.estado());
        assertNull(cancelada.idCita());
        assertEquals(EstadoCita.PROGRAMADA, servicio.cita(1).orElseThrow().estado());
    }

    @Test
    @DisplayName("CP-CU08-95: Cancelar una solicitud citada cancela la cita con el motivo (CEV-48, RN-04)")
    void cp95CancelarCitada() {
        Solicitud cancelada = servicio.cancelar(MEDICO, 2);
        Cita cita = servicio.cita(1).orElseThrow();

        assertEquals(EstadoSolicitud.CANCELADA, cancelada.estado());
        assertNull(cancelada.idCita());
        assertEquals(EstadoCita.CANCELADA, cita.estado());
        assertEquals(ProtocoloGestionSolicitudes.MOTIVO_CANCELACION, cita.motivoCancelacion());
    }

    @Test
    @DisplayName("CP-CU08-96: Una solicitud CITADA sin idCita se cancela sin tocar citas (CEV-49)")
    void cp96CitadaSinIdCita() {
        Solicitud cancelada = servicio.cancelar(MEDICO, 12);

        assertEquals(EstadoSolicitud.CANCELADA, cancelada.estado());
        assertEquals(EstadoCita.PROGRAMADA, servicio.cita(1).orElseThrow().estado());
    }

    @Test
    @DisplayName("CP-CU08-97: Una solicitud REALIZADA no se puede cancelar (CEI-47, RN-03)")
    void cp97CancelarRealizada() {
        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicio.cancelar(MEDICO, 3));

        assertEquals(CodigoError.SOLICITUD_NO_MODIFICABLE, e.codigo());
    }

    @Test
    @DisplayName("CP-CU08-98: Una cita CANCELADA no se puede cancelar otra vez (CEI-48)")
    void cp98CitaCancelada() {
        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicio.cancelar(MEDICO, 8));

        assertEquals(CodigoError.CITA_NO_MODIFICABLE, e.codigo());
        assertEquals(EstadoSolicitud.CITADA, servicio.obtenerDetalle(MEDICO, 8).solicitud().estado());
    }

    @Test
    @DisplayName("CP-CU08-99: Una cita REALIZADA no se puede cancelar (CEI-49)")
    void cp99CitaRealizada() {
        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicio.cancelar(MEDICO, 9));

        assertEquals(CodigoError.CITA_NO_MODIFICABLE, e.codigo());
    }

    @Test
    @DisplayName("CP-CU08-100: Una cita que ya empezó no se puede cancelar (CEI-50, FA-07)")
    void cp100CitaEmpezada() {
        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicio.cancelar(MEDICO, 10));

        assertEquals(CodigoError.CITA_NO_MODIFICABLE, e.codigo());
        assertEquals(EstadoSolicitud.CITADA, servicio.obtenerDetalle(MEDICO, 10).solicitud().estado());
    }

    @Test
    @DisplayName("CP-CU08-101: Si falta la cita de una CITADA no se cancela la solicitud (CEI-51)")
    void cp101CitaDesconocida() {
        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicio.cancelar(MEDICO, 11));

        assertEquals(CodigoError.CITA_NO_MODIFICABLE, e.codigo());
        assertEquals(EstadoSolicitud.CITADA, servicio.obtenerDetalle(MEDICO, 11).solicitud().estado());
    }

    @Test
    @DisplayName("CP-CU08-102: La cita de otro médico se trata como inexistente (CEI-52, RN-01)")
    void cp102CancelarDeOtroMedico() {
        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicio.cancelar(MEDICO, 4));

        assertEquals(CodigoError.SOLICITUD_NO_ENCONTRADA, e.codigo());
    }

    @Test
    @DisplayName("CP-CU08-103: Cancelar una solicitud inexistente no la encuentra (CEI-53)")
    void cp103CancelarInexistente() {
        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class,
                () -> servicio.cancelar(MEDICO, 123));

        assertEquals(CodigoError.SOLICITUD_NO_ENCONTRADA, e.codigo());
    }

    @Test
    @DisplayName("CP-CU08-104: El acceso a citas distingue entre existente y ausente (CEV-50)")
    void cp104AccesoACitas() {
        assertTrue(servicio.cita(1).isPresent());
        assertTrue(servicio.cita(99).isEmpty());
    }
}

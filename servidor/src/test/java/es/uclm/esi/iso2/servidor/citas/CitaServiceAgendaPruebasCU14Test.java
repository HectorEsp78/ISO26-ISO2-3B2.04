package es.uclm.esi.iso2.servidor.citas;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosCita;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitas;
import es.uclm.esi.iso2.servidor.agendas.AgendaDAO;
import es.uclm.esi.iso2.servidor.agendas.AgendaService;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;

/**
 * Pruebas cruzadas del CU14 (DEC-052): integración blanda de la agenda con las citas de CU13
 * (RN-09, CA-13, DEC-117 y DEC-122), diseñadas con la skill {@code pruebas-cu}.
 *
 * <p>Casos {@code CP-CU14-87} a {@code CP-CU14-95}. Usan un {@link CitaService} y un
 * {@link AgendaService} reales sobre la misma base de datos H2 ({@link BaseDatosCitas}), con la
 * agenda de ejemplo del recurso 1 para el miércoles 09/12/2026 (F1 08-10 y F3 11-14 disponibles,
 * F2 10-11 y F4 14-15 bloqueadas). Las citas son del tipo 1 (15 minutos) para un paciente activo.
 * El momento actual está fijado en el miércoles 2026-12-02 a las 10:00.</p>
 */
class CitaServiceAgendaPruebasCU14Test {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

    private static final long AGENDA_1 = 1;
    private static final long F1 = 1;

    private AgendaService agendas;
    private CitaService servicio;

    @BeforeEach
    void setUp() {
        FabricaConexiones conexiones = BaseDatosCitas.nueva();
        agendas = new AgendaService(new AgendaDAO(conexiones), HOY);
        servicio = new CitaService(new CitaDAO(conexiones), new PacientesSimulados(), HOY, null, agendas);
    }

    @AfterEach
    void tearDown() {
        servicio = null;
        agendas = null;
    }

    /** Fecha y hora de diciembre de 2026 (el 9 es miércoles y el 12 sábado). */
    private static LocalDateTime dic(int dia, int hora, int minuto) {
        return LocalDateTime.of(2026, 12, dia, hora, minuto);
    }

    private static DatosCita cita(int recurso, LocalDateTime inicio) {
        return new DatosCita(PacientesSimulados.ACTIVO, 1, recurso, inicio, null);
    }

    private static void assertRechazo(CodigoError codigo, Executable operacion) {
        CitaException e = assertThrows(CitaException.class, operacion);
        assertEquals(codigo, e.codigo());
        assertEquals(ProtocoloCitas.CAMPO_INICIO, e.detalle());
    }

    @Test
    @DisplayName("CP-CU14-87: Cita dentro de una franja DISPONIBLE de la agenda: queda PROGRAMADA (RN-09)")
    void cp87CitaEnFranjaDisponible() {
        Cita cita = servicio.asignarCita(cita(1, dic(9, 9, 0)));

        assertEquals(EstadoCita.PROGRAMADA, cita.estado());
        assertEquals(dic(9, 9, 15), cita.fin());
    }

    @Test
    @DisplayName("CP-CU14-88: Cita en una franja BLOQUEADA: FUERA_DE_AGENDA (RN-05, RN-09)")
    void cp88CitaEnFranjaBloqueada() {
        assertRechazo(CodigoError.FUERA_DE_AGENDA, () -> servicio.asignarCita(cita(1, dic(9, 10, 15))));
    }

    @Test
    @DisplayName("CP-CU14-89: Cita de un recurso sin agenda en día laborable: se aplica DEC-044 y queda PROGRAMADA")
    void cp89SinAgendaLaborable() {
        assertEquals(EstadoCita.PROGRAMADA, servicio.asignarCita(cita(2, dic(9, 10, 0))).estado());
    }

    @Test
    @DisplayName("CP-CU14-90: Cita de un recurso sin agenda en sábado: se aplica DEC-044 y FUERA_DE_HORARIO (CA-13)")
    void cp90SinAgendaSabado() {
        assertRechazo(CodigoError.FUERA_DE_HORARIO, () -> servicio.asignarCita(cita(2, dic(12, 10, 0))));
    }

    @Test
    @DisplayName("CP-CU14-91: Cita en sábado dentro de una franja de la agenda: la agenda tiene prioridad sobre DEC-044")
    void cp91AgendaEnSabado() {
        long id = agendas.crearAgenda(new DatosAgenda(2, LocalDate.of(2026, 12, 12), LocalTime.of(9, 0),
                LocalTime.of(12, 0), null)).id();
        agendas.anadirFranja(id, new DatosFranja(LocalTime.of(9, 0), LocalTime.of(12, 0),
                EstadoFranja.DISPONIBLE, null));

        assertEquals(EstadoCita.PROGRAMADA, servicio.asignarCita(cita(2, dic(12, 10, 0))).estado());
    }

    @Test
    @DisplayName("CP-CU14-92: Cita en una franja disponible de una agenda CERRADA: FUERA_DE_AGENDA (DEC-122)")
    void cp92AgendaCerrada() {
        agendas.cerrarAgenda(AGENDA_1);

        assertRechazo(CodigoError.FUERA_DE_AGENDA, () -> servicio.asignarCita(cita(1, dic(9, 9, 0))));
    }

    @Test
    @DisplayName("CP-CU14-93: Tras eliminar la agenda, ese recurso y día vuelven a DEC-044 (DEC-122)")
    void cp93TrasEliminarAgenda() {
        agendas.eliminarAgenda(AGENDA_1);

        assertEquals(EstadoCita.PROGRAMADA, servicio.asignarCita(cita(1, dic(9, 10, 15))).estado());
    }

    @Test
    @DisplayName("CP-CU14-94: Tras bloquear una franja, ya no se puede citar en ella (CA-07)")
    void cp94TrasBloquearFranja() {
        agendas.bloquearFranja(AGENDA_1, F1, "Avería");

        assertRechazo(CodigoError.FUERA_DE_AGENDA, () -> servicio.asignarCita(cita(1, dic(9, 9, 0))));
    }

    @Test
    @DisplayName("CP-CU14-95: Reprogramar una cita a una franja bloqueada: FUERA_DE_AGENDA y la cita no cambia")
    void cp95ReprogramarAFranjaBloqueada() {
        Cita cita = servicio.asignarCita(cita(1, dic(9, 9, 0)));

        assertRechazo(CodigoError.FUERA_DE_AGENDA,
                () -> servicio.reprogramarCita(cita.id(), null, dic(9, 14, 15), null));
        assertEquals(dic(9, 9, 0), servicio.obtenerCita(cita.id()).inicio());
    }
}

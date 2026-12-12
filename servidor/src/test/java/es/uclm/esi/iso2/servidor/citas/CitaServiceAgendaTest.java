package es.uclm.esi.iso2.servidor.citas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosCita;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitas;
import es.uclm.esi.iso2.servidor.agendas.AgendaDAO;
import es.uclm.esi.iso2.servidor.agendas.AgendaService;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * Integración de CU14 con CU13 (DEC-117 y DEC-122): si hay agenda para el recurso y el día, la cita
 * debe caber en una única franja {@code DISPONIBLE}; si no hay agenda, se aplica DEC-044. El
 * momento actual está fijado en el miércoles 2026-12-02 a las 10:00.
 */
class CitaServiceAgendaTest {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

    private FabricaConexiones conexiones;
    private AgendaService agendas;
    private CitaService servicio;

    @BeforeEach
    void setUp() {
        conexiones = BaseDatosCitas.nueva();
        agendas = new AgendaService(new AgendaDAO(conexiones), HOY);
        servicio = new CitaService(new CitaDAO(conexiones), new PacientesSimulados(), HOY, null, agendas);
    }

    private static LocalDateTime dic(int dia, int hora, int minuto) {
        return LocalDateTime.of(2026, 12, dia, hora, minuto);
    }

    private static DatosCita datos(int recurso, LocalDateTime inicio, Integer duracion) {
        return new DatosCita(PacientesSimulados.ACTIVO, 1, recurso, inicio, duracion);
    }

    private long crearAgenda(int recurso, int dia) {
        return agendas.crearAgenda(new DatosAgenda(recurso, LocalDate.of(2026, 12, dia), LocalTime.of(8, 0),
                LocalTime.of(20, 0), null)).id();
    }

    private void franja(long idAgenda, int horaInicio, int horaFin) {
        agendas.anadirFranja(idAgenda, new DatosFranja(LocalTime.of(horaInicio, 0), LocalTime.of(horaFin, 0),
                EstadoFranja.DISPONIBLE, null));
    }

    private static void assertCodigo(CodigoError esperado, String detalle, Executable operacion) {
        CitaException e = assertThrows(CitaException.class, operacion);
        assertEquals(esperado, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    @Test
    void sinAgendaAplicaDec044() {
        assertEquals(3, servicio.asignarCita(datos(3, dic(9, 10, 0), null)).idRecurso());
        assertCodigo(CodigoError.FUERA_DE_HORARIO, ProtocoloCitas.CAMPO_INICIO,
                () -> servicio.asignarCita(datos(3, dic(9, 7, 0), null)));
        assertCodigo(CodigoError.FUERA_DE_HORARIO, ProtocoloCitas.CAMPO_INICIO,
                () -> servicio.asignarCita(datos(3, dic(12, 10, 0), null)));
    }

    @Test
    void agendaDisponiblePermiteLaCita() {
        long id = crearAgenda(2, 9);
        franja(id, 9, 11);
        Cita cita = servicio.asignarCita(datos(2, dic(9, 9, 30), 30));
        assertEquals(2, cita.idRecurso());
    }

    @Test
    void citaFueraDeFranjaLanzaFueraDeAgenda() {
        long id = crearAgenda(2, 9);
        franja(id, 9, 11);
        assertCodigo(CodigoError.FUERA_DE_AGENDA, ProtocoloCitas.CAMPO_INICIO,
                () -> servicio.asignarCita(datos(2, dic(9, 12, 0), null)));
    }

    @Test
    void laAgendaTienePrioridadSobreDec044() {
        long id = crearAgenda(2, 9);
        franja(id, 9, 10);
        assertCodigo(CodigoError.FUERA_DE_AGENDA, ProtocoloCitas.CAMPO_INICIO,
                () -> servicio.asignarCita(datos(2, dic(9, 15, 0), null)));
    }

    @Test
    void laCitaDebeCaberDentroDeLaAperturaYElCierreDeLaAgenda() {
        long id = crearAgenda(2, 9);
        franja(id, 9, 10);
        assertCodigo(CodigoError.FUERA_DE_AGENDA, ProtocoloCitas.CAMPO_INICIO,
                () -> servicio.asignarCita(datos(2, dic(9, 8, 0), 30)));
    }

    @Test
    void agendaCerradaLanzaFueraDeAgenda() {
        long id = crearAgenda(2, 9);
        franja(id, 9, 11);
        agendas.cerrarAgenda(id);
        assertCodigo(CodigoError.FUERA_DE_AGENDA, ProtocoloCitas.CAMPO_INICIO,
                () -> servicio.asignarCita(datos(2, dic(9, 9, 30), null)));
    }

    @Test
    void citaQueCruzaDosFranjasLanzaFueraDeAgenda() {
        long id = crearAgenda(2, 9);
        franja(id, 9, 10);
        franja(id, 10, 11);
        assertCodigo(CodigoError.FUERA_DE_AGENDA, ProtocoloCitas.CAMPO_INICIO,
                () -> servicio.asignarCita(datos(2, dic(9, 9, 30), 60)));
    }

    @Test
    void reprogramarTambienCompruebaLaAgenda() {
        long id = crearAgenda(2, 9);
        franja(id, 9, 11);
        Cita cita = servicio.asignarCita(datos(2, dic(9, 9, 30), null));
        assertCodigo(CodigoError.FUERA_DE_AGENDA, ProtocoloCitas.CAMPO_INICIO,
                () -> servicio.reprogramarCita(cita.id(), null, dic(9, 12, 0), null));
    }

    @Test
    void sinServicioDeAgendasSeIgnoraLaAgendaYAplicaDec044() {
        long id = crearAgenda(2, 9);
        franja(id, 9, 10);
        CitaService sinAgendas = new CitaService(new CitaDAO(conexiones), new PacientesSimulados(), HOY);
        assertEquals(2, sinAgendas.asignarCita(datos(2, dic(9, 15, 0), null)).idRecurso());
        assertCodigo(CodigoError.FUERA_DE_HORARIO, ProtocoloCitas.CAMPO_INICIO,
                () -> sinAgendas.asignarCita(datos(2, dic(9, 7, 0), null)));
    }
}

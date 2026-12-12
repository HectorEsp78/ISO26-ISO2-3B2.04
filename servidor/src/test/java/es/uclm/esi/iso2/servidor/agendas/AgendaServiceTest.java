package es.uclm.esi.iso2.servidor.agendas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.EstadoAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.dominio.ResultadoAgenda;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * Reglas de negocio de CU14. Cada test usa una base de datos H2 nueva con los scripts de MySQL y
 * fija el momento actual en el miércoles 2026-12-02 a las 10:00.
 */
class AgendaServiceTest {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

    private AgendaDAO dao;
    private AgendaService servicio;

    @BeforeEach
    void setUp() {
        dao = new AgendaDAO(BaseDatosAgendas.nueva());
        servicio = new AgendaService(dao, HOY);
    }

    private static LocalDate dia(int dia) {
        return LocalDate.of(2026, 12, dia);
    }

    private static LocalDateTime momento(int dia, int hora, int minuto) {
        return LocalDateTime.of(2026, 12, dia, hora, minuto);
    }

    private static DatosAgenda datos(Integer recurso, LocalDate fecha, LocalTime apertura, LocalTime cierre,
            String observaciones) {
        return new DatosAgenda(recurso, fecha, apertura, cierre, observaciones);
    }

    private static DatosAgenda nominal() {
        return datos(2, dia(10), LocalTime.of(8, 0), LocalTime.of(20, 0), null);
    }

    private Agenda crear() {
        return servicio.crearAgenda(nominal());
    }

    private static DatosFranja franja(int horaInicio, int horaFin) {
        return new DatosFranja(LocalTime.of(horaInicio, 0), LocalTime.of(horaFin, 0), null, null);
    }

    private static void assertCodigo(CodigoError esperado, String detalle, Executable operacion) {
        AgendaException e = assertThrows(AgendaException.class, operacion);
        assertEquals(esperado, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    // ------------------------------------------------------------------ crearAgenda

    @Test
    void crearNominalDevuelveAgendaAbierta() {
        Agenda agenda = crear();
        assertTrue(agenda.id() > 0);
        assertEquals(2, agenda.idRecurso());
        assertEquals(dia(10), agenda.fecha());
        assertEquals(LocalTime.of(8, 0), agenda.apertura());
        assertEquals(LocalTime.of(20, 0), agenda.cierre());
        assertEquals(EstadoAgenda.ABIERTA, agenda.estado());
        assertEquals("", agenda.observaciones());
        assertEquals(List.of(), agenda.franjas());
    }

    @Test
    void crearRecortaLasObservaciones() {
        assertEquals("notas", servicio.crearAgenda(datos(2, dia(10), LocalTime.of(8, 0), LocalTime.of(20, 0),
                "  notas  ")).observaciones());
    }

    @Test
    void crearSinDatosLanzaCampoObligatorio() {
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_RECURSO,
                () -> servicio.crearAgenda(null));
    }

    @Test
    void crearSinCamposObligatorios() {
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_RECURSO,
                () -> servicio.crearAgenda(datos(null, dia(10), LocalTime.of(8, 0), LocalTime.of(20, 0), null)));
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_FECHA,
                () -> servicio.crearAgenda(datos(2, null, LocalTime.of(8, 0), LocalTime.of(20, 0), null)));
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_APERTURA,
                () -> servicio.crearAgenda(datos(2, dia(10), null, LocalTime.of(20, 0), null)));
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_CIERRE,
                () -> servicio.crearAgenda(datos(2, dia(10), LocalTime.of(8, 0), null, null)));
    }

    @Test
    void crearConRecursoInexistente() {
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_RECURSO,
                () -> servicio.crearAgenda(datos(99, dia(10), LocalTime.of(8, 0), LocalTime.of(20, 0), null)));
    }

    @Test
    void crearConFechaPasada() {
        assertCodigo(CodigoError.FECHA_PASADA, ProtocoloAgendas.CAMPO_FECHA,
                () -> servicio.crearAgenda(datos(2, dia(1), LocalTime.of(8, 0), LocalTime.of(20, 0), null)));
    }

    @Test
    void crearConAperturaNoAnteriorAlCierre() {
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_APERTURA,
                () -> servicio.crearAgenda(datos(2, dia(10), LocalTime.of(20, 0), LocalTime.of(8, 0), null)));
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_APERTURA,
                () -> servicio.crearAgenda(datos(2, dia(10), LocalTime.of(8, 0), LocalTime.of(8, 0), null)));
    }

    @Test
    void crearConObservacionesDemasiadoLargas() {
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_OBSERVACIONES,
                () -> servicio.crearAgenda(datos(2, dia(10), LocalTime.of(8, 0), LocalTime.of(20, 0),
                        "x".repeat(501))));
        assertEquals(500, servicio.crearAgenda(datos(2, dia(10), LocalTime.of(8, 0), LocalTime.of(20, 0),
                "x".repeat(500))).observaciones().length());
    }

    @Test
    void crearDuplicadaLanzaAgendaYaExiste() {
        crear();
        assertCodigo(CodigoError.AGENDA_YA_EXISTE, null, this::crear);
    }

    // ------------------------------------------------------------------ buscar

    @Test
    void buscarAgendaEncontradaYNoEncontrada() {
        Agenda creada = crear();
        assertEquals(creada, servicio.buscarAgenda(2, dia(10)));
        assertCodigo(CodigoError.AGENDA_NO_ENCONTRADA, null, () -> servicio.buscarAgenda(2, dia(11)));
    }

    @Test
    void buscarAgendaConCamposObligatorios() {
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_RECURSO,
                () -> servicio.buscarAgenda(null, dia(10)));
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_FECHA,
                () -> servicio.buscarAgenda(2, null));
    }

    @Test
    void buscarAgendasFiltra() {
        servicio.crearAgenda(datos(2, dia(10), LocalTime.of(8, 0), LocalTime.of(20, 0), null));
        servicio.crearAgenda(datos(2, dia(11), LocalTime.of(8, 0), LocalTime.of(20, 0), null));
        servicio.crearAgenda(datos(3, dia(10), LocalTime.of(8, 0), LocalTime.of(20, 0), null));
        assertEquals(2, servicio.buscarAgendas(2, null, null).size());
        assertEquals(2, servicio.buscarAgendas(null, dia(10), dia(10)).size());
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_HASTA,
                () -> servicio.buscarAgendas(2, dia(11), dia(10)));
    }

    // ------------------------------------------------------------------ cerrar y eliminar

    @Test
    void cerrarAgenda() {
        Agenda creada = crear();
        assertEquals(EstadoAgenda.CERRADA, servicio.cerrarAgenda(creada.id()).estado());
        assertCodigo(CodigoError.AGENDA_CERRADA, null, () -> servicio.cerrarAgenda(creada.id()));
        assertCodigo(CodigoError.AGENDA_NO_ENCONTRADA, null, () -> servicio.cerrarAgenda(9999));
    }

    @Test
    void eliminarAgenda() {
        Agenda creada = crear();
        servicio.eliminarAgenda(creada.id());
        assertCodigo(CodigoError.AGENDA_NO_ENCONTRADA, null, () -> servicio.buscarAgenda(2, dia(10)));
        assertCodigo(CodigoError.AGENDA_NO_ENCONTRADA, null, () -> servicio.eliminarAgenda(9999));
    }

    // ------------------------------------------------------------------ franjas

    @Test
    void anadirFranjaNominal() {
        Agenda agenda = servicio.anadirFranja(crear().id(), franja(9, 10));
        assertEquals(1, agenda.franjas().size());
        FranjaAgenda f = agenda.franjas().get(0);
        assertTrue(f.id() > 0);
        assertEquals(LocalTime.of(9, 0), f.inicio());
        assertEquals(LocalTime.of(10, 0), f.fin());
        assertEquals(EstadoFranja.DISPONIBLE, f.estado());
        assertEquals("", f.motivoBloqueo());
    }

    @Test
    void anadirFranjaBloqueadaExigeMotivo() {
        long id = crear().id();
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.anadirFranja(id, new DatosFranja(LocalTime.of(9, 0), LocalTime.of(10, 0),
                        EstadoFranja.BLOQUEADA, null)));
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.anadirFranja(id, new DatosFranja(LocalTime.of(9, 0), LocalTime.of(10, 0),
                        EstadoFranja.BLOQUEADA, "x".repeat(256))));
    }

    @Test
    void anadirFranjaConDatosObligatorios() {
        long id = crear().id();
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(id, null));
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(id, new DatosFranja(null, LocalTime.of(10, 0), null, null)));
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_FIN,
                () -> servicio.anadirFranja(id, new DatosFranja(LocalTime.of(9, 0), null, null, null)));
    }

    @Test
    void anadirFranjaConHorarioInvalido() {
        long id = crear().id();
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(id, franja(10, 10)));
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(id, franja(7, 9)));
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(id, franja(19, 21)));
    }

    @Test
    void anadirFranjaSolapada() {
        long id = crear().id();
        servicio.anadirFranja(id, franja(9, 10));
        assertCodigo(CodigoError.FRANJA_SOLAPADA, null, () -> servicio.anadirFranja(id, franja(9, 11)));
        assertEquals(1, servicio.buscarAgenda(2, dia(10)).franjas().size());
    }

    @Test
    void anadirFranjaEnAgendaCerrada() {
        Agenda agenda = crear();
        servicio.cerrarAgenda(agenda.id());
        assertCodigo(CodigoError.AGENDA_CERRADA, null, () -> servicio.anadirFranja(agenda.id(), franja(9, 10)));
    }

    @Test
    void anadirFranjaAAgendaInexistente() {
        assertCodigo(CodigoError.AGENDA_NO_ENCONTRADA, null, () -> servicio.anadirFranja(9999, franja(9, 10)));
    }

    @Test
    void modificarFranjaParcialConservaLoNoIndicado() {
        long id = crear().id();
        FranjaAgenda creada = servicio.anadirFranja(id, franja(9, 10)).franjas().get(0);
        Agenda agenda = servicio.modificarFranja(id, creada.id(),
                new DatosFranja(LocalTime.of(8, 30), null, null, null));
        assertEquals(new FranjaAgenda(creada.id(), LocalTime.of(8, 30), LocalTime.of(10, 0),
                EstadoFranja.DISPONIBLE, ""), agenda.franjas().get(0));
    }

    @Test
    void modificarFranjaCambiaEstadoYMotivo() {
        long id = crear().id();
        FranjaAgenda creada = servicio.anadirFranja(id, franja(9, 10)).franjas().get(0);
        FranjaAgenda bloqueada = servicio.modificarFranja(id, creada.id(),
                new DatosFranja(null, null, EstadoFranja.BLOQUEADA, "Nuevo motivo")).franjas().get(0);
        assertEquals(EstadoFranja.BLOQUEADA, bloqueada.estado());
        assertEquals("Nuevo motivo", bloqueada.motivoBloqueo());
        FranjaAgenda liberada = servicio.modificarFranja(id, creada.id(),
                new DatosFranja(null, null, EstadoFranja.DISPONIBLE, "ignorado")).franjas().get(0);
        assertEquals(EstadoFranja.DISPONIBLE, liberada.estado());
        assertEquals("", liberada.motivoBloqueo());
    }

    @Test
    void modificarFranjaABloqueadaExigeMotivo() {
        long id = crear().id();
        FranjaAgenda creada = servicio.anadirFranja(id, franja(9, 10)).franjas().get(0);
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.modificarFranja(id, creada.id(),
                        new DatosFranja(null, null, EstadoFranja.BLOQUEADA, null)));
    }

    @Test
    void modificarFranjaConDatosObligatoriosYNoEncontrada() {
        long id = crear().id();
        FranjaAgenda creada = servicio.anadirFranja(id, franja(9, 10)).franjas().get(0);
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.modificarFranja(id, creada.id(), null));
        assertCodigo(CodigoError.FRANJA_NO_ENCONTRADA, null,
                () -> servicio.modificarFranja(id, 9999, franja(9, 10)));
    }

    @Test
    void modificarFranjaConHorarioInvalidoYSolapada() {
        long id = crear().id();
        FranjaAgenda primera = servicio.anadirFranja(id, franja(9, 10)).franjas().get(0);
        FranjaAgenda segunda = servicio.anadirFranja(id, franja(10, 11)).franjas().get(1);
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.modificarFranja(id, primera.id(), franja(10, 10)));
        assertCodigo(CodigoError.FRANJA_SOLAPADA, null,
                () -> servicio.modificarFranja(id, segunda.id(), franja(9, 10)));
    }

    @Test
    void modificarFranjaEnAgendaCerrada() {
        Agenda agenda = crear();
        long id = agenda.id();
        FranjaAgenda creada = servicio.anadirFranja(id, franja(9, 10)).franjas().get(0);
        servicio.cerrarAgenda(id);
        assertCodigo(CodigoError.AGENDA_CERRADA, null,
                () -> servicio.modificarFranja(id, creada.id(), franja(9, 10)));
    }

    @Test
    void bloquearYDesbloquearFranja() {
        long id = crear().id();
        FranjaAgenda creada = servicio.anadirFranja(id, franja(9, 10)).franjas().get(0);
        FranjaAgenda bloqueada = servicio.bloquearFranja(id, creada.id(), "Fiesta local").franjas().get(0);
        assertEquals(EstadoFranja.BLOQUEADA, bloqueada.estado());
        assertEquals("Fiesta local", bloqueada.motivoBloqueo());
        FranjaAgenda liberada = servicio.desbloquearFranja(id, creada.id()).franjas().get(0);
        assertEquals(EstadoFranja.DISPONIBLE, liberada.estado());
        assertEquals("", liberada.motivoBloqueo());
    }

    @Test
    void bloquearFranjaConMotivoInvalido() {
        long id = crear().id();
        FranjaAgenda creada = servicio.anadirFranja(id, franja(9, 10)).franjas().get(0);
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.bloquearFranja(id, creada.id(), " "));
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.bloquearFranja(id, creada.id(), "x".repeat(256)));
    }

    @Test
    void bloquearYDesbloquearFranjaInexistente() {
        long id = crear().id();
        assertCodigo(CodigoError.FRANJA_NO_ENCONTRADA, null,
                () -> servicio.bloquearFranja(id, 9999, "Motivo"));
        assertCodigo(CodigoError.FRANJA_NO_ENCONTRADA, null, () -> servicio.desbloquearFranja(id, 9999));
    }

    @Test
    void bloquearFranjaEnAgendaCerrada() {
        Agenda agenda = crear();
        long id = agenda.id();
        FranjaAgenda creada = servicio.anadirFranja(id, franja(9, 10)).franjas().get(0);
        servicio.cerrarAgenda(id);
        assertCodigo(CodigoError.AGENDA_CERRADA, null, () -> servicio.bloquearFranja(id, creada.id(), "Motivo"));
    }

    // ------------------------------------------------------------------ disponibilidad

    @Test
    void consultarDevuelveSoloAbiertasYDisponibles() {
        long abierta = crear().id();
        servicio.anadirFranja(abierta, franja(9, 10));
        servicio.anadirFranja(abierta, new DatosFranja(LocalTime.of(10, 0), LocalTime.of(11, 0),
                EstadoFranja.BLOQUEADA, "Mantenimiento"));
        long cerrada = servicio.crearAgenda(datos(2, dia(11), LocalTime.of(8, 0), LocalTime.of(20, 0), null)).id();
        servicio.anadirFranja(cerrada, franja(9, 10));
        servicio.cerrarAgenda(cerrada);

        List<Agenda> agendas = servicio.consultarDisponibilidad(2, dia(10), dia(11));
        assertEquals(1, agendas.size());
        assertEquals(dia(10), agendas.get(0).fecha());
        assertEquals(1, agendas.get(0).franjas().size());
        assertEquals(EstadoFranja.DISPONIBLE, agendas.get(0).franjas().get(0).estado());
    }

    @Test
    void consultarSinResultadosYConRangoInvalido() {
        assertEquals(List.of(), servicio.consultarDisponibilidad(2, dia(10), dia(11)));
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_HASTA,
                () -> servicio.consultarDisponibilidad(2, dia(11), dia(10)));
    }

    @Test
    void comprobarSinDatosOSinAgendaDevuelveSinAgenda() {
        assertEquals(ResultadoAgenda.SIN_AGENDA, servicio.comprobar(2, null, null));
        assertEquals(ResultadoAgenda.SIN_AGENDA,
                servicio.comprobar(2, momento(10, 9, 0), momento(10, 10, 0)));
    }

    @Test
    void comprobarCitaDentroDeFranjaDevuelveDisponible() {
        long id = crear().id();
        servicio.anadirFranja(id, franja(9, 11));
        assertEquals(ResultadoAgenda.DISPONIBLE,
                servicio.comprobar(2, momento(10, 9, 30), momento(10, 10, 30)));
        assertEquals(ResultadoAgenda.DISPONIBLE,
                servicio.comprobar(2, momento(10, 9, 0), momento(10, 11, 0)));
    }

    @Test
    void comprobarCitaFueraDeFranjaDevuelveNoDisponible() {
        long id = crear().id();
        servicio.anadirFranja(id, franja(9, 11));
        assertEquals(ResultadoAgenda.NO_DISPONIBLE,
                servicio.comprobar(2, momento(10, 12, 0), momento(10, 12, 30)));
    }

    @Test
    void comprobarCitaEnFranjaBloqueadaDevuelveNoDisponible() {
        long id = crear().id();
        servicio.anadirFranja(id, new DatosFranja(LocalTime.of(11, 0), LocalTime.of(12, 0),
                EstadoFranja.BLOQUEADA, "Mantenimiento"));
        assertEquals(ResultadoAgenda.NO_DISPONIBLE,
                servicio.comprobar(2, momento(10, 11, 30), momento(10, 12, 0)));
    }

    @Test
    void comprobarCitaQueCruzaFranjasDevuelveNoDisponible() {
        long id = crear().id();
        servicio.anadirFranja(id, franja(9, 10));
        servicio.anadirFranja(id, franja(10, 11));
        assertEquals(ResultadoAgenda.NO_DISPONIBLE,
                servicio.comprobar(2, momento(10, 9, 30), momento(10, 10, 30)));
    }

    @Test
    void comprobarAgendaCerradaDevuelveNoDisponible() {
        long id = crear().id();
        servicio.anadirFranja(id, franja(9, 11));
        servicio.cerrarAgenda(id);
        assertEquals(ResultadoAgenda.NO_DISPONIBLE,
                servicio.comprobar(2, momento(10, 9, 30), momento(10, 10, 30)));
    }

    @Test
    void comprobarCitaQueTerminaOtroDiaDevuelveNoDisponible() {
        long id = crear().id();
        servicio.anadirFranja(id, franja(19, 20));
        assertEquals(ResultadoAgenda.NO_DISPONIBLE,
                servicio.comprobar(2, momento(10, 19, 0), momento(11, 1, 0)));
    }
}

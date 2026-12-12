package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.EstadoAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * Pruebas del servicio de agendas en memoria: debe aplicar las mismas reglas que el servidor.
 * El momento actual es el miércoles 25/11/2026 a las 12:00.
 */
class ServicioAgendasEnMemoriaTest {

    /** Lunes 30/11/2026. */
    static final LocalDate LUNES = LocalDate.of(2026, 11, 30);
    static final LocalDate MARTES = LocalDate.of(2026, 12, 1);

    private RelojAjustable reloj;
    private ServicioAgendasEnMemoria servicio;

    @BeforeEach
    void preparar() {
        reloj = new RelojAjustable();
        servicio = new ServicioAgendasEnMemoria(reloj);
    }

    private static DatosAgenda datos(int recurso, LocalDate fecha, int apertura, int cierre, String observaciones) {
        return new DatosAgenda(recurso, fecha, LocalTime.of(apertura, 0), LocalTime.of(cierre, 0), observaciones);
    }

    private static DatosFranja franja(int inicio, int fin, EstadoFranja estado, String motivo) {
        return new DatosFranja(LocalTime.of(inicio, 0), LocalTime.of(fin, 0), estado, motivo);
    }

    private Agenda nuevaAgenda() {
        return servicio.crear(datos(1, LUNES, 8, 20, ""));
    }

    private static void assertError(CodigoError codigo, String detalle, Executable operacion) {
        ExcepcionServicioAgendas e = assertThrows(ExcepcionServicioAgendas.class, operacion);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    // ---- Crear ----

    @Test
    void crearAgendaCorrecta() {
        Agenda agenda = servicio.crear(datos(1, LUNES, 8, 20, "  Abierta por la mañana  "));
        assertTrue(agenda.id() > 0);
        assertEquals(EstadoAgenda.ABIERTA, agenda.estado());
        assertEquals("Abierta por la mañana", agenda.observaciones());
        assertTrue(agenda.franjas().isEmpty());
        assertEquals(agenda, servicio.buscar(1, LUNES));
    }

    @Test
    void crearSinDatos() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_RECURSO,
                () -> servicio.crear(null));
    }

    @Test
    void crearRecursoQueNoExiste() {
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_RECURSO,
                () -> servicio.crear(datos(99, LUNES, 8, 20, "")));
    }

    @Test
    void crearFechaPasada() {
        assertError(CodigoError.FECHA_PASADA, ProtocoloAgendas.CAMPO_FECHA,
                () -> servicio.crear(datos(1, LocalDate.of(2026, 11, 24), 8, 20, "")));
    }

    @Test
    void crearAperturaNoAnteriorAlCierre() {
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_APERTURA,
                () -> servicio.crear(datos(1, LUNES, 20, 8, "")));
    }

    @Test
    void crearObservacionesDemasiadoLargas() {
        String largas = "x".repeat(ServicioAgendasEnMemoria.MAX_OBSERVACIONES + 1);
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_OBSERVACIONES,
                () -> servicio.crear(datos(1, LUNES, 8, 20, largas)));
    }

    @Test
    void crearAgendaDuplicada() {
        nuevaAgenda();
        assertError(CodigoError.AGENDA_YA_EXISTE, null,
                () -> servicio.crear(datos(1, LUNES, 9, 18, "")));
    }

    @Test
    void crearCamposObligatoriosQueFaltan() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_RECURSO,
                () -> servicio.crear(new DatosAgenda(null, LUNES, LocalTime.of(8, 0), LocalTime.of(20, 0), "")));
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_FECHA,
                () -> servicio.crear(new DatosAgenda(1, null, LocalTime.of(8, 0), LocalTime.of(20, 0), "")));
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_APERTURA,
                () -> servicio.crear(new DatosAgenda(1, LUNES, null, LocalTime.of(20, 0), "")));
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_CIERRE,
                () -> servicio.crear(new DatosAgenda(1, LUNES, LocalTime.of(8, 0), null, "")));
    }

    // ---- Buscar ----

    @Test
    void buscarExigeRecursoYFecha() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_RECURSO,
                () -> servicio.buscar(null, LUNES));
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_FECHA,
                () -> servicio.buscar(1, null));
    }

    @Test
    void buscarAgendaQueNoExiste() {
        assertError(CodigoError.AGENDA_NO_ENCONTRADA, null, () -> servicio.buscar(1, LUNES));
    }

    @Test
    void buscarRangoFiltraPorRecursoYFechas() {
        Agenda lunes = servicio.crear(datos(1, LUNES, 8, 20, ""));
        servicio.crear(datos(2, LUNES, 8, 20, ""));
        servicio.crear(datos(1, LocalDate.of(2026, 12, 2), 8, 20, ""));

        assertEquals(List.of(lunes), servicio.buscarRango(1, LUNES, LUNES));
        assertEquals(2, servicio.buscarRango(1, null, null).size());
        assertEquals(2, servicio.buscarRango(null, LUNES, LUNES).size());
        assertEquals(3, servicio.buscarRango(null, null, null).size());
    }

    @Test
    void buscarRangoConFechaHastaAnterior() {
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_HASTA,
                () -> servicio.buscarRango(1, MARTES, LUNES));
    }

    // ---- Cerrar y eliminar ----

    @Test
    void cerrarAgenda() {
        Agenda agenda = nuevaAgenda();
        Agenda cerrada = servicio.cerrar(agenda.id());
        assertEquals(EstadoAgenda.CERRADA, cerrada.estado());
        assertTrue(servicio.buscar(1, LUNES).cerrada());
    }

    @Test
    void cerrarAgendaYaCerrada() {
        Agenda agenda = nuevaAgenda();
        servicio.cerrar(agenda.id());
        assertError(CodigoError.AGENDA_CERRADA, null, () -> servicio.cerrar(agenda.id()));
    }

    @Test
    void cerrarAgendaQueNoExiste() {
        assertError(CodigoError.AGENDA_NO_ENCONTRADA, null, () -> servicio.cerrar(99));
    }

    @Test
    void eliminarAgenda() {
        Agenda agenda = nuevaAgenda();
        servicio.eliminar(agenda.id());
        assertError(CodigoError.AGENDA_NO_ENCONTRADA, null, () -> servicio.buscar(1, LUNES));
    }

    @Test
    void eliminarAgendaQueNoExiste() {
        assertError(CodigoError.AGENDA_NO_ENCONTRADA, null, () -> servicio.eliminar(99));
    }

    // ---- Franjas ----

    @Test
    void anadirFranjaCorrectaConEstadoPorDefecto() {
        Agenda agenda = nuevaAgenda();
        Agenda conFranja = servicio.anadirFranja(agenda.id(), new DatosFranja(LocalTime.of(8, 0),
                LocalTime.of(9, 0), null, ""));
        assertEquals(1, conFranja.franjas().size());
        FranjaAgenda franja = conFranja.franjas().get(0);
        assertTrue(franja.id() > 0);
        assertTrue(franja.disponible());
    }

    @Test
    void anadirFranjaEnAgendaCerrada() {
        Agenda agenda = nuevaAgenda();
        servicio.cerrar(agenda.id());
        assertError(CodigoError.AGENDA_CERRADA, null,
                () -> servicio.anadirFranja(agenda.id(), franja(8, 9, EstadoFranja.DISPONIBLE, "")));
    }

    @Test
    void anadirFranjaSinDatos() {
        Agenda agenda = nuevaAgenda();
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(agenda.id(), null));
    }

    @Test
    void anadirFranjaSinInicioNiFin() {
        Agenda agenda = nuevaAgenda();
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(agenda.id(),
                        new DatosFranja(null, LocalTime.of(9, 0), EstadoFranja.DISPONIBLE, "")));
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_FIN,
                () -> servicio.anadirFranja(agenda.id(),
                        new DatosFranja(LocalTime.of(8, 0), null, EstadoFranja.DISPONIBLE, "")));
    }

    @Test
    void anadirFranjaConHorasNoValidas() {
        Agenda agenda = nuevaAgenda();
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(agenda.id(), franja(9, 9, EstadoFranja.DISPONIBLE, "")));
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(agenda.id(), franja(7, 8, EstadoFranja.DISPONIBLE, "")));
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(agenda.id(), franja(19, 21, EstadoFranja.DISPONIBLE, "")));
    }

    @Test
    void anadirFranjaSolapada() {
        Agenda agenda = nuevaAgenda();
        servicio.anadirFranja(agenda.id(), franja(8, 9, EstadoFranja.DISPONIBLE, ""));
        assertError(CodigoError.FRANJA_SOLAPADA, null,
                () -> servicio.anadirFranja(agenda.id(), franja(8, 10, EstadoFranja.DISPONIBLE, "")));
    }

    @Test
    void anadirFranjaBloqueadaSinMotivoOMotivoLargo() {
        Agenda agenda = nuevaAgenda();
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.anadirFranja(agenda.id(), franja(8, 9, EstadoFranja.BLOQUEADA, "  ")));
        String largo = "x".repeat(ServicioAgendasEnMemoria.MAX_MOTIVO + 1);
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.anadirFranja(agenda.id(), franja(8, 9, EstadoFranja.BLOQUEADA, largo)));
    }

    @Test
    void modificarFranjaCorrecta() {
        Agenda agenda = nuevaAgenda();
        FranjaAgenda original = servicio.anadirFranja(agenda.id(), franja(8, 9, EstadoFranja.DISPONIBLE, ""))
                .franjas().get(0);
        Agenda modificada = servicio.modificarFranja(agenda.id(), original.id(),
                franja(8, 10, EstadoFranja.BLOQUEADA, "Reunión"));
        FranjaAgenda franja = modificada.franjas().get(0);
        assertEquals(LocalTime.of(8, 0), franja.inicio());
        assertEquals(LocalTime.of(10, 0), franja.fin());
        assertEquals(EstadoFranja.BLOQUEADA, franja.estado());
        assertEquals("Reunión", franja.motivoBloqueo());
    }

    @Test
    void modificarFranjaConCamposNulosConservaLosValores() {
        Agenda agenda = nuevaAgenda();
        FranjaAgenda original = servicio.anadirFranja(agenda.id(), franja(8, 9, EstadoFranja.DISPONIBLE, ""))
                .franjas().get(0);
        Agenda modificada = servicio.modificarFranja(agenda.id(), original.id(), new DatosFranja(null, null, null, null));
        assertEquals(original, modificada.franjas().get(0));
    }

    @Test
    void modificarFranjaQueNoExiste() {
        Agenda agenda = nuevaAgenda();
        assertError(CodigoError.FRANJA_NO_ENCONTRADA, null,
                () -> servicio.modificarFranja(agenda.id(), 99, franja(8, 9, EstadoFranja.DISPONIBLE, "")));
    }

    @Test
    void modificarFranjaSinDatos() {
        Agenda agenda = nuevaAgenda();
        FranjaAgenda original = servicio.anadirFranja(agenda.id(), franja(8, 9, EstadoFranja.DISPONIBLE, ""))
                .franjas().get(0);
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.modificarFranja(agenda.id(), original.id(), null));
    }

    @Test
    void modificarFranjaSolapada() {
        Agenda agenda = nuevaAgenda();
        servicio.anadirFranja(agenda.id(), franja(8, 9, EstadoFranja.DISPONIBLE, ""));
        FranjaAgenda segunda = servicio.anadirFranja(agenda.id(), franja(9, 10, EstadoFranja.DISPONIBLE, ""))
                .franjas().get(1);
        assertError(CodigoError.FRANJA_SOLAPADA, null,
                () -> servicio.modificarFranja(agenda.id(), segunda.id(), franja(8, 10, EstadoFranja.DISPONIBLE, "")));
    }

    @Test
    void modificarFranjaBloqueadaSinMotivo() {
        Agenda agenda = nuevaAgenda();
        FranjaAgenda original = servicio.anadirFranja(agenda.id(), franja(8, 9, EstadoFranja.DISPONIBLE, ""))
                .franjas().get(0);
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.modificarFranja(agenda.id(), original.id(),
                        new DatosFranja(null, null, EstadoFranja.BLOQUEADA, "")));
    }

    @Test
    void bloquearYDesbloquearFranja() {
        Agenda agenda = nuevaAgenda();
        FranjaAgenda original = servicio.anadirFranja(agenda.id(), franja(8, 9, EstadoFranja.DISPONIBLE, ""))
                .franjas().get(0);
        Agenda bloqueada = servicio.bloquearFranja(agenda.id(), original.id(), "  Reunión  ");
        FranjaAgenda franja = bloqueada.franjas().get(0);
        assertEquals(EstadoFranja.BLOQUEADA, franja.estado());
        assertEquals("Reunión", franja.motivoBloqueo());

        Agenda desbloqueada = servicio.desbloquearFranja(agenda.id(), original.id());
        FranjaAgenda libre = desbloqueada.franjas().get(0);
        assertEquals(EstadoFranja.DISPONIBLE, libre.estado());
        assertEquals("", libre.motivoBloqueo());
    }

    @Test
    void bloquearFranjaConErrores() {
        Agenda agenda = nuevaAgenda();
        FranjaAgenda original = servicio.anadirFranja(agenda.id(), franja(8, 9, EstadoFranja.DISPONIBLE, ""))
                .franjas().get(0);
        assertError(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.bloquearFranja(agenda.id(), original.id(), " "));
        assertError(CodigoError.FRANJA_NO_ENCONTRADA, null,
                () -> servicio.bloquearFranja(agenda.id(), 99, "Reunión"));
    }

    @Test
    void desbloquearFranjaQueNoExiste() {
        Agenda agenda = nuevaAgenda();
        assertError(CodigoError.FRANJA_NO_ENCONTRADA, null,
                () -> servicio.desbloquearFranja(agenda.id(), 99));
    }

    // ---- Disponibilidad ----

    @Test
    void consultarDisponibilidadSoloDevuelveFranjasLibresDeAgendasAbiertas() {
        Agenda agenda = nuevaAgenda();
        servicio.anadirFranja(agenda.id(), franja(8, 9, EstadoFranja.DISPONIBLE, ""));
        servicio.anadirFranja(agenda.id(), franja(9, 10, EstadoFranja.BLOQUEADA, "Reunión"));

        Agenda cerrada = servicio.crear(datos(2, LUNES, 8, 20, ""));
        servicio.anadirFranja(cerrada.id(), franja(8, 9, EstadoFranja.DISPONIBLE, ""));
        servicio.cerrar(cerrada.id());

        List<Agenda> disponibles = servicio.consultarDisponibilidad(1, LUNES, LUNES);
        assertEquals(1, disponibles.size());
        assertEquals(1, disponibles.get(0).franjas().size());
        assertTrue(disponibles.get(0).franjas().get(0).disponible());
        assertTrue(servicio.consultarDisponibilidad(2, LUNES, LUNES).isEmpty());
    }

    @Test
    void consultarDisponibilidadSinDatosDevuelveListaVacia() {
        assertTrue(servicio.consultarDisponibilidad(1, null, null).isEmpty());
    }

    @Test
    void consultarDisponibilidadConRangoNoValido() {
        assertError(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_HASTA,
                () -> servicio.consultarDisponibilidad(1, MARTES, LUNES));
    }

    // ---- Datos de ejemplo ----

    @Test
    void conDatosDeEjemploCreaUnaAgendaConFranjas() {
        ServicioAgendasEnMemoria ejemplo = ServicioAgendasEnMemoria.conDatosDeEjemplo(reloj);
        List<Agenda> agendas = ejemplo.buscarRango(1, null, null);
        assertEquals(1, agendas.size());
        assertEquals(3, agendas.get(0).franjas().size());
        assertEquals(2, ejemplo.consultarDisponibilidad(1, null, null).get(0).franjas().size());
        assertFalse(agendas.get(0).cerrada());
    }
}

package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioAgendas;
import es.uclm.esi.iso2.cliente.servicio.RelojAjustable;
import es.uclm.esi.iso2.cliente.servicio.ServicioAgendas;
import es.uclm.esi.iso2.cliente.servicio.ServicioAgendasEnMemoria;
import es.uclm.esi.iso2.cliente.servicio.ServicioCitasEnMemoria;
import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de la clase de control del cliente de CU14 con el servicio en memoria. El momento actual
 * es el miércoles 25/11/2026 a las 12:00.
 */
class GestorAgendasClienteTest {

    private static final Recurso RX = ServicioCitasEnMemoria.RECURSOS_EJEMPLO.get(0);
    private static final Recurso ECO = ServicioCitasEnMemoria.RECURSOS_EJEMPLO.get(1);
    private static final String LUNES = "30/11/2026";

    private RelojAjustable reloj;
    private ServicioAgendasEnMemoria servicio;
    private GestorAgendasCliente gestor;

    @BeforeEach
    void preparar() {
        reloj = new RelojAjustable();
        servicio = new ServicioAgendasEnMemoria(reloj);
        gestor = new GestorAgendasCliente(servicio, reloj);
        assertTrue(gestor.cargarRecursos().exito());
    }

    private static EntradaAgenda entrada(Recurso recurso, String fecha, String apertura, String cierre,
            String observaciones) {
        return new EntradaAgenda(recurso, fecha, apertura, cierre, observaciones);
    }

    private static EntradaAgenda entradaValida() {
        return entrada(RX, LUNES, "08:00", "20:00", "");
    }

    private static EntradaFranja franja(String inicio, String fin, EstadoFranja estado, String motivo) {
        return new EntradaFranja(inicio, fin, estado, motivo);
    }

    private Agenda creada() {
        ResultadoAgendas<Agenda> r = gestor.crear(entradaValida());
        assertTrue(r.exito(), r.mensaje());
        return r.valor();
    }

    // ---- Recursos ----

    @Test
    void cargarRecursosGuardaElCatalogo() {
        assertEquals(ServicioCitasEnMemoria.RECURSOS_EJEMPLO, gestor.recursos());
        assertEquals("Recursos cargados.", gestor.cargarRecursos().mensaje());
    }

    @Test
    void errorAlCargarLosRecursos() {
        GestorAgendasCliente caido = new GestorAgendasCliente(servicioQueFalla(CodigoError.SIN_CONEXION), reloj);
        ResultadoAgendas<List<Recurso>> r = caido.cargarRecursos();
        assertFalse(r.exito());
        assertTrue(r.mensaje().contains("conexión"));
    }

    // ---- Crear ----

    @Test
    void crearAgendaCorrecta() {
        ResultadoAgendas<Agenda> r = gestor.crear(entradaValida());
        assertTrue(r.exito(), r.mensaje());
        assertTrue(r.valor().id() > 0);
        assertTrue(r.mensaje().contains("Agenda nº " + r.valor().id()));
        assertTrue(r.mensaje().contains("Sala de rayos X 1"));
    }

    @Test
    void crearConCamposObligatoriosVacios() {
        ResultadoAgendas<Agenda> r = gestor.crear(entrada(null, "", "", "", ""));
        assertFalse(r.exito());
        assertTrue(r.camposConError().containsAll(List.of(ProtocoloAgendas.CAMPO_RECURSO,
                ProtocoloAgendas.CAMPO_FECHA, ProtocoloAgendas.CAMPO_APERTURA, ProtocoloAgendas.CAMPO_CIERRE)));
        assertTrue(r.mensaje().contains("Revisa también"));
    }

    @Test
    void crearFechaMalEscrita() {
        ResultadoAgendas<Agenda> r = gestor.crear(entrada(RX, "31/02/2026", "08:00", "20:00", ""));
        assertFalse(r.exito());
        assertTrue(r.mensaje().contains("«Fecha»"));
        assertEquals(List.of(ProtocoloAgendas.CAMPO_FECHA), r.camposConError());
    }

    @Test
    void crearHoraMalEscrita() {
        assertTrue(gestor.crear(entrada(RX, LUNES, "25:00", "20:00", "")).mensaje().contains("«Apertura»"));
        assertTrue(gestor.crear(entrada(RX, LUNES, "08:00", "veinte", "")).mensaje().contains("«Cierre»"));
    }

    @Test
    void crearAperturaNoAnteriorAlCierre() {
        ResultadoAgendas<Agenda> r = gestor.crear(entrada(RX, LUNES, "20:00", "08:00", ""));
        assertFalse(r.exito());
        assertEquals(List.of(ProtocoloAgendas.CAMPO_APERTURA), r.camposConError());
    }

    @Test
    void crearObservacionesDemasiadoLargas() {
        ResultadoAgendas<Agenda> r = gestor.crear(entrada(RX, LUNES, "08:00", "20:00",
                "x".repeat(GestorAgendasCliente.MAX_OBSERVACIONES + 1)));
        assertFalse(r.exito());
        assertEquals(List.of(ProtocoloAgendas.CAMPO_OBSERVACIONES), r.camposConError());
    }

    @Test
    void crearFechaPasada() {
        ResultadoAgendas<Agenda> r = gestor.crear(entrada(RX, "24/11/2026", "08:00", "20:00", ""));
        assertFalse(r.exito());
        assertTrue(r.mensaje().contains("después del momento actual"));
        assertEquals(List.of(ProtocoloAgendas.CAMPO_FECHA), r.camposConError());
    }

    @Test
    void crearAgendaDuplicada() {
        creada();
        ResultadoAgendas<Agenda> r = gestor.crear(entradaValida());
        assertFalse(r.exito());
        assertTrue(r.mensaje().contains("Ya existe"));
        assertEquals(List.of(ProtocoloAgendas.CAMPO_RECURSO, ProtocoloAgendas.CAMPO_FECHA), r.camposConError());
    }

    @Test
    void crearConRecursoQueNoExiste() {
        ResultadoAgendas<Agenda> r = gestor.crear(entrada(new Recurso(99, "Inventado"), LUNES, "08:00", "20:00", ""));
        assertFalse(r.exito());
        assertTrue(r.mensaje().contains("«Recurso»"));
        assertEquals(List.of(ProtocoloAgendas.CAMPO_RECURSO), r.camposConError());
    }

    @Test
    void crearSinConexion() {
        GestorAgendasCliente caido = new GestorAgendasCliente(servicioQueFalla(CodigoError.SIN_CONEXION), reloj);
        ResultadoAgendas<Agenda> r = caido.crear(entradaValida());
        assertFalse(r.exito());
        assertTrue(r.mensaje().contains("conexión"));
    }

    // ---- Buscar ----

    @Test
    void buscarAgenda() {
        creada();
        ResultadoAgendas<Agenda> r = gestor.buscar(RX, LUNES);
        assertTrue(r.exito(), r.mensaje());
        assertTrue(r.mensaje().contains("30/11/2026"));
    }

    @Test
    void buscarExigeRecursoYFecha() {
        assertFalse(gestor.buscar(null, "").exito());
        assertTrue(gestor.buscar(RX, "no es fecha").mensaje().contains("«Fecha»"));
    }

    @Test
    void buscarAgendaQueNoExiste() {
        ResultadoAgendas<Agenda> r = gestor.buscar(RX, LUNES);
        assertFalse(r.exito());
        assertTrue(r.mensaje().contains("No existe"));
    }

    @Test
    void errorInesperadoDelServidor() {
        GestorAgendasCliente caido = new GestorAgendasCliente(servicioQueFalla(CodigoError.ERROR_INTERNO), reloj);
        ResultadoAgendas<Agenda> r = caido.buscar(RX, LUNES);
        assertFalse(r.exito());
        assertTrue(r.mensaje().contains("servidor"));
    }

    @Test
    void buscarRangoCuentaLosResultados() {
        creada();
        gestor.crear(entrada(RX, "01/12/2026", "08:00", "20:00", ""));
        assertTrue(gestor.buscarRango(RX, null, null).mensaje().contains("2 agendas"));
        assertTrue(gestor.buscarRango(RX, LUNES, LUNES).mensaje().contains("1 agenda"));
        assertTrue(gestor.buscarRango(ECO, null, null).mensaje().contains("No hay"));
    }

    @Test
    void buscarRangoConErrores() {
        ResultadoAgendas<List<Agenda>> r = gestor.buscarRango(null, "01/12/2026", LUNES);
        assertFalse(r.exito());
        assertTrue(r.camposConError().contains(ProtocoloAgendas.CAMPO_HASTA));
        assertTrue(r.mensaje().contains("Revisa también"));
    }

    // ---- Disponibilidad ----

    @Test
    void consultarDisponibilidadCuentaLasFranjas() {
        Agenda agenda = creada();
        assertTrue(gestor.consultarDisponibilidad(RX, LUNES, LUNES).mensaje().contains("No hay"));
        gestor.anadirFranja(agenda.id(), franja("08:00", "09:00", EstadoFranja.DISPONIBLE, ""));
        assertTrue(gestor.consultarDisponibilidad(RX, LUNES, LUNES).mensaje().contains("1 franja disponible"));
        gestor.anadirFranja(agenda.id(), franja("09:00", "10:00", EstadoFranja.DISPONIBLE, ""));
        assertTrue(gestor.consultarDisponibilidad(RX, LUNES, LUNES).mensaje().contains("2 franjas"));
    }

    @Test
    void consultarDisponibilidadConErrores() {
        assertFalse(gestor.consultarDisponibilidad(null, LUNES, LUNES).exito());
        ResultadoAgendas<List<Agenda>> r = gestor.consultarDisponibilidad(RX, "01/12/2026", LUNES);
        assertFalse(r.exito());
        assertEquals(List.of(ProtocoloAgendas.CAMPO_HASTA), r.camposConError());
    }

    // ---- Cerrar y eliminar ----

    @Test
    void cerrarAgenda() {
        Agenda agenda = creada();
        ResultadoAgendas<Agenda> r = gestor.cerrar(agenda.id());
        assertTrue(r.exito());
        assertTrue(r.mensaje().contains("cerrada"));
        assertFalse(gestor.puedeAdministrar(r.valor()));
    }

    @Test
    void cerrarAgendaYaCerrada() {
        Agenda agenda = creada();
        gestor.cerrar(agenda.id());
        ResultadoAgendas<Agenda> r = gestor.cerrar(agenda.id());
        assertFalse(r.exito());
        assertTrue(r.mensaje().contains("cerrada"));
    }

    @Test
    void eliminarAgenda() {
        Agenda agenda = creada();
        ResultadoAgendas<Void> r = gestor.eliminar(agenda.id());
        assertTrue(r.exito());
        assertTrue(r.mensaje().contains("eliminada"));
        assertFalse(gestor.buscar(RX, LUNES).exito());
    }

    @Test
    void eliminarAgendaQueNoExiste() {
        assertFalse(gestor.eliminar(99).exito());
    }

    // ---- Franjas ----

    @Test
    void anadirFranjaCorrecta() {
        Agenda agenda = creada();
        ResultadoAgendas<Agenda> r = gestor.anadirFranja(agenda.id(),
                franja("08:00", "09:00", EstadoFranja.DISPONIBLE, ""));
        assertTrue(r.exito(), r.mensaje());
        assertTrue(r.mensaje().contains("Franja añadida"));
        assertEquals(1, r.valor().franjas().size());
    }

    @Test
    void anadirFranjaConErroresDeValidacion() {
        Agenda agenda = creada();
        assertTrue(gestor.anadirFranja(agenda.id(), franja("", "", null, "")).mensaje().contains("Revisa también"));
        assertEquals(List.of(ProtocoloAgendas.CAMPO_INICIO),
                gestor.anadirFranja(agenda.id(), franja("09:00", "09:00", null, "")).camposConError());
        assertTrue(gestor.anadirFranja(agenda.id(),
                franja("08:00", "09:00", EstadoFranja.BLOQUEADA, " ")).mensaje().contains("«Motivo de bloqueo»"));
        assertTrue(gestor.anadirFranja(agenda.id(), franja("08:00", "09:00", EstadoFranja.BLOQUEADA,
                "x".repeat(GestorAgendasCliente.MAX_MOTIVO + 1))).mensaje().contains("«Motivo de bloqueo»"));
    }

    @Test
    void anadirFranjaSolapada() {
        Agenda agenda = creada();
        gestor.anadirFranja(agenda.id(), franja("08:00", "10:00", EstadoFranja.DISPONIBLE, ""));
        ResultadoAgendas<Agenda> r = gestor.anadirFranja(agenda.id(),
                franja("09:00", "11:00", EstadoFranja.DISPONIBLE, ""));
        assertFalse(r.exito());
        assertTrue(r.mensaje().contains("solapa"));
        assertEquals(List.of(ProtocoloAgendas.CAMPO_INICIO, ProtocoloAgendas.CAMPO_FIN), r.camposConError());
    }

    @Test
    void modificarFranjaCorrecta() {
        Agenda agenda = creada();
        FranjaAgenda original = gestor.anadirFranja(agenda.id(),
                franja("08:00", "09:00", EstadoFranja.DISPONIBLE, "")).valor().franjas().get(0);
        ResultadoAgendas<Agenda> r = gestor.modificarFranja(agenda.id(), original.id(),
                franja("08:00", "10:00", EstadoFranja.BLOQUEADA, "Reunión"));
        assertTrue(r.exito(), r.mensaje());
        assertTrue(r.mensaje().contains("modificada"));
        assertEquals(EstadoFranja.BLOQUEADA, r.valor().franjas().get(0).estado());
    }

    @Test
    void modificarFranjaConErrores() {
        Agenda agenda = creada();
        assertTrue(gestor.modificarFranja(agenda.id(), 99,
                franja("", "", null, "")).mensaje().contains("Revisa también"));
        assertFalse(gestor.modificarFranja(agenda.id(), 99,
                franja("08:00", "09:00", EstadoFranja.DISPONIBLE, "")).exito());
    }

    @Test
    void modificarFranjaSolapada() {
        Agenda agenda = creada();
        gestor.anadirFranja(agenda.id(), franja("08:00", "09:00", EstadoFranja.DISPONIBLE, ""));
        FranjaAgenda segunda = gestor.anadirFranja(agenda.id(),
                franja("09:00", "10:00", EstadoFranja.DISPONIBLE, "")).valor().franjas().get(1);
        ResultadoAgendas<Agenda> r = gestor.modificarFranja(agenda.id(), segunda.id(),
                franja("08:00", "10:00", EstadoFranja.DISPONIBLE, ""));
        assertFalse(r.exito());
        assertEquals(List.of(ProtocoloAgendas.CAMPO_INICIO, ProtocoloAgendas.CAMPO_FIN), r.camposConError());
    }

    @Test
    void bloquearFranja() {
        Agenda agenda = creada();
        FranjaAgenda original = gestor.anadirFranja(agenda.id(),
                franja("08:00", "09:00", EstadoFranja.DISPONIBLE, "")).valor().franjas().get(0);
        ResultadoAgendas<Agenda> r = gestor.bloquearFranja(agenda.id(), original.id(), "  Reunión  ");
        assertTrue(r.exito());
        assertEquals("Reunión", r.valor().franjas().get(0).motivoBloqueo());

        assertTrue(gestor.bloquearFranja(agenda.id(), original.id(), " ").mensaje().contains("«Motivo"));
        assertTrue(gestor.bloquearFranja(agenda.id(), original.id(),
                "x".repeat(GestorAgendasCliente.MAX_MOTIVO + 1)).mensaje().contains("«Motivo"));
        assertFalse(gestor.bloquearFranja(agenda.id(), 99, "Reunión").exito());
    }

    @Test
    void desbloquearFranja() {
        Agenda agenda = creada();
        FranjaAgenda original = gestor.anadirFranja(agenda.id(),
                franja("08:00", "09:00", EstadoFranja.BLOQUEADA, "Reunión")).valor().franjas().get(0);
        ResultadoAgendas<Agenda> r = gestor.desbloquearFranja(agenda.id(), original.id());
        assertTrue(r.exito());
        assertEquals(EstadoFranja.DISPONIBLE, r.valor().franjas().get(0).estado());
        assertFalse(gestor.desbloquearFranja(agenda.id(), 99).exito());
    }

    // ---- Auxiliares ----

    @Test
    void puedeAdministrarSoloAgendasAbiertas() {
        assertFalse(gestor.puedeAdministrar(null));
        Agenda agenda = creada();
        assertTrue(gestor.puedeAdministrar(agenda));
        assertFalse(gestor.puedeAdministrar(gestor.cerrar(agenda.id()).valor()));
    }

    @Test
    void nombreDelRecurso() {
        assertEquals("Sala de rayos X 1", gestor.nombreRecurso(1));
        assertEquals("Recurso nº 99", gestor.nombreRecurso(99));
    }

    @Test
    void constructorSinReloj() {
        GestorAgendasCliente sinReloj = new GestorAgendasCliente(servicio);
        assertTrue(sinReloj.cargarRecursos().exito());
    }

    private ServicioAgendas servicioQueFalla(CodigoError codigo) {
        return new ServicioAgendasEnMemoria(reloj) {
            @Override
            public List<Recurso> listarRecursos() {
                throw new ExcepcionServicioAgendas(codigo);
            }

            @Override
            public Agenda crear(DatosAgenda datos) {
                throw new ExcepcionServicioAgendas(codigo);
            }

            @Override
            public Agenda buscar(Integer idRecurso, LocalDate fecha) {
                throw new ExcepcionServicioAgendas(codigo);
            }
        };
    }
}

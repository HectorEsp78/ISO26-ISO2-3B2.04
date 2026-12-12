package es.uclm.esi.iso2.servidor.agendas;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.EstadoAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.dominio.ResultadoAgenda;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Pruebas cruzadas del CU14 en el servidor (DEC-052), diseñadas con la skill {@code pruebas-cu}:
 * clases de equivalencia, valores límite y combinación Each Use con aislamiento de inválidas.
 *
 * <p>Casos {@code CP-CU14-01} a {@code CP-CU14-86}. Cada test usa una base de datos H2 nueva en
 * memoria con los scripts de MySQL ({@link BaseDatosAgendas}). Los datos de ejemplo traen la agenda
 * nº 1 del recurso 1 para el 09/12/2026 (08:00-20:00) con cinco franjas: F1 08-10 DISPONIBLE,
 * F2 10-11 BLOQUEADA, F3 11-14 DISPONIBLE, F4 14-15 BLOQUEADA y F5 15-20 DISPONIBLE. El momento
 * actual está fijado en el miércoles 2026-12-02 a las 10:00.</p>
 */
class AgendaServicePruebasCU14Test {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

    /** Agenda y franjas de los datos de ejemplo (02_datos.sql). */
    private static final long AGENDA_1 = 1;
    private static final long F1 = 1;
    private static final long F2 = 2;

    private FabricaConexiones conexiones;
    private AgendaDAO dao;
    private AgendaService servicio;

    @BeforeEach
    void setUp() {
        conexiones = BaseDatosAgendas.nueva();
        dao = new AgendaDAO(conexiones);
        servicio = new AgendaService(dao, HOY);
    }

    @AfterEach
    void tearDown() {
        servicio = null;
        dao = null;
        conexiones = null;
    }

    // ------------------------------------------------------------------ datos de prueba

    private static LocalDate dia(int dia) {
        return LocalDate.of(2026, 12, dia);
    }

    private static LocalTime hora(int hora, int minuto) {
        return LocalTime.of(hora, minuto);
    }

    private static LocalDateTime dic(int dia, int hora, int minuto) {
        return LocalDateTime.of(2026, 12, dia, hora, minuto);
    }

    private static String texto(int longitud) {
        return "a".repeat(longitud);
    }

    private static DatosAgenda datosAgenda(Integer recurso, LocalDate fecha, LocalTime apertura, LocalTime cierre,
            String observaciones) {
        return new DatosAgenda(recurso, fecha, apertura, cierre, observaciones);
    }

    /** Datos nominales: recurso 2, miércoles 09/12, de 08:00 a 20:00, sin observaciones. */
    private static DatosAgenda nominal() {
        return datosAgenda(2, dia(9), hora(8, 0), hora(20, 0), null);
    }

    private static DatosFranja franja(LocalTime inicio, LocalTime fin, EstadoFranja estado, String motivo) {
        return new DatosFranja(inicio, fin, estado, motivo);
    }

    private static DatosFranja disponible(LocalTime inicio, LocalTime fin) {
        return franja(inicio, fin, EstadoFranja.DISPONIBLE, null);
    }

    /** Crea la agenda A2: recurso 2, jueves 10/12, de 08:00 a 14:00 y sin franjas. */
    private long crearA2() {
        return servicio.crearAgenda(datosAgenda(2, dia(10), hora(8, 0), hora(14, 0), null)).id();
    }

    /** A2 con F1 08:00-10:00 DISPONIBLE y F2 10:00-11:00 BLOQUEADA «Reunión». */
    private Agenda crearA2ConDosFranjas() {
        long id = crearA2();
        servicio.anadirFranja(id, disponible(hora(8, 0), hora(10, 0)));
        return servicio.anadirFranja(id, franja(hora(10, 0), hora(11, 0), EstadoFranja.BLOQUEADA, "Reunión"));
    }

    private static List<Long> idsFranjas(Agenda agenda) {
        List<Long> ids = new ArrayList<>();
        for (FranjaAgenda f : agenda.franjas()) {
            ids.add(f.id());
        }
        return ids;
    }

    private static void assertRechazo(CodigoError codigo, String detalle, Executable operacion) {
        AgendaException e = assertThrows(AgendaException.class, operacion);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    /** Crear con esos datos se rechaza y la base de datos sigue teniendo solo la agenda de ejemplo. */
    private void assertCreacionRechazada(CodigoError codigo, String detalle, DatosAgenda datos) {
        assertRechazo(codigo, detalle, () -> servicio.crearAgenda(datos));
        assertEquals(1, servicio.buscarAgendas(null, null, null).size());
    }

    // ============================================================ crearAgenda: casos válidos

    @Test
    @DisplayName("CP-CU14-01: Crear agenda nominal (otro recurso el mismo día que la de ejemplo): queda ABIERTA y sin franjas (CA-01)")
    void cp01CrearNominal() {
        Agenda agenda = servicio.crearAgenda(nominal());

        assertTrue(agenda.id() > 0);
        assertEquals(2, agenda.idRecurso());
        assertEquals(dia(9), agenda.fecha());
        assertEquals(hora(8, 0), agenda.apertura());
        assertEquals(hora(20, 0), agenda.cierre());
        assertEquals(EstadoAgenda.ABIERTA, agenda.estado());
        assertEquals("", agenda.observaciones());
        assertTrue(agenda.franjas().isEmpty());
    }

    @Test
    @DisplayName("CP-CU14-02: Crear agenda para hoy con jornada de 1 minuto y observaciones")
    void cp02CrearHoyJornadaMinima() {
        Agenda agenda = servicio.crearAgenda(datosAgenda(2, dia(2), hora(9, 0), hora(9, 1), "Jornada reducida"));

        assertEquals(EstadoAgenda.ABIERTA, agenda.estado());
        assertEquals(dia(2), agenda.fecha());
        assertEquals("Jornada reducida", agenda.observaciones());
    }

    @Test
    @DisplayName("CP-CU14-03: Crear agenda del mismo recurso otro día con 500 caracteres de observaciones")
    void cp03CrearMismoRecursoOtroDia500() {
        Agenda agenda = servicio.crearAgenda(datosAgenda(1, dia(10), hora(8, 0), hora(20, 0), texto(500)));

        assertEquals(EstadoAgenda.ABIERTA, agenda.estado());
        assertEquals(500, agenda.observaciones().length());
        assertEquals(2, servicio.buscarAgendas(1, null, null).size());
    }

    @Test
    @DisplayName("CP-CU14-04: La agenda creada se conserva al crear un servicio nuevo sobre la misma base de datos (CA-11)")
    void cp04Persistencia() {
        Agenda creada = servicio.crearAgenda(nominal());

        AgendaService reiniciado = new AgendaService(new AgendaDAO(conexiones), HOY);

        assertEquals(creada, reiniciado.buscarAgenda(2, dia(9)));
    }

    // ============================================================ crearAgenda: casos inválidos

    @Test
    @DisplayName("CP-CU14-05: Crear sin datos: falta el recurso")
    void cp05CrearDatosNulos() {
        assertCreacionRechazada(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_RECURSO, null);
    }

    @Test
    @DisplayName("CP-CU14-06: Crear sin recurso: falta el campo idRecurso (FA-01)")
    void cp06CrearSinRecurso() {
        assertCreacionRechazada(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_RECURSO,
                datosAgenda(null, dia(9), hora(8, 0), hora(20, 0), null));
    }

    @Test
    @DisplayName("CP-CU14-07: Crear sin fecha: falta el campo fecha (FA-01)")
    void cp07CrearSinFecha() {
        assertCreacionRechazada(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_FECHA,
                datosAgenda(2, null, hora(8, 0), hora(20, 0), null));
    }

    @Test
    @DisplayName("CP-CU14-08: Crear sin hora de apertura: falta el campo apertura (FA-01)")
    void cp08CrearSinApertura() {
        assertCreacionRechazada(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_APERTURA,
                datosAgenda(2, dia(9), null, hora(20, 0), null));
    }

    @Test
    @DisplayName("CP-CU14-09: Crear sin hora de cierre: falta el campo cierre (FA-01)")
    void cp09CrearSinCierre() {
        assertCreacionRechazada(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_CIERRE,
                datosAgenda(2, dia(9), hora(8, 0), null, null));
    }

    @Test
    @DisplayName("CP-CU14-10: Crear con un recurso que no existe: idRecurso no válido (FA-02, CA-03)")
    void cp10CrearRecursoInexistente() {
        assertCreacionRechazada(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_RECURSO,
                datosAgenda(99, dia(9), hora(8, 0), hora(20, 0), null));
    }

    @Test
    @DisplayName("CP-CU14-11: Crear con fecha de ayer: FECHA_PASADA (FA-03, RN-06, CA-04)")
    void cp11CrearFechaAyer() {
        assertCreacionRechazada(CodigoError.FECHA_PASADA, ProtocoloAgendas.CAMPO_FECHA,
                datosAgenda(2, dia(1), hora(8, 0), hora(20, 0), null));
    }

    @Test
    @DisplayName("CP-CU14-12: Crear con apertura igual al cierre: apertura no válida")
    void cp12CrearAperturaIgualCierre() {
        assertCreacionRechazada(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_APERTURA,
                datosAgenda(2, dia(9), hora(9, 0), hora(9, 0), null));
    }

    @Test
    @DisplayName("CP-CU14-13: Crear con apertura posterior al cierre: apertura no válida")
    void cp13CrearAperturaPosterior() {
        assertCreacionRechazada(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_APERTURA,
                datosAgenda(2, dia(9), hora(20, 0), hora(8, 0), null));
    }

    @Test
    @DisplayName("CP-CU14-14: Crear con 501 caracteres de observaciones: observaciones no válidas")
    void cp14CrearObservaciones501() {
        assertCreacionRechazada(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_OBSERVACIONES,
                datosAgenda(2, dia(9), hora(8, 0), hora(20, 0), texto(501)));
    }

    @Test
    @DisplayName("CP-CU14-15: Crear una segunda agenda del mismo recurso y día: AGENDA_YA_EXISTE y no se duplica (FA-04, RN-03, CA-05)")
    void cp15CrearDuplicada() {
        assertCreacionRechazada(CodigoError.AGENDA_YA_EXISTE, null,
                datosAgenda(1, dia(9), hora(9, 0), hora(12, 0), null));
        assertEquals(1, servicio.buscarAgendas(1, dia(9), dia(9)).size());
    }

    // ============================================================ buscarAgenda / buscarAgendas

    @Test
    @DisplayName("CP-CU14-16: Consultar la agenda de ejemplo: cinco franjas ordenadas, dos de ellas bloqueadas (6.1, RN-05)")
    void cp16BuscarAgenda() {
        Agenda agenda = servicio.buscarAgenda(1, dia(9));

        assertEquals(AGENDA_1, agenda.id());
        assertEquals(EstadoAgenda.ABIERTA, agenda.estado());
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L), idsFranjas(agenda));
        assertTrue(agenda.franjas().get(0).disponible());
        assertEquals(EstadoFranja.BLOQUEADA, agenda.franjas().get(1).estado());
        assertEquals("Mantenimiento", agenda.franjas().get(1).motivoBloqueo());
        assertEquals(EstadoFranja.BLOQUEADA, agenda.franjas().get(3).estado());
    }

    @Test
    @DisplayName("CP-CU14-17: Consultar un día sin agenda: AGENDA_NO_ENCONTRADA (FA-06)")
    void cp17BuscarSinAgenda() {
        assertRechazo(CodigoError.AGENDA_NO_ENCONTRADA, null, () -> servicio.buscarAgenda(1, dia(10)));
    }

    @Test
    @DisplayName("CP-CU14-18: Consultar sin recurso: falta idRecurso")
    void cp18BuscarSinRecurso() {
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_RECURSO,
                () -> servicio.buscarAgenda(null, dia(9)));
    }

    @Test
    @DisplayName("CP-CU14-19: Consultar sin fecha: falta fecha")
    void cp19BuscarSinFecha() {
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_FECHA,
                () -> servicio.buscarAgenda(1, null));
    }

    @Test
    @DisplayName("CP-CU14-20: Buscar agendas con desde igual a hasta: devuelve la agenda de ese día")
    void cp20BuscarRangoUnDia() {
        List<Agenda> agendas = servicio.buscarAgendas(1, dia(9), dia(9));

        assertEquals(1, agendas.size());
        assertEquals(AGENDA_1, agendas.get(0).id());
    }

    @Test
    @DisplayName("CP-CU14-21: Buscar agendas sin filtros: todas, ordenadas por fecha")
    void cp21BuscarSinFiltros() {
        long a2 = crearA2();

        List<Agenda> agendas = servicio.buscarAgendas(null, null, null);

        assertEquals(2, agendas.size());
        assertEquals(AGENDA_1, agendas.get(0).id());
        assertEquals(a2, agendas.get(1).id());
    }

    @Test
    @DisplayName("CP-CU14-22: Buscar agendas con hasta anterior a desde: hasta no válido")
    void cp22BuscarRangoInvertido() {
        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_HASTA,
                () -> servicio.buscarAgendas(1, dia(10), dia(9)));
    }

    // ============================================================ cerrarAgenda / eliminarAgenda

    @Test
    @DisplayName("CP-CU14-23: Cerrar una agenda abierta: queda CERRADA y conserva sus franjas (6.4)")
    void cp23Cerrar() {
        Agenda agenda = servicio.cerrarAgenda(AGENDA_1);

        assertEquals(EstadoAgenda.CERRADA, agenda.estado());
        assertEquals(5, agenda.franjas().size());
        assertEquals(EstadoAgenda.CERRADA, servicio.buscarAgenda(1, dia(9)).estado());
    }

    @Test
    @DisplayName("CP-CU14-24: Cerrar una agenda ya cerrada: AGENDA_CERRADA")
    void cp24CerrarYaCerrada() {
        servicio.cerrarAgenda(AGENDA_1);

        assertRechazo(CodigoError.AGENDA_CERRADA, null, () -> servicio.cerrarAgenda(AGENDA_1));
    }

    @Test
    @DisplayName("CP-CU14-25: Cerrar una agenda que no existe: AGENDA_NO_ENCONTRADA")
    void cp25CerrarInexistente() {
        assertRechazo(CodigoError.AGENDA_NO_ENCONTRADA, null, () -> servicio.cerrarAgenda(999));
    }

    @Test
    @DisplayName("CP-CU14-26: Eliminar una agenda: desaparece con sus franjas y se puede volver a crear (6.4)")
    void cp26Eliminar() {
        servicio.eliminarAgenda(AGENDA_1);

        assertRechazo(CodigoError.AGENDA_NO_ENCONTRADA, null, () -> servicio.buscarAgenda(1, dia(9)));
        assertTrue(dao.buscarFranja(AGENDA_1, F1).isEmpty());
        assertEquals(EstadoAgenda.ABIERTA,
                servicio.crearAgenda(datosAgenda(1, dia(9), hora(8, 0), hora(20, 0), null)).estado());
    }

    @Test
    @DisplayName("CP-CU14-27: Eliminar una agenda que no existe: AGENDA_NO_ENCONTRADA")
    void cp27EliminarInexistente() {
        assertRechazo(CodigoError.AGENDA_NO_ENCONTRADA, null, () -> servicio.eliminarAgenda(999));
    }

    // ============================================================ anadirFranja: casos válidos

    @Test
    @DisplayName("CP-CU14-28: Añadir una franja que ocupa toda la jornada, sin estado: queda DISPONIBLE (6.3)")
    void cp28AnadirFranjaJornadaCompleta() {
        long a2 = crearA2();

        Agenda agenda = servicio.anadirFranja(a2, franja(hora(8, 0), hora(14, 0), null, null));

        assertEquals(1, agenda.franjas().size());
        FranjaAgenda f = agenda.franjas().get(0);
        assertEquals(hora(8, 0), f.inicio());
        assertEquals(hora(14, 0), f.fin());
        assertEquals(EstadoFranja.DISPONIBLE, f.estado());
        assertEquals("", f.motivoBloqueo());
    }

    @Test
    @DisplayName("CP-CU14-29: Añadir una franja BLOQUEADA adyacente a otra con motivo de 1 carácter: no hay solape")
    void cp29AnadirFranjaAdyacente() {
        long a2 = crearA2();
        servicio.anadirFranja(a2, disponible(hora(8, 0), hora(10, 0)));

        Agenda agenda = servicio.anadirFranja(a2, franja(hora(10, 0), hora(11, 0), EstadoFranja.BLOQUEADA, "R"));

        assertEquals(2, agenda.franjas().size());
        FranjaAgenda f = agenda.franjas().get(1);
        assertEquals(EstadoFranja.BLOQUEADA, f.estado());
        assertEquals("R", f.motivoBloqueo());
    }

    @Test
    @DisplayName("CP-CU14-30: Añadir una franja de 1 minuto BLOQUEADA con motivo de 255 caracteres")
    void cp30AnadirFranjaMinimaMotivo255() {
        long a2 = crearA2();
        servicio.anadirFranja(a2, disponible(hora(8, 0), hora(10, 0)));

        Agenda agenda = servicio.anadirFranja(a2,
                franja(hora(11, 0), hora(11, 1), EstadoFranja.BLOQUEADA, texto(255)));

        assertEquals(2, agenda.franjas().size());
        assertEquals(255, agenda.franjas().get(1).motivoBloqueo().length());
    }

    @Test
    @DisplayName("CP-CU14-31: Añadir una franja DISPONIBLE con motivo: el motivo se descarta")
    void cp31AnadirDisponibleConMotivo() {
        long a2 = crearA2();

        Agenda agenda = servicio.anadirFranja(a2,
                franja(hora(12, 0), hora(13, 0), EstadoFranja.DISPONIBLE, "ignorado"));

        assertEquals(EstadoFranja.DISPONIBLE, agenda.franjas().get(0).estado());
        assertEquals("", agenda.franjas().get(0).motivoBloqueo());
    }

    // ============================================================ anadirFranja: casos inválidos

    @Test
    @DisplayName("CP-CU14-32: Añadir una franja sin datos: falta inicio")
    void cp32AnadirDatosNulos() {
        long a2 = crearA2();

        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(a2, null));
    }

    @Test
    @DisplayName("CP-CU14-33: Añadir una franja sin inicio: falta inicio")
    void cp33AnadirSinInicio() {
        long a2 = crearA2();

        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(a2, disponible(null, hora(10, 0))));
    }

    @Test
    @DisplayName("CP-CU14-34: Añadir una franja sin fin: falta fin")
    void cp34AnadirSinFin() {
        long a2 = crearA2();

        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_FIN,
                () -> servicio.anadirFranja(a2, disponible(hora(9, 0), null)));
    }

    @Test
    @DisplayName("CP-CU14-35: Añadir una franja con inicio igual al fin: inicio no válido")
    void cp35AnadirInicioIgualFin() {
        long a2 = crearA2();

        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(a2, disponible(hora(9, 0), hora(9, 0))));
    }

    @Test
    @DisplayName("CP-CU14-36: Añadir una franja con inicio posterior al fin: inicio no válido")
    void cp36AnadirInicioPosterior() {
        long a2 = crearA2();

        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(a2, disponible(hora(10, 0), hora(9, 0))));
    }

    @Test
    @DisplayName("CP-CU14-37: Añadir una franja que empieza 1 minuto antes de la apertura: inicio no válido")
    void cp37AnadirAntesApertura() {
        long a2 = crearA2();

        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(a2, disponible(hora(7, 59), hora(9, 0))));
    }

    @Test
    @DisplayName("CP-CU14-38: Añadir una franja que acaba 1 minuto después del cierre: rechazada (detalle inicio)")
    void cp38AnadirDespuesCierre() {
        long a2 = crearA2();

        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.anadirFranja(a2, disponible(hora(13, 0), hora(14, 1))));
    }

    @Test
    @DisplayName("CP-CU14-39: Añadir una franja que se solapa en parte con otra: FRANJA_SOLAPADA y no se guarda (FA-05, RN-04, CA-06)")
    void cp39AnadirSolapeParcial() {
        long a2 = crearA2();
        servicio.anadirFranja(a2, disponible(hora(8, 0), hora(10, 0)));

        assertRechazo(CodigoError.FRANJA_SOLAPADA, null,
                () -> servicio.anadirFranja(a2, disponible(hora(9, 30), hora(10, 30))));
        assertEquals(1, servicio.buscarAgenda(2, dia(10)).franjas().size());
    }

    @Test
    @DisplayName("CP-CU14-40: Añadir una franja que se solapa 1 minuto con otra: FRANJA_SOLAPADA")
    void cp40AnadirSolapeUnMinuto() {
        long a2 = crearA2();
        servicio.anadirFranja(a2, disponible(hora(8, 0), hora(10, 0)));

        assertRechazo(CodigoError.FRANJA_SOLAPADA, null,
                () -> servicio.anadirFranja(a2, disponible(hora(9, 59), hora(11, 0))));
    }

    @Test
    @DisplayName("CP-CU14-41: Añadir una franja contenida dentro de otra: FRANJA_SOLAPADA")
    void cp41AnadirFranjaContenida() {
        long a2 = crearA2();
        servicio.anadirFranja(a2, disponible(hora(8, 0), hora(10, 0)));

        assertRechazo(CodigoError.FRANJA_SOLAPADA, null,
                () -> servicio.anadirFranja(a2, disponible(hora(8, 30), hora(9, 0))));
    }

    @Test
    @DisplayName("CP-CU14-42: Añadir una franja BLOQUEADA sin motivo: falta motivo")
    void cp42AnadirBloqueadaSinMotivo() {
        long a2 = crearA2();

        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.anadirFranja(a2, franja(hora(9, 0), hora(10, 0), EstadoFranja.BLOQUEADA, null)));
    }

    @Test
    @DisplayName("CP-CU14-43: Añadir una franja BLOQUEADA con motivo en blanco: falta motivo")
    void cp43AnadirBloqueadaMotivoBlanco() {
        long a2 = crearA2();

        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.anadirFranja(a2, franja(hora(9, 0), hora(10, 0), EstadoFranja.BLOQUEADA, "   ")));
    }

    @Test
    @DisplayName("CP-CU14-44: Añadir una franja BLOQUEADA con motivo de 256 caracteres: motivo no válido")
    void cp44AnadirBloqueadaMotivo256() {
        long a2 = crearA2();

        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.anadirFranja(a2,
                        franja(hora(9, 0), hora(10, 0), EstadoFranja.BLOQUEADA, texto(256))));
    }

    @Test
    @DisplayName("CP-CU14-45: Añadir una franja a una agenda cerrada: AGENDA_CERRADA")
    void cp45AnadirAgendaCerrada() {
        long a2 = crearA2();
        servicio.cerrarAgenda(a2);

        assertRechazo(CodigoError.AGENDA_CERRADA, null,
                () -> servicio.anadirFranja(a2, disponible(hora(9, 0), hora(10, 0))));
    }

    @Test
    @DisplayName("CP-CU14-46: Añadir una franja a una agenda que no existe: AGENDA_NO_ENCONTRADA")
    void cp46AnadirAgendaInexistente() {
        assertRechazo(CodigoError.AGENDA_NO_ENCONTRADA, null,
                () -> servicio.anadirFranja(999, disponible(hora(9, 0), hora(10, 0))));
    }

    // ============================================================ modificarFranja: casos válidos

    @Test
    @DisplayName("CP-CU14-47: Modificar solo las horas de una franja: conserva su estado (6.3)")
    void cp47ModificarHoras() {
        Agenda a2 = crearA2ConDosFranjas();
        long f1 = a2.franjas().get(0).id();

        Agenda agenda = servicio.modificarFranja(a2.id(), f1, franja(hora(8, 0), hora(9, 30), null, null));

        FranjaAgenda f = agenda.franjas().get(0);
        assertEquals(f1, f.id());
        assertEquals(hora(8, 0), f.inicio());
        assertEquals(hora(9, 30), f.fin());
        assertEquals(EstadoFranja.DISPONIBLE, f.estado());
    }

    @Test
    @DisplayName("CP-CU14-48: Modificar una franja con su mismo rango: no se solapa consigo misma")
    void cp48ModificarMismoRango() {
        Agenda a2 = crearA2ConDosFranjas();
        long f1 = a2.franjas().get(0).id();

        Agenda agenda = servicio.modificarFranja(a2.id(), f1, disponible(hora(8, 0), hora(10, 0)));

        assertEquals(hora(10, 0), agenda.franjas().get(0).fin());
    }

    @Test
    @DisplayName("CP-CU14-49: Modificar una franja con todos los campos vacíos: conserva sus valores")
    void cp49ModificarTodoNulo() {
        Agenda a2 = crearA2ConDosFranjas();
        FranjaAgenda f2 = a2.franjas().get(1);

        Agenda agenda = servicio.modificarFranja(a2.id(), f2.id(), franja(null, null, null, null));

        assertEquals(f2, agenda.franjas().get(1));
        assertEquals("Reunión", agenda.franjas().get(1).motivoBloqueo());
    }

    @Test
    @DisplayName("CP-CU14-50: Modificar una franja BLOQUEADA a DISPONIBLE: se vacía el motivo")
    void cp50ModificarADisponible() {
        Agenda a2 = crearA2ConDosFranjas();
        long f2 = a2.franjas().get(1).id();

        Agenda agenda = servicio.modificarFranja(a2.id(), f2, franja(null, null, EstadoFranja.DISPONIBLE, null));

        assertEquals(EstadoFranja.DISPONIBLE, agenda.franjas().get(1).estado());
        assertEquals("", agenda.franjas().get(1).motivoBloqueo());
    }

    @Test
    @DisplayName("CP-CU14-51: Modificar una franja DISPONIBLE a BLOQUEADA con motivo")
    void cp51ModificarABloqueada() {
        Agenda a2 = crearA2ConDosFranjas();
        long f1 = a2.franjas().get(0).id();

        Agenda agenda = servicio.modificarFranja(a2.id(), f1,
                franja(null, null, EstadoFranja.BLOQUEADA, "Avería"));

        assertEquals(EstadoFranja.BLOQUEADA, agenda.franjas().get(0).estado());
        assertEquals("Avería", agenda.franjas().get(0).motivoBloqueo());
    }

    // ============================================================ modificarFranja: casos inválidos

    @Test
    @DisplayName("CP-CU14-52: Modificar una franja sin datos: falta inicio")
    void cp52ModificarDatosNulos() {
        Agenda a2 = crearA2ConDosFranjas();
        long f1 = a2.franjas().get(0).id();

        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.modificarFranja(a2.id(), f1, null));
    }

    @Test
    @DisplayName("CP-CU14-53: Modificar una franja que no existe: FRANJA_NO_ENCONTRADA")
    void cp53ModificarFranjaInexistente() {
        Agenda a2 = crearA2ConDosFranjas();

        assertRechazo(CodigoError.FRANJA_NO_ENCONTRADA, null,
                () -> servicio.modificarFranja(a2.id(), 999, disponible(hora(8, 0), hora(9, 0))));
    }

    @Test
    @DisplayName("CP-CU14-54: Modificar una franja para que se solape con otra: FRANJA_SOLAPADA (FA-05)")
    void cp54ModificarSolape() {
        Agenda a2 = crearA2ConDosFranjas();
        long f1 = a2.franjas().get(0).id();

        assertRechazo(CodigoError.FRANJA_SOLAPADA, null,
                () -> servicio.modificarFranja(a2.id(), f1, disponible(hora(8, 0), hora(10, 30))));
        assertEquals(hora(10, 0), servicio.buscarAgenda(2, dia(10)).franjas().get(0).fin());
    }

    @Test
    @DisplayName("CP-CU14-55: Bloquear al modificar una franja que no tenía motivo, sin indicarlo: falta motivo")
    void cp55ModificarBloqueadaSinMotivo() {
        Agenda a2 = crearA2ConDosFranjas();
        long f1 = a2.franjas().get(0).id();

        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.modificarFranja(a2.id(), f1, franja(null, null, EstadoFranja.BLOQUEADA, null)));
    }

    @Test
    @DisplayName("CP-CU14-56: Modificar una franja para que acabe después del cierre: rechazada (detalle inicio)")
    void cp56ModificarFueraJornada() {
        Agenda a2 = crearA2ConDosFranjas();
        long f2 = a2.franjas().get(1).id();

        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.modificarFranja(a2.id(), f2, franja(null, hora(14, 1), null, null)));
    }

    @Test
    @DisplayName("CP-CU14-57: Modificar solo el inicio a una hora posterior al fin que se conserva: inicio no válido")
    void cp57ModificarInicioPosteriorAlFinConservado() {
        Agenda a2 = crearA2ConDosFranjas();
        long f1 = a2.franjas().get(0).id();

        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_INICIO,
                () -> servicio.modificarFranja(a2.id(), f1, franja(hora(10, 30), null, null, null)));
    }

    @Test
    @DisplayName("CP-CU14-58: Modificar una franja de una agenda cerrada: AGENDA_CERRADA")
    void cp58ModificarAgendaCerrada() {
        Agenda a2 = crearA2ConDosFranjas();
        long f1 = a2.franjas().get(0).id();
        servicio.cerrarAgenda(a2.id());

        assertRechazo(CodigoError.AGENDA_CERRADA, null,
                () -> servicio.modificarFranja(a2.id(), f1, disponible(hora(8, 0), hora(9, 0))));
    }

    @Test
    @DisplayName("CP-CU14-59: Modificar una franja que pertenece a otra agenda: FRANJA_NO_ENCONTRADA")
    void cp59ModificarFranjaDeOtraAgenda() {
        Agenda a2 = crearA2ConDosFranjas();

        assertRechazo(CodigoError.FRANJA_NO_ENCONTRADA, null,
                () -> servicio.modificarFranja(a2.id(), F1, disponible(hora(12, 0), hora(13, 0))));
    }

    // ============================================================ bloquearFranja

    @Test
    @DisplayName("CP-CU14-60: Bloquear una franja: queda BLOQUEADA y deja de estar disponible (CA-07)")
    void cp60Bloquear() {
        Agenda agenda = servicio.bloquearFranja(AGENDA_1, F1, "Avería");

        assertEquals(EstadoFranja.BLOQUEADA, agenda.franjas().get(0).estado());
        assertEquals("Avería", agenda.franjas().get(0).motivoBloqueo());
        List<Agenda> disponibles = servicio.consultarDisponibilidad(1, dia(9), dia(9));
        assertEquals(List.of(3L, 5L), idsFranjas(disponibles.get(0)));
    }

    @Test
    @DisplayName("CP-CU14-61: Bloquear una franja con motivo de 255 caracteres")
    void cp61BloquearMotivo255() {
        Agenda agenda = servicio.bloquearFranja(AGENDA_1, F1, texto(255));

        assertEquals(EstadoFranja.BLOQUEADA, agenda.franjas().get(0).estado());
        assertEquals(255, agenda.franjas().get(0).motivoBloqueo().length());
    }

    @Test
    @DisplayName("CP-CU14-62: Bloquear una franja sin motivo: falta motivo")
    void cp62BloquearSinMotivo() {
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.bloquearFranja(AGENDA_1, F1, null));
        assertTrue(servicio.buscarAgenda(1, dia(9)).franjas().get(0).disponible());
    }

    @Test
    @DisplayName("CP-CU14-63: Bloquear una franja con motivo en blanco: falta motivo")
    void cp63BloquearMotivoBlanco() {
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.bloquearFranja(AGENDA_1, F1, "   "));
    }

    @Test
    @DisplayName("CP-CU14-64: Bloquear una franja con motivo de 256 caracteres: motivo no válido")
    void cp64BloquearMotivo256() {
        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_MOTIVO,
                () -> servicio.bloquearFranja(AGENDA_1, F1, texto(256)));
    }

    @Test
    @DisplayName("CP-CU14-65: Bloquear una franja que no existe: FRANJA_NO_ENCONTRADA")
    void cp65BloquearFranjaInexistente() {
        assertRechazo(CodigoError.FRANJA_NO_ENCONTRADA, null,
                () -> servicio.bloquearFranja(AGENDA_1, 99, "Avería"));
    }

    @Test
    @DisplayName("CP-CU14-66: Bloquear una franja de una agenda cerrada: AGENDA_CERRADA")
    void cp66BloquearAgendaCerrada() {
        servicio.cerrarAgenda(AGENDA_1);

        assertRechazo(CodigoError.AGENDA_CERRADA, null,
                () -> servicio.bloquearFranja(AGENDA_1, F1, "Avería"));
    }

    @Test
    @DisplayName("CP-CU14-67: Bloquear una franja de una agenda que no existe: AGENDA_NO_ENCONTRADA")
    void cp67BloquearAgendaInexistente() {
        assertRechazo(CodigoError.AGENDA_NO_ENCONTRADA, null,
                () -> servicio.bloquearFranja(999, F1, "Avería"));
    }

    // ============================================================ desbloquearFranja

    @Test
    @DisplayName("CP-CU14-68: Desbloquear una franja: vuelve a estar DISPONIBLE, sin motivo, y aparece en la disponibilidad (CA-08)")
    void cp68Desbloquear() {
        Agenda agenda = servicio.desbloquearFranja(AGENDA_1, F2);

        assertEquals(EstadoFranja.DISPONIBLE, agenda.franjas().get(1).estado());
        assertEquals("", agenda.franjas().get(1).motivoBloqueo());
        List<Agenda> disponibles = servicio.consultarDisponibilidad(1, dia(9), dia(9));
        assertEquals(List.of(1L, 2L, 3L, 5L), idsFranjas(disponibles.get(0)));
    }

    @Test
    @DisplayName("CP-CU14-69: Desbloquear una franja que ya estaba disponible: sigue DISPONIBLE")
    void cp69DesbloquearYaDisponible() {
        Agenda agenda = servicio.desbloquearFranja(AGENDA_1, F1);

        assertEquals(EstadoFranja.DISPONIBLE, agenda.franjas().get(0).estado());
    }

    @Test
    @DisplayName("CP-CU14-70: Desbloquear una franja que no existe: FRANJA_NO_ENCONTRADA")
    void cp70DesbloquearFranjaInexistente() {
        assertRechazo(CodigoError.FRANJA_NO_ENCONTRADA, null, () -> servicio.desbloquearFranja(AGENDA_1, 99));
    }

    @Test
    @DisplayName("CP-CU14-71: Desbloquear una franja de una agenda cerrada: AGENDA_CERRADA")
    void cp71DesbloquearAgendaCerrada() {
        servicio.cerrarAgenda(AGENDA_1);

        assertRechazo(CodigoError.AGENDA_CERRADA, null, () -> servicio.desbloquearFranja(AGENDA_1, F2));
    }

    // ============================================================ consultarDisponibilidad (6.5)

    @Test
    @DisplayName("CP-CU14-72: Disponibilidad de un recurso y día: solo esa agenda y sus franjas DISPONIBLE (CA-09)")
    void cp72DisponibilidadRecursoYDia() {
        long otra = servicio.crearAgenda(nominal()).id();
        servicio.anadirFranja(otra, disponible(hora(8, 0), hora(9, 0)));

        List<Agenda> agendas = servicio.consultarDisponibilidad(1, dia(9), dia(9));

        assertEquals(1, agendas.size());
        assertEquals(AGENDA_1, agendas.get(0).id());
        assertEquals(List.of(1L, 3L, 5L), idsFranjas(agendas.get(0)));
    }

    @Test
    @DisplayName("CP-CU14-73: Disponibilidad sin recurso en un rango: no incluye las agendas cerradas")
    void cp73DisponibilidadSinCerradas() {
        long a2 = crearA2();
        servicio.anadirFranja(a2, disponible(hora(8, 0), hora(9, 0)));
        long a3 = servicio.crearAgenda(datosAgenda(3, dia(11), hora(8, 0), hora(14, 0), null)).id();
        servicio.anadirFranja(a3, disponible(hora(8, 0), hora(9, 0)));
        servicio.cerrarAgenda(a3);

        List<Agenda> agendas = servicio.consultarDisponibilidad(null, dia(1), dia(31));

        assertEquals(2, agendas.size());
        assertEquals(1, agendas.get(0).idRecurso());
        assertEquals(2, agendas.get(1).idRecurso());
    }

    @Test
    @DisplayName("CP-CU14-74: Disponibilidad de un recurso sin agendas: lista vacía (FA-07)")
    void cp74DisponibilidadVacia() {
        assertTrue(servicio.consultarDisponibilidad(2, dia(1), dia(31)).isEmpty());
    }

    @Test
    @DisplayName("CP-CU14-75: Disponibilidad de una agenda con todas sus franjas bloqueadas: la agenda sin franjas")
    void cp75DisponibilidadTodoBloqueado() {
        long a2 = crearA2();
        servicio.anadirFranja(a2, franja(hora(8, 0), hora(10, 0), EstadoFranja.BLOQUEADA, "Obras"));

        List<Agenda> agendas = servicio.consultarDisponibilidad(2, null, null);

        assertEquals(1, agendas.size());
        assertTrue(agendas.get(0).franjas().isEmpty());
    }

    @Test
    @DisplayName("CP-CU14-76: Disponibilidad con hasta anterior a desde: hasta no válido")
    void cp76DisponibilidadRangoInvertido() {
        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_HASTA,
                () -> servicio.consultarDisponibilidad(1, dia(10), dia(9)));
    }

    // ============================================================ comprobar (RN-09, DEC-119)

    @Test
    @DisplayName("CP-CU14-77: Comprobar una cita que coincide exactamente con una franja disponible: DISPONIBLE")
    void cp77ComprobarLimitesFranja() {
        assertEquals(ResultadoAgenda.DISPONIBLE, servicio.comprobar(1, dic(9, 8, 0), dic(9, 10, 0)));
    }

    @Test
    @DisplayName("CP-CU14-78: Comprobar una cita dentro de una franja disponible: DISPONIBLE")
    void cp78ComprobarInterior() {
        assertEquals(ResultadoAgenda.DISPONIBLE, servicio.comprobar(1, dic(9, 11, 30), dic(9, 12, 0)));
    }

    @Test
    @DisplayName("CP-CU14-79: Comprobar una cita de un recurso sin agenda ese día: SIN_AGENDA")
    void cp79ComprobarSinAgenda() {
        assertEquals(ResultadoAgenda.SIN_AGENDA, servicio.comprobar(2, dic(9, 10, 0), dic(9, 10, 30)));
    }

    @Test
    @DisplayName("CP-CU14-80: Comprobar sin inicio: SIN_AGENDA")
    void cp80ComprobarSinInicio() {
        assertEquals(ResultadoAgenda.SIN_AGENDA, servicio.comprobar(1, null, dic(9, 10, 0)));
    }

    @Test
    @DisplayName("CP-CU14-81: Comprobar una cita en una franja bloqueada: NO_DISPONIBLE (RN-05)")
    void cp81ComprobarFranjaBloqueada() {
        assertEquals(ResultadoAgenda.NO_DISPONIBLE, servicio.comprobar(1, dic(9, 10, 0), dic(9, 10, 30)));
    }

    @Test
    @DisplayName("CP-CU14-82: Comprobar una cita que acaba 1 minuto después del fin de la franja: NO_DISPONIBLE")
    void cp82ComprobarFinMasUno() {
        assertEquals(ResultadoAgenda.NO_DISPONIBLE, servicio.comprobar(1, dic(9, 8, 0), dic(9, 10, 1)));
    }

    @Test
    @DisplayName("CP-CU14-83: Comprobar una cita que empieza 1 minuto antes de la jornada: NO_DISPONIBLE")
    void cp83ComprobarInicioMenosUno() {
        assertEquals(ResultadoAgenda.NO_DISPONIBLE, servicio.comprobar(1, dic(9, 7, 59), dic(9, 8, 30)));
    }

    @Test
    @DisplayName("CP-CU14-84: Comprobar una cita que cruza dos franjas disponibles seguidas: NO_DISPONIBLE (DEC-122)")
    void cp84ComprobarCruzaDosFranjas() {
        long a2 = crearA2();
        servicio.anadirFranja(a2, disponible(hora(8, 0), hora(9, 0)));
        servicio.anadirFranja(a2, disponible(hora(9, 0), hora(10, 0)));

        assertEquals(ResultadoAgenda.NO_DISPONIBLE, servicio.comprobar(2, dic(10, 8, 30), dic(10, 9, 30)));
    }

    @Test
    @DisplayName("CP-CU14-85: Comprobar una cita en una franja disponible de una agenda cerrada: NO_DISPONIBLE")
    void cp85ComprobarAgendaCerrada() {
        servicio.cerrarAgenda(AGENDA_1);

        assertEquals(ResultadoAgenda.NO_DISPONIBLE, servicio.comprobar(1, dic(9, 8, 0), dic(9, 9, 0)));
    }

    @Test
    @DisplayName("CP-CU14-86: Comprobar una cita que acaba al día siguiente: NO_DISPONIBLE")
    void cp86ComprobarOtroDia() {
        assertEquals(ResultadoAgenda.NO_DISPONIBLE, servicio.comprobar(1, dic(9, 19, 0), dic(10, 8, 0)));
    }
}

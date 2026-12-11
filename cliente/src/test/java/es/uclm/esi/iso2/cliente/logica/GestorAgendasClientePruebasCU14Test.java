package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioAgendas;
import es.uclm.esi.iso2.cliente.servicio.ServicioAgendas;
import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.EstadoAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Pruebas cruzadas del CU14 en el cliente (DEC-052), diseñadas con la skill {@code pruebas-cu}:
 * clases de equivalencia, valores límite y combinación Each Use con aislamiento de inválidas.
 *
 * <p>Casos {@code CP-CU14-96} a {@code CP-CU14-154}. El {@link GestorAgendasCliente} se prueba con
 * un servicio falso hecho a mano ({@link ServicioFalso}) que guarda lo que recibe y puede simular un
 * error del servidor. En los rechazos locales se comprueba que no se llama al servidor. El momento
 * actual está fijado en el miércoles 2026-12-02 a las 10:00.</p>
 */
class GestorAgendasClientePruebasCU14Test {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

    private static final Recurso R1 = new Recurso(1, "Sala de rayos X 1");
    private static final Recurso R2 = new Recurso(2, "Ecógrafo 1");
    private static final LocalDate DIA_9 = LocalDate.of(2026, 12, 9);

    private ServicioFalso servicio;
    private GestorAgendasCliente gestor;

    @BeforeEach
    void setUp() {
        servicio = new ServicioFalso();
        gestor = new GestorAgendasCliente(servicio, HOY);
    }

    @AfterEach
    void tearDown() {
        gestor = null;
        servicio = null;
    }

    // ------------------------------------------------------------------ datos de prueba

    private static String texto(int longitud) {
        return "a".repeat(longitud);
    }

    private static LocalTime hora(int hora, int minuto) {
        return LocalTime.of(hora, minuto);
    }

    private static FranjaAgenda franja(long id) {
        return new FranjaAgenda(id, hora(8, 0), hora(9, 0), EstadoFranja.DISPONIBLE, "");
    }

    /** Agenda nº 7 del recurso 1 para el 09/12/2026, con las franjas indicadas. */
    private static Agenda agenda(EstadoAgenda estado, List<FranjaAgenda> franjas) {
        return new Agenda(7, 1, DIA_9, hora(8, 0), hora(20, 0), estado, "", franjas);
    }

    private static Agenda abierta() {
        return agenda(EstadoAgenda.ABIERTA, List.of());
    }

    private static EntradaAgenda entrada(Recurso recurso, String fecha, String apertura, String cierre,
            String observaciones) {
        return new EntradaAgenda(recurso, fecha, apertura, cierre, observaciones);
    }

    /** Entrada nominal: recurso 2, 09/12/2026, de 08:00 a 20:00, sin observaciones. */
    private static EntradaAgenda nominal() {
        return entrada(R2, "09/12/2026", "08:00", "20:00", null);
    }

    private static EntradaFranja entradaFranja(String inicio, String fin, EstadoFranja estado, String motivo) {
        return new EntradaFranja(inicio, fin, estado, motivo);
    }

    private static String falta(String etiqueta) {
        return "Falta el campo obligatorio «" + etiqueta + "».";
    }

    /** Rechazo detectado en el cliente: no se llama al servidor. */
    private void assertErrorLocal(ResultadoAgendas<?> r, String mensaje, List<String> campos) {
        assertErrorServidor(r, mensaje, campos);
        assertEquals(0, servicio.llamadas);
    }

    private static void assertErrorServidor(ResultadoAgendas<?> r, String mensaje, List<String> campos) {
        assertFalse(r.exito());
        assertNull(r.valor());
        assertEquals(mensaje, r.mensaje());
        assertEquals(campos, r.camposConError());
    }

    // ============================================================ crear

    @Test
    @DisplayName("CP-CU14-96: Crear agenda con datos nominales y recursos cargados: mensaje con el nombre del recurso (CA-01)")
    void cp96CrearNominal() {
        servicio.recursos = List.of(R1, R2);
        gestor.cargarRecursos();

        ResultadoAgendas<Agenda> r = gestor.crear(nominal());

        assertTrue(r.exito());
        assertEquals("Agenda nº 7 del 09/12/2026 para Ecógrafo 1 creada.", r.mensaje());
        assertEquals(new DatosAgenda(2, DIA_9, hora(8, 0), hora(20, 0), null), servicio.datosAgenda);
    }

    @Test
    @DisplayName("CP-CU14-97: Crear agenda para hoy, jornada de 1 minuto con espacios y 500 caracteres de observaciones")
    void cp97CrearLimitesValidos() {
        ResultadoAgendas<Agenda> r = gestor.crear(entrada(R2, "02/12/2026", " 09:00 ", "09:01", texto(500)));

        assertTrue(r.exito());
        assertEquals("Agenda nº 7 del 02/12/2026 para Recurso nº 2 creada.", r.mensaje());
        assertEquals(new DatosAgenda(2, LocalDate.of(2026, 12, 2), hora(9, 0), hora(9, 1), texto(500)),
                servicio.datosAgenda);
    }

    @Test
    @DisplayName("CP-CU14-98: Crear sin recurso: falta «Recurso» (FA-01, CA-02)")
    void cp98CrearSinRecurso() {
        assertErrorLocal(gestor.crear(entrada(null, "09/12/2026", "08:00", "20:00", null)),
                falta("Recurso"), List.of(ProtocoloAgendas.CAMPO_RECURSO));
    }

    @Test
    @DisplayName("CP-CU14-99: Crear sin fecha: falta «Fecha» (FA-01)")
    void cp99CrearSinFecha() {
        assertErrorLocal(gestor.crear(entrada(R2, "", "08:00", "20:00", null)),
                falta("Fecha"), List.of(ProtocoloAgendas.CAMPO_FECHA));
    }

    @Test
    @DisplayName("CP-CU14-100: Crear con una fecha que no existe (31/02/2026): fecha no válida")
    void cp100CrearFechaInexistente() {
        assertErrorLocal(gestor.crear(entrada(R2, "31/02/2026", "08:00", "20:00", null)),
                "El campo «Fecha» no es válido: debe ser una fecha dd/mm/aaaa no anterior a hoy.",
                List.of(ProtocoloAgendas.CAMPO_FECHA));
    }

    @Test
    @DisplayName("CP-CU14-101: Crear con la apertura en blanco: falta «Apertura»")
    void cp101CrearAperturaBlanco() {
        assertErrorLocal(gestor.crear(entrada(R2, "09/12/2026", "   ", "20:00", null)),
                falta("Apertura"), List.of(ProtocoloAgendas.CAMPO_APERTURA));
    }

    @Test
    @DisplayName("CP-CU14-102: Crear sin cierre: falta «Cierre»")
    void cp102CrearSinCierre() {
        assertErrorLocal(gestor.crear(entrada(R2, "09/12/2026", "08:00", null, null)),
                falta("Cierre"), List.of(ProtocoloAgendas.CAMPO_CIERRE));
    }

    @Test
    @DisplayName("CP-CU14-103: Crear con apertura 24:00: apertura no válida")
    void cp103CrearAperturaFormato() {
        assertErrorLocal(gestor.crear(entrada(R2, "09/12/2026", "24:00", "20:00", null)),
                "El campo «Apertura» no es válido: debe ser una hora hh:mm, por ejemplo 09:30.",
                List.of(ProtocoloAgendas.CAMPO_APERTURA));
    }

    @Test
    @DisplayName("CP-CU14-104: Crear con apertura igual al cierre: apertura no válida")
    void cp104CrearAperturaIgualCierre() {
        assertErrorLocal(gestor.crear(entrada(R2, "09/12/2026", "09:00", "09:00", null)),
                "El campo «Apertura» no es válido: debe ser una hora hh:mm, por ejemplo 09:30.",
                List.of(ProtocoloAgendas.CAMPO_APERTURA));
    }

    @Test
    @DisplayName("CP-CU14-105: Crear con 501 caracteres de observaciones: observaciones no válidas")
    void cp105CrearObservaciones501() {
        assertErrorLocal(gestor.crear(entrada(R2, "09/12/2026", "08:00", "20:00", texto(501))),
                "El campo «Observaciones» no es válido: debe ser un texto de hasta 500 caracteres.",
                List.of(ProtocoloAgendas.CAMPO_OBSERVACIONES));
    }

    @Test
    @DisplayName("CP-CU14-106: Crear con varios errores: explica el primero que falta y marca todos")
    void cp106CrearVariosErrores() {
        assertErrorLocal(gestor.crear(entrada(null, "09/12/2026", "25:00", "20:00", null)),
                falta("Recurso") + " Revisa también los demás campos marcados.",
                List.of(ProtocoloAgendas.CAMPO_RECURSO, ProtocoloAgendas.CAMPO_APERTURA));
    }

    @Test
    @DisplayName("CP-CU14-107: El servidor responde AGENDA_YA_EXISTE: se marcan recurso y fecha (FA-04)")
    void cp107CrearYaExiste() {
        servicio.fallarCon(CodigoError.AGENDA_YA_EXISTE, null);

        assertErrorServidor(gestor.crear(nominal()), "Ya existe una agenda para ese recurso y ese día.",
                List.of(ProtocoloAgendas.CAMPO_RECURSO, ProtocoloAgendas.CAMPO_FECHA));
    }

    @Test
    @DisplayName("CP-CU14-108: El servidor responde que el recurso no existe (FA-02)")
    void cp108CrearRecursoInexistente() {
        servicio.fallarCon(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_RECURSO);

        assertErrorServidor(gestor.crear(nominal()),
                "El campo «Recurso» no es válido: debe ser uno de los de la lista.",
                List.of(ProtocoloAgendas.CAMPO_RECURSO));
    }

    @Test
    @DisplayName("CP-CU14-109: Sin conexión con el servidor al crear (FA-08)")
    void cp109CrearSinConexion() {
        servicio.fallarCon(CodigoError.SIN_CONEXION, null);

        assertErrorServidor(gestor.crear(nominal()),
                "No hay conexión con el servidor. Comprueba que está en marcha e inténtalo de nuevo.", List.of());
    }

    // ============================================================ buscar / buscarRango

    @Test
    @DisplayName("CP-CU14-110: Consultar la agenda de un recurso y día (6.1)")
    void cp110Buscar() {
        servicio.recursos = List.of(R1, R2);
        gestor.cargarRecursos();

        ResultadoAgendas<Agenda> r = gestor.buscar(R1, "09/12/2026");

        assertTrue(r.exito());
        assertEquals("Agenda del 09/12/2026 para Sala de rayos X 1 (Abierta).", r.mensaje());
        assertEquals(1, servicio.idRecurso);
        assertEquals(DIA_9, servicio.desde);
    }

    @Test
    @DisplayName("CP-CU14-111: Consultar un día sin agenda: AGENDA_NO_ENCONTRADA (FA-06)")
    void cp111BuscarSinAgenda() {
        servicio.fallarCon(CodigoError.AGENDA_NO_ENCONTRADA, null);

        assertErrorServidor(gestor.buscar(R1, "10/12/2026"),
                "No existe ninguna agenda para ese recurso y ese día.", List.of());
    }

    @Test
    @DisplayName("CP-CU14-112: Consultar sin recurso ni fecha: faltan los dos")
    void cp112BuscarSinDatos() {
        assertErrorLocal(gestor.buscar(null, ""), falta("Recurso") + " Revisa también los demás campos marcados.",
                List.of(ProtocoloAgendas.CAMPO_RECURSO, ProtocoloAgendas.CAMPO_FECHA));
    }

    @Test
    @DisplayName("CP-CU14-113: Buscar agendas sin fechas: se envían vacías y no hay resultados")
    void cp113BuscarRangoSinFechas() {
        servicio.lista = List.of();

        ResultadoAgendas<List<Agenda>> r = gestor.buscarRango(R1, "", null);

        assertTrue(r.exito());
        assertEquals("No hay ninguna agenda con esos filtros.", r.mensaje());
        assertEquals(1, servicio.idRecurso);
        assertNull(servicio.desde);
        assertNull(servicio.hasta);
    }

    @Test
    @DisplayName("CP-CU14-114: Buscar agendas con desde igual a hasta: 1 agenda")
    void cp114BuscarRangoUnDia() {
        servicio.lista = List.of(abierta());

        ResultadoAgendas<List<Agenda>> r = gestor.buscarRango(R1, "09/12/2026", "09/12/2026");

        assertEquals("Se ha encontrado 1 agenda.", r.mensaje());
        assertEquals(DIA_9, servicio.desde);
        assertEquals(DIA_9, servicio.hasta);
    }

    @Test
    @DisplayName("CP-CU14-115: Buscar agendas con varios resultados")
    void cp115BuscarRangoVarias() {
        servicio.lista = List.of(abierta(), abierta(), abierta());

        assertEquals("Se han encontrado 3 agendas.", gestor.buscarRango(R1, "01/12/2026", "31/12/2026").mensaje());
    }

    @Test
    @DisplayName("CP-CU14-116: Buscar agendas con hasta anterior a desde: hasta no válido")
    void cp116BuscarRangoInvertido() {
        assertErrorLocal(gestor.buscarRango(R1, "10/12/2026", "09/12/2026"),
                "El campo «Hasta» no es válido: debe ser una fecha dd/mm/aaaa que no sea anterior a «Desde».",
                List.of(ProtocoloAgendas.CAMPO_HASTA));
    }

    // ============================================================ cerrar / eliminar

    @Test
    @DisplayName("CP-CU14-117: Cerrar una agenda (6.4)")
    void cp117Cerrar() {
        ResultadoAgendas<Agenda> r = gestor.cerrar(7);

        assertTrue(r.exito());
        assertEquals("Agenda nº 7 cerrada: ya no admite citas ni cambios.", r.mensaje());
        assertEquals(7, servicio.idAgenda);
    }

    @Test
    @DisplayName("CP-CU14-118: Cerrar una agenda ya cerrada: AGENDA_CERRADA")
    void cp118CerrarYaCerrada() {
        servicio.fallarCon(CodigoError.AGENDA_CERRADA, null);

        assertErrorServidor(gestor.cerrar(7), "La agenda está cerrada: no admite cambios ni citas.", List.of());
    }

    @Test
    @DisplayName("CP-CU14-119: Eliminar una agenda (6.4)")
    void cp119Eliminar() {
        ResultadoAgendas<Void> r = gestor.eliminar(7);

        assertTrue(r.exito());
        assertNull(r.valor());
        assertEquals("Agenda nº 7 eliminada.", r.mensaje());
        assertEquals(7, servicio.idAgenda);
    }

    @Test
    @DisplayName("CP-CU14-120: Eliminar una agenda que no existe: AGENDA_NO_ENCONTRADA")
    void cp120EliminarInexistente() {
        servicio.fallarCon(CodigoError.AGENDA_NO_ENCONTRADA, null);

        assertErrorServidor(gestor.eliminar(99), "No existe ninguna agenda para ese recurso y ese día.", List.of());
    }

    // ============================================================ anadirFranja

    @Test
    @DisplayName("CP-CU14-121: Añadir una franja sin estado: se envía DISPONIBLE sin motivo (6.3)")
    void cp121AnadirFranja() {
        ResultadoAgendas<Agenda> r = gestor.anadirFranja(7, entradaFranja("08:00", "10:00", null, null));

        assertTrue(r.exito());
        assertEquals("Franja añadida a la agenda del 09/12/2026.", r.mensaje());
        assertEquals(7, servicio.idAgenda);
        assertEquals(new DatosFranja(hora(8, 0), hora(10, 0), EstadoFranja.DISPONIBLE, ""), servicio.datosFranja);
    }

    @Test
    @DisplayName("CP-CU14-122: Añadir una franja BLOQUEADA: el motivo se envía sin espacios")
    void cp122AnadirBloqueada() {
        gestor.anadirFranja(7, entradaFranja("10:00", "11:00", EstadoFranja.BLOQUEADA, "  Reunión  "));

        assertEquals(new DatosFranja(hora(10, 0), hora(11, 0), EstadoFranja.BLOQUEADA, "Reunión"),
                servicio.datosFranja);
    }

    @Test
    @DisplayName("CP-CU14-123: Añadir una franja BLOQUEADA con motivo de 255 caracteres")
    void cp123AnadirMotivo255() {
        ResultadoAgendas<Agenda> r = gestor.anadirFranja(7,
                entradaFranja("10:00", "11:00", EstadoFranja.BLOQUEADA, texto(255)));

        assertTrue(r.exito());
        assertEquals(texto(255), servicio.datosFranja.motivoBloqueo());
    }

    @Test
    @DisplayName("CP-CU14-124: Añadir una franja DISPONIBLE con motivo: el motivo no se envía")
    void cp124AnadirDisponibleConMotivo() {
        gestor.anadirFranja(7, entradaFranja("08:00", "10:00", EstadoFranja.DISPONIBLE, "x"));

        assertEquals("", servicio.datosFranja.motivoBloqueo());
    }

    @Test
    @DisplayName("CP-CU14-125: Añadir una franja sin inicio: falta «Inicio»")
    void cp125AnadirSinInicio() {
        assertErrorLocal(gestor.anadirFranja(7, entradaFranja("", "10:00", null, null)),
                falta("Inicio"), List.of(ProtocoloAgendas.CAMPO_INICIO));
    }

    @Test
    @DisplayName("CP-CU14-126: Añadir una franja con fin 10.00: fin no válido")
    void cp126AnadirFinFormato() {
        assertErrorLocal(gestor.anadirFranja(7, entradaFranja("08:00", "10.00", null, null)),
                "El campo «Fin» no es válido: debe ser una hora hh:mm, por ejemplo 09:30.",
                List.of(ProtocoloAgendas.CAMPO_FIN));
    }

    @Test
    @DisplayName("CP-CU14-127: Añadir una franja con inicio igual al fin: inicio no válido")
    void cp127AnadirInicioIgualFin() {
        assertErrorLocal(gestor.anadirFranja(7, entradaFranja("09:00", "09:00", null, null)),
                "El campo «Inicio» no es válido: debe ser una hora hh:mm, por ejemplo 09:30.",
                List.of(ProtocoloAgendas.CAMPO_INICIO));
    }

    @Test
    @DisplayName("CP-CU14-128: Añadir una franja BLOQUEADA sin motivo: falta «Motivo de bloqueo»")
    void cp128AnadirBloqueadaSinMotivo() {
        assertErrorLocal(gestor.anadirFranja(7, entradaFranja("10:00", "11:00", EstadoFranja.BLOQUEADA, null)),
                falta("Motivo de bloqueo"), List.of(ProtocoloAgendas.CAMPO_MOTIVO));
    }

    @Test
    @DisplayName("CP-CU14-129: Añadir una franja BLOQUEADA con motivo de 256 caracteres: motivo no válido")
    void cp129AnadirMotivo256() {
        assertErrorLocal(gestor.anadirFranja(7,
                        entradaFranja("10:00", "11:00", EstadoFranja.BLOQUEADA, texto(256))),
                "El campo «Motivo de bloqueo» no es válido: debe ser un texto de hasta 255 caracteres.",
                List.of(ProtocoloAgendas.CAMPO_MOTIVO));
    }

    @Test
    @DisplayName("CP-CU14-130: El servidor responde FRANJA_SOLAPADA: se marcan inicio y fin (FA-05)")
    void cp130AnadirSolapada() {
        servicio.fallarCon(CodigoError.FRANJA_SOLAPADA, null);

        assertErrorServidor(gestor.anadirFranja(7, entradaFranja("09:30", "10:30", null, null)),
                "La franja se solapa con otra de la misma agenda.",
                List.of(ProtocoloAgendas.CAMPO_INICIO, ProtocoloAgendas.CAMPO_FIN));
    }

    @Test
    @DisplayName("CP-CU14-131: El servidor responde AGENDA_CERRADA al añadir una franja")
    void cp131AnadirAgendaCerrada() {
        servicio.fallarCon(CodigoError.AGENDA_CERRADA, null);

        assertErrorServidor(gestor.anadirFranja(7, entradaFranja("08:00", "10:00", null, null)),
                "La agenda está cerrada: no admite cambios ni citas.", List.of());
    }

    // ============================================================ modificarFranja

    @Test
    @DisplayName("CP-CU14-132: Modificar una franja: se envían la agenda, la franja y los datos (6.3)")
    void cp132Modificar() {
        ResultadoAgendas<Agenda> r = gestor.modificarFranja(7, 3, entradaFranja("11:00", "12:00", null, null));

        assertTrue(r.exito());
        assertEquals("Franja modificada en la agenda del 09/12/2026.", r.mensaje());
        assertEquals(7, servicio.idAgenda);
        assertEquals(3, servicio.idFranja);
        assertEquals(new DatosFranja(hora(11, 0), hora(12, 0), EstadoFranja.DISPONIBLE, ""), servicio.datosFranja);
    }

    @Test
    @DisplayName("CP-CU14-133: Modificar una franja con inicio posterior al fin: inicio no válido")
    void cp133ModificarInicioPosterior() {
        assertErrorLocal(gestor.modificarFranja(7, 3, entradaFranja("11:00", "10:00", null, null)),
                "El campo «Inicio» no es válido: debe ser una hora hh:mm, por ejemplo 09:30.",
                List.of(ProtocoloAgendas.CAMPO_INICIO));
    }

    @Test
    @DisplayName("CP-CU14-134: El servidor responde FRANJA_NO_ENCONTRADA al modificar")
    void cp134ModificarFranjaInexistente() {
        servicio.fallarCon(CodigoError.FRANJA_NO_ENCONTRADA, null);

        assertErrorServidor(gestor.modificarFranja(7, 99, entradaFranja("11:00", "12:00", null, null)),
                "No existe esa franja en la agenda.", List.of());
    }

    // ============================================================ bloquearFranja / desbloquearFranja

    @Test
    @DisplayName("CP-CU14-135: Bloquear una franja: el motivo se envía sin espacios (CA-07)")
    void cp135Bloquear() {
        ResultadoAgendas<Agenda> r = gestor.bloquearFranja(7, 3, "  Avería ");

        assertTrue(r.exito());
        assertEquals("Franja bloqueada.", r.mensaje());
        assertEquals(7, servicio.idAgenda);
        assertEquals(3, servicio.idFranja);
        assertEquals("Avería", servicio.motivo);
    }

    @Test
    @DisplayName("CP-CU14-136: Bloquear una franja con motivo de 255 caracteres")
    void cp136BloquearMotivo255() {
        assertTrue(gestor.bloquearFranja(7, 3, texto(255)).exito());
        assertEquals(texto(255), servicio.motivo);
    }

    @Test
    @DisplayName("CP-CU14-137: Bloquear una franja con motivo en blanco: falta «Motivo de bloqueo»")
    void cp137BloquearMotivoBlanco() {
        assertErrorLocal(gestor.bloquearFranja(7, 3, "   "), falta("Motivo de bloqueo"),
                List.of(ProtocoloAgendas.CAMPO_MOTIVO));
    }

    @Test
    @DisplayName("CP-CU14-138: Bloquear una franja sin motivo: falta «Motivo de bloqueo»")
    void cp138BloquearSinMotivo() {
        assertErrorLocal(gestor.bloquearFranja(7, 3, null), falta("Motivo de bloqueo"),
                List.of(ProtocoloAgendas.CAMPO_MOTIVO));
    }

    @Test
    @DisplayName("CP-CU14-139: Bloquear una franja con motivo de 256 caracteres: motivo no válido")
    void cp139BloquearMotivo256() {
        assertErrorLocal(gestor.bloquearFranja(7, 3, texto(256)),
                "El campo «Motivo de bloqueo» no es válido: debe ser un texto de hasta 255 caracteres.",
                List.of(ProtocoloAgendas.CAMPO_MOTIVO));
    }

    @Test
    @DisplayName("CP-CU14-140: Desbloquear una franja (CA-08)")
    void cp140Desbloquear() {
        ResultadoAgendas<Agenda> r = gestor.desbloquearFranja(7, 3);

        assertTrue(r.exito());
        assertEquals("Franja desbloqueada.", r.mensaje());
        assertEquals(7, servicio.idAgenda);
        assertEquals(3, servicio.idFranja);
    }

    @Test
    @DisplayName("CP-CU14-141: El servidor responde FRANJA_NO_ENCONTRADA al desbloquear")
    void cp141DesbloquearFranjaInexistente() {
        servicio.fallarCon(CodigoError.FRANJA_NO_ENCONTRADA, null);

        assertErrorServidor(gestor.desbloquearFranja(7, 99), "No existe esa franja en la agenda.", List.of());
    }

    // ============================================================ consultarDisponibilidad (6.5)

    @Test
    @DisplayName("CP-CU14-142: Disponibilidad sin franjas disponibles: lo indica (FA-07)")
    void cp142DisponibilidadSinFranjas() {
        servicio.lista = List.of(abierta());

        ResultadoAgendas<List<Agenda>> r = gestor.consultarDisponibilidad(R1, "09/12/2026", "09/12/2026");

        assertTrue(r.exito());
        assertEquals("No hay ninguna franja disponible para citar en ese rango.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU14-143: Disponibilidad con una franja")
    void cp143DisponibilidadUnaFranja() {
        servicio.lista = List.of(agenda(EstadoAgenda.ABIERTA, List.of(franja(1))));

        assertEquals("Hay 1 franja disponible para citar.",
                gestor.consultarDisponibilidad(R1, "09/12/2026", "09/12/2026").mensaje());
    }

    @Test
    @DisplayName("CP-CU14-144: Disponibilidad de dos agendas con 2 y 3 franjas: cuenta las 5 (CA-09, CA-10)")
    void cp144DisponibilidadVariasAgendas() {
        servicio.lista = List.of(agenda(EstadoAgenda.ABIERTA, List.of(franja(1), franja(2))),
                agenda(EstadoAgenda.ABIERTA, List.of(franja(3), franja(4), franja(5))));

        ResultadoAgendas<List<Agenda>> r = gestor.consultarDisponibilidad(R1, "01/12/2026", "31/12/2026");

        assertEquals("Hay 5 franjas disponibles para citar.", r.mensaje());
        assertEquals(1, servicio.idRecurso);
        assertEquals(LocalDate.of(2026, 12, 1), servicio.desde);
        assertEquals(LocalDate.of(2026, 12, 31), servicio.hasta);
    }

    @Test
    @DisplayName("CP-CU14-145: Disponibilidad sin recurso: falta «Recurso»")
    void cp145DisponibilidadSinRecurso() {
        assertErrorLocal(gestor.consultarDisponibilidad(null, "01/12/2026", "31/12/2026"),
                falta("Recurso"), List.of(ProtocoloAgendas.CAMPO_RECURSO));
    }

    @Test
    @DisplayName("CP-CU14-146: Disponibilidad con desde 32/12/2026: desde no válido")
    void cp146DisponibilidadDesdeFormato() {
        assertErrorLocal(gestor.consultarDisponibilidad(R1, "32/12/2026", "31/12/2026"),
                "El campo «Desde» no es válido: debe ser una fecha dd/mm/aaaa no anterior a hoy.",
                List.of(ProtocoloAgendas.CAMPO_DESDE));
    }

    @Test
    @DisplayName("CP-CU14-147: Disponibilidad con hasta anterior a desde: hasta no válido")
    void cp147DisponibilidadRangoInvertido() {
        assertErrorLocal(gestor.consultarDisponibilidad(R1, "10/12/2026", "09/12/2026"),
                "El campo «Hasta» no es válido: debe ser una fecha dd/mm/aaaa que no sea anterior a «Desde».",
                List.of(ProtocoloAgendas.CAMPO_HASTA));
    }

    @Test
    @DisplayName("CP-CU14-148: Sin conexión con el servidor al consultar la disponibilidad (FA-08)")
    void cp148DisponibilidadSinConexion() {
        servicio.fallarCon(CodigoError.SIN_CONEXION, null);

        assertErrorServidor(gestor.consultarDisponibilidad(R1, "01/12/2026", "31/12/2026"),
                "No hay conexión con el servidor. Comprueba que está en marcha e inténtalo de nuevo.", List.of());
    }

    // ============================================================ recursos y estado de la agenda

    @Test
    @DisplayName("CP-CU14-149: Cargar los recursos: quedan guardados en el gestor")
    void cp149CargarRecursos() {
        servicio.recursos = List.of(R1, R2);

        ResultadoAgendas<List<Recurso>> r = gestor.cargarRecursos();

        assertTrue(r.exito());
        assertEquals("Recursos cargados.", r.mensaje());
        assertEquals(List.of(R1, R2), gestor.recursos());
    }

    @Test
    @DisplayName("CP-CU14-150: Cargar los recursos cuando no hay ninguno")
    void cp150CargarRecursosVacio() {
        servicio.recursos = List.of();

        assertEquals("No hay recursos disponibles.", gestor.cargarRecursos().mensaje());
        assertTrue(gestor.recursos().isEmpty());
    }

    @Test
    @DisplayName("CP-CU14-151: Una agenda ABIERTA se puede administrar")
    void cp151PuedeAdministrarAbierta() {
        assertTrue(gestor.puedeAdministrar(abierta()));
    }

    @Test
    @DisplayName("CP-CU14-152: Una agenda CERRADA no se puede administrar")
    void cp152PuedeAdministrarCerrada() {
        assertFalse(gestor.puedeAdministrar(agenda(EstadoAgenda.CERRADA, List.of())));
    }

    @Test
    @DisplayName("CP-CU14-153: Sin agenda no se puede administrar")
    void cp153PuedeAdministrarNula() {
        assertFalse(gestor.puedeAdministrar(null));
    }

    @Test
    @DisplayName("CP-CU14-154: Nombre de un recurso que no está en el catálogo")
    void cp154NombreRecursoDesconocido() {
        assertEquals("Recurso nº 9", gestor.nombreRecurso(9));
    }

    // ------------------------------------------------------------------ doble de prueba

    /**
     * Servicio de agendas falso: cuenta las llamadas, guarda lo último que recibe y devuelve datos
     * fijos o lanza el error indicado con {@link #fallarCon}.
     */
    private static final class ServicioFalso implements ServicioAgendas {

        int llamadas;
        CodigoError codigoError;
        String detalleError;

        List<Recurso> recursos = List.of();
        List<Agenda> lista = List.of();

        DatosAgenda datosAgenda;
        DatosFranja datosFranja;
        Integer idRecurso;
        LocalDate desde;
        LocalDate hasta;
        long idAgenda;
        long idFranja;
        String motivo;

        void fallarCon(CodigoError codigo, String detalle) {
            codigoError = codigo;
            detalleError = detalle;
        }

        private void llamada() {
            llamadas++;
            if (codigoError != null) {
                throw new ExcepcionServicioAgendas(codigoError, detalleError);
            }
        }

        @Override
        public List<Recurso> listarRecursos() {
            llamada();
            return recursos;
        }

        @Override
        public Agenda buscar(Integer idRecurso, LocalDate fecha) {
            llamada();
            this.idRecurso = idRecurso;
            this.desde = fecha;
            return new Agenda(7, idRecurso, fecha, hora(8, 0), hora(20, 0), EstadoAgenda.ABIERTA, "", List.of());
        }

        @Override
        public List<Agenda> buscarRango(Integer idRecurso, LocalDate desde, LocalDate hasta) {
            llamada();
            this.idRecurso = idRecurso;
            this.desde = desde;
            this.hasta = hasta;
            return lista;
        }

        @Override
        public Agenda crear(DatosAgenda datos) {
            llamada();
            datosAgenda = datos;
            return new Agenda(7, datos.idRecurso(), datos.fecha(), datos.apertura(), datos.cierre(),
                    EstadoAgenda.ABIERTA, datos.observaciones(), List.of());
        }

        @Override
        public Agenda cerrar(long id) {
            llamada();
            idAgenda = id;
            return agenda(EstadoAgenda.CERRADA, List.of());
        }

        @Override
        public void eliminar(long id) {
            llamada();
            idAgenda = id;
        }

        @Override
        public Agenda anadirFranja(long idAgenda, DatosFranja datos) {
            llamada();
            this.idAgenda = idAgenda;
            datosFranja = datos;
            return abierta();
        }

        @Override
        public Agenda modificarFranja(long idAgenda, long idFranja, DatosFranja datos) {
            llamada();
            this.idAgenda = idAgenda;
            this.idFranja = idFranja;
            datosFranja = datos;
            return abierta();
        }

        @Override
        public Agenda bloquearFranja(long idAgenda, long idFranja, String motivo) {
            llamada();
            this.idAgenda = idAgenda;
            this.idFranja = idFranja;
            this.motivo = motivo;
            return abierta();
        }

        @Override
        public Agenda desbloquearFranja(long idAgenda, long idFranja) {
            llamada();
            this.idAgenda = idAgenda;
            this.idFranja = idFranja;
            return abierta();
        }

        @Override
        public List<Agenda> consultarDisponibilidad(Integer idRecurso, LocalDate desde, LocalDate hasta) {
            llamada();
            this.idRecurso = idRecurso;
            this.desde = desde;
            this.hasta = hasta;
            return lista;
        }
    }
}

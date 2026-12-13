package es.uclm.esi.iso2.servidor.seguimientos;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.DatosCita;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoDTO;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoRevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.RevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.SeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConsultaSeguimientos;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Pruebas cruzadas del CU05 en el servicio del servidor (DEC-052), diseñadas con la skill
 * {@code pruebas-cu}: clases de equivalencia, valores límite y combinación Each Use con aislamiento
 * de inválidas.
 *
 * <p>Casos {@code CP-CU05-101} a {@code CP-CU05-130} (el autor usa {@code CP-CU05-01} a
 * {@code CP-CU05-30} en sus pruebas). Los colaboradores de CU07, CU12, CU13 y el DAO se sustituyen
 * por dobles hechos a mano que anotan las llamadas que reciben. El momento actual está fijado en el
 * domingo 2026-12-13.</p>
 */
class ConsultaSeguimientosServicePruebasCU05Test {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-13T10:00:00Z"), ZoneOffset.UTC);

    private static final String DNI = "12345678Z";
    private static final String NIE = "X1234567L";
    private static final String DE_BAJA = "87654321X";
    private static final String NO_EXISTE = "11111111H";

    private List<String> llamadas;
    private SeguimientosFalsos seguimientos;
    private DaoFalso dao;
    private ConsultaSeguimientosService servicio;

    @BeforeEach
    void setUp() {
        llamadas = new ArrayList<>();
        seguimientos = new SeguimientosFalsos(llamadas);
        dao = new DaoFalso();
        servicio = new ConsultaSeguimientosService(seguimientos, new PacientesFalsos(llamadas),
                new CitasFalsas(llamadas), dao, HOY);
    }

    @AfterEach
    void tearDown() {
        servicio = null;
        dao = null;
        seguimientos = null;
        llamadas = null;
    }

    // ------------------------------------------------------------------ datos de prueba

    private static LocalDate dic(int dia) {
        return LocalDate.of(2026, 12, dia);
    }

    /** Seguimiento de 6 meses del tipo 1 con la fecha de próxima revisión de CU07 indicada. */
    private static PrescripcionSeguimiento seguimiento(long id, String dni, EstadoSeguimiento estado,
            LocalDate proxima, LocalDateTime finalizacion, String motivo) {
        return new PrescripcionSeguimiento(id, dni, "medico1", 1, "Control", "Lesión", Prioridad.PREFERENTE, 6,
                UnidadPeriodicidad.MESES, LocalDate.of(2026, 1, 1), proxima, null, null, 2,
                LocalDateTime.of(2026, 1, 1, 10, 0), estado, motivo, finalizacion);
    }

    private static PrescripcionSeguimiento activo(long id, LocalDate proxima) {
        return seguimiento(id, DNI, EstadoSeguimiento.ACTIVO, proxima, null, null);
    }

    private static PrescripcionSeguimiento finalizado(long id, LocalDateTime finalizacion) {
        return seguimiento(id, DNI, EstadoSeguimiento.FINALIZADO, dic(31), finalizacion, "Alta médica");
    }

    private static Cita cita(long id, LocalDateTime inicio, int idRecurso, EstadoCita estado) {
        return new Cita(id, DNI, 1, idRecurso, inicio, 30, estado, "");
    }

    private static RevisionSeguimiento revision(int ciclo, LocalDate fecha, EstadoSolicitud estado, Cita cita) {
        return new RevisionSeguimiento(new CicloSeguimiento(1, ciclo, fecha, 10L + ciclo,
                LocalDateTime.of(2026, 1, 1, 10, 0)), estado, cita, "");
    }

    /** Guarda en el DAO falso los datos de un seguimiento con última realización el 15/06/2026. */
    private void datos(long id, RevisionSeguimiento... revisiones) {
        dao.datos.put(id, new DatosConsultaSeguimiento("TAC craneal", LocalDate.of(2026, 6, 15), List.of(revisiones)));
    }

    /** Lista los seguimientos del DNI nominal y devuelve el único que hay. */
    private SeguimientoPaciente unico() {
        List<SeguimientoPaciente> lista = servicio.listar(DNI);
        assertEquals(1, lista.size());
        return lista.get(0);
    }

    private static void assertRechazo(CodigoError codigo, String detalle, Executable operacion) {
        ConsultaSeguimientosException e = assertThrows(ConsultaSeguimientosException.class, operacion);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    // ============================================================ listar: casos válidos

    @Test
    @DisplayName("CP-CU05-101: Listar un seguimiento con la revisión citada: CON_CITA con fecha, hora y recurso (CA-01, CA-02)")
    void cp101ListarConCita() {
        seguimientos.agregar(activo(1, dic(31)));
        datos(1, revision(1, dic(20), EstadoSolicitud.CITADA,
                cita(5, LocalDateTime.of(2026, 12, 20, 9, 0), 2, EstadoCita.PROGRAMADA)));

        SeguimientoPaciente s = unico();

        assertEquals(1, s.id());
        assertEquals("TAC craneal", s.tipoPrueba());
        assertEquals(dic(20), s.fechaProximaRevisionMostrada());
        assertEquals(LocalDate.of(2026, 6, 15), s.fechaUltimaRealizacion());
        assertEquals(EstadoRevisionSeguimiento.CON_CITA, s.estadoRevision());
        assertEquals(5, s.citaProximaRevision().idCita());
        assertEquals(LocalDateTime.of(2026, 12, 20, 9, 0), s.citaProximaRevision().inicio());
        assertEquals(2, s.citaProximaRevision().idRecurso());
        assertEquals("Ecógrafo 1", s.citaProximaRevision().recurso());
    }

    @Test
    @DisplayName("CP-CU05-102: Listar con un NIE válido devuelve los seguimientos de ese paciente")
    void cp102ListarNie() {
        seguimientos.agregar(seguimiento(2, NIE, EstadoSeguimiento.ACTIVO, dic(31), null, null));

        List<SeguimientoPaciente> lista = servicio.listar(NIE);

        assertEquals(1, lista.size());
        assertEquals(2, lista.get(0).id());
    }

    @Test
    @DisplayName("CP-CU05-103: El DNI con espacios y en minúsculas se normaliza antes de consultar CU12 y CU07")
    void cp103ListarDniNormalizado() {
        seguimientos.agregar(activo(1, dic(31)));

        assertEquals(1, servicio.listar(" 12345678z ").size());
        assertTrue(llamadas.contains("comprobar:" + DNI));
        assertTrue(llamadas.contains("listarSeguimientosPaciente:" + DNI));
    }

    @Test
    @DisplayName("CP-CU05-104: Paciente sin seguimientos: lista vacía y sin error (FA-04, RN-10, CA-05)")
    void cp104ListarSinSeguimientos() {
        assertTrue(servicio.listar(DNI).isEmpty());
    }

    @Test
    @DisplayName("CP-CU05-105: Revisión vencida y sin cita: PENDIENTE_DE_CITA (RN-06, CA-06)")
    void cp105PendienteVencida() {
        seguimientos.agregar(activo(1, dic(31)));
        datos(1, revision(1, dic(12), EstadoSolicitud.PENDIENTE_DE_CITAR, null));

        SeguimientoPaciente s = unico();

        assertEquals(EstadoRevisionSeguimiento.PENDIENTE_DE_CITA, s.estadoRevision());
        assertNull(s.citaProximaRevision());
    }

    @Test
    @DisplayName("CP-CU05-106: Revisión prevista para hoy y sin cita: PENDIENTE_DE_CITA (RN-06, «igual o anterior»)")
    void cp106PendienteHoy() {
        seguimientos.agregar(activo(1, dic(31)));
        datos(1, revision(1, dic(13), EstadoSolicitud.PENDIENTE_DE_CITAR, null));

        assertEquals(EstadoRevisionSeguimiento.PENDIENTE_DE_CITA, unico().estadoRevision());
    }

    @Test
    @DisplayName("CP-CU05-107: Revisión prevista para mañana y sin cita: SIN_CITA, no vencida (FA-07)")
    void cp107SinCitaManana() {
        seguimientos.agregar(activo(1, dic(31)));
        datos(1, revision(1, dic(14), EstadoSolicitud.PENDIENTE_DE_CITAR, null));

        SeguimientoPaciente s = unico();

        assertEquals(EstadoRevisionSeguimiento.SIN_CITA, s.estadoRevision());
        assertEquals(dic(14), s.fechaProximaRevisionMostrada());
        assertNull(s.citaProximaRevision());
    }

    @Test
    @DisplayName("CP-CU05-108: Revisión vencida con la cita CANCELADA: cuenta como sin cita, PENDIENTE_DE_CITA")
    void cp108CitaCancelada() {
        seguimientos.agregar(activo(1, dic(31)));
        datos(1, revision(1, dic(10), EstadoSolicitud.PENDIENTE_DE_CITAR,
                cita(5, LocalDateTime.of(2026, 12, 10, 9, 0), 2, EstadoCita.CANCELADA)));

        SeguimientoPaciente s = unico();

        assertEquals(EstadoRevisionSeguimiento.PENDIENTE_DE_CITA, s.estadoRevision());
        assertNull(s.citaProximaRevision());
    }

    @Test
    @DisplayName("CP-CU05-109: Seguimiento ACTIVO sin ciclos: NO_GENERADA con la próxima revisión de CU07 (DEC-145)")
    void cp109SinCiclos() {
        seguimientos.agregar(activo(1, LocalDate.of(2027, 2, 1)));
        datos(1);

        SeguimientoPaciente s = unico();

        assertEquals(EstadoRevisionSeguimiento.NO_GENERADA, s.estadoRevision());
        assertEquals(LocalDate.of(2027, 2, 1), s.fechaProximaRevisionMostrada());
    }

    @Test
    @DisplayName("CP-CU05-110: Seguimiento ACTIVO con todos sus ciclos realizados o cancelados: NO_GENERADA")
    void cp110CiclosCerrados() {
        seguimientos.agregar(activo(1, LocalDate.of(2027, 2, 1)));
        datos(1, revision(1, dic(1), EstadoSolicitud.REALIZADA, null),
                revision(2, dic(5), EstadoSolicitud.CANCELADA, null));

        SeguimientoPaciente s = unico();

        assertEquals(EstadoRevisionSeguimiento.NO_GENERADA, s.estadoRevision());
        assertEquals(LocalDate.of(2027, 2, 1), s.fechaProximaRevisionMostrada());
    }

    @Test
    @DisplayName("CP-CU05-111: Ciclo 1 realizado y ciclo 2 pendiente: la revisión vigente es la del ciclo 2")
    void cp111VigenteCicloMayor() {
        seguimientos.agregar(activo(1, LocalDate.of(2027, 6, 20)));
        datos(1, revision(1, dic(1), EstadoSolicitud.REALIZADA, null),
                revision(2, dic(20), EstadoSolicitud.PENDIENTE_DE_CITAR, null));

        SeguimientoPaciente s = unico();

        assertEquals(dic(20), s.fechaProximaRevisionMostrada());
        assertEquals(EstadoRevisionSeguimiento.SIN_CITA, s.estadoRevision());
    }

    @Test
    @DisplayName("CP-CU05-112: Ciclo 1 pendiente y ciclo 2 cancelado: la revisión vigente es la del ciclo 1")
    void cp112VigenteSaltaCancelado() {
        seguimientos.agregar(activo(1, LocalDate.of(2027, 6, 1)));
        datos(1, revision(1, dic(1), EstadoSolicitud.PENDIENTE_DE_CITAR, null),
                revision(2, dic(20), EstadoSolicitud.CANCELADA, null));

        SeguimientoPaciente s = unico();

        assertEquals(dic(1), s.fechaProximaRevisionMostrada());
        assertEquals(EstadoRevisionSeguimiento.PENDIENTE_DE_CITA, s.estadoRevision());
    }

    @Test
    @DisplayName("CP-CU05-113: Seguimiento FINALIZADO con un ciclo vencido sin cita: FINALIZADO, no pendiente (RN-07, FA-09, CA-04)")
    void cp113Finalizado() {
        seguimientos.agregar(finalizado(1, LocalDateTime.of(2026, 12, 1, 9, 0)));
        datos(1, revision(1, dic(5), EstadoSolicitud.PENDIENTE_DE_CITAR, null));

        assertEquals(EstadoRevisionSeguimiento.FINALIZADO, unico().estadoRevision());
    }

    @Test
    @DisplayName("CP-CU05-114: Orden: ACTIVO por próxima revisión y después FINALIZADO por finalización más reciente (RN-04)")
    void cp114Orden() {
        seguimientos.agregar(activo(1, dic(20)));
        seguimientos.agregar(finalizado(3, LocalDateTime.of(2026, 11, 1, 9, 0)));
        seguimientos.agregar(activo(2, dic(15)));
        seguimientos.agregar(finalizado(4, LocalDateTime.of(2026, 12, 1, 9, 0)));

        List<SeguimientoPaciente> lista = servicio.listar(DNI);

        List<Long> ids = new ArrayList<>();
        for (SeguimientoPaciente s : lista) {
            ids.add(s.id());
        }
        assertEquals(List.of(2L, 1L, 4L, 3L), ids);
    }

    @Test
    @DisplayName("CP-CU05-115: Cita en un recurso que no está en el catálogo: CON_CITA con el nombre del recurso vacío")
    void cp115RecursoDesconocido() {
        seguimientos.agregar(activo(1, dic(31)));
        datos(1, revision(1, dic(20), EstadoSolicitud.CITADA,
                cita(5, LocalDateTime.of(2026, 12, 20, 9, 0), 9, EstadoCita.PROGRAMADA)));

        SeguimientoPaciente s = unico();

        assertEquals(EstadoRevisionSeguimiento.CON_CITA, s.estadoRevision());
        assertEquals(9, s.citaProximaRevision().idRecurso());
        assertEquals("", s.citaProximaRevision().recurso());
    }

    @Test
    @DisplayName("CP-CU05-116: Sin ninguna realización: la última realización queda vacía (RN-08)")
    void cp116SinUltimaRealizacion() {
        seguimientos.agregar(activo(1, dic(31)));

        assertNull(unico().fechaUltimaRealizacion());
    }

    @Test
    @DisplayName("CP-CU05-117: Listar y consultar el detalle no llaman a ninguna operación que modifique datos (RN-03, CA-08)")
    void cp117SoloLectura() {
        seguimientos.agregar(activo(1, dic(31)));
        datos(1, revision(1, dic(20), EstadoSolicitud.PENDIENTE_DE_CITAR, null));

        servicio.listar(DNI);
        servicio.obtener(DNI, 1);

        for (String llamada : llamadas) {
            assertTrue(llamada.startsWith("comprobar:") || llamada.startsWith("listarSeguimientosPaciente:")
                    || llamada.equals("listarRecursos"), "Llamada no esperada: " + llamada);
        }
        assertFalse(llamadas.isEmpty());
    }

    // ============================================================ obtener: casos válidos

    @Test
    @DisplayName("CP-CU05-118: Detalle de un seguimiento propio (id 1): datos y revisiones con el nombre del recurso (6.2)")
    void cp118Detalle() {
        seguimientos.agregar(activo(1, dic(31)));
        datos(1, revision(1, dic(1), EstadoSolicitud.REALIZADA, null),
                revision(2, dic(20), EstadoSolicitud.CITADA,
                        cita(5, LocalDateTime.of(2026, 12, 20, 9, 0), 2, EstadoCita.PROGRAMADA)));

        DetalleSeguimientoPaciente d = servicio.obtener(DNI, 1);

        assertEquals(1, d.seguimiento().id());
        assertEquals(EstadoRevisionSeguimiento.CON_CITA, d.seguimiento().estadoRevision());
        assertEquals(2, d.revisiones().size());
        assertEquals("", d.revisiones().get(0).recurso());
        assertEquals("Ecógrafo 1", d.revisiones().get(1).recurso());
    }

    @Test
    @DisplayName("CP-CU05-119: Detalle de un seguimiento FINALIZADO: estado, motivo y fecha de finalización (6.4)")
    void cp119DetalleFinalizado() {
        seguimientos.agregar(finalizado(1, LocalDateTime.of(2026, 12, 1, 9, 0)));

        DetalleSeguimientoPaciente d = servicio.obtener(DNI, 1);

        assertEquals(EstadoRevisionSeguimiento.FINALIZADO, d.seguimiento().estadoRevision());
        assertEquals("Alta médica", d.seguimiento().prescripcion().motivoFinalizacion());
        assertEquals(LocalDateTime.of(2026, 12, 1, 9, 0), d.seguimiento().prescripcion().fechaFinalizacion());
    }

    // ============================================================ casos inválidos

    @Test
    @DisplayName("CP-CU05-120: Listar sin DNI: falta el campo dni y no se consulta CU12 (FA-01)")
    void cp120DniNulo() {
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloConsultaSeguimientos.CAMPO_DNI,
                () -> servicio.listar(null));
        assertTrue(llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU05-121: Listar con el DNI en blanco: falta el campo dni")
    void cp121DniBlanco() {
        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloConsultaSeguimientos.CAMPO_DNI,
                () -> servicio.listar("   "));
    }

    @Test
    @DisplayName("CP-CU05-122: Listar con la letra de control incorrecta: dni no válido y no se consulta CU12 (CA-07)")
    void cp122DniLetraIncorrecta() {
        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloConsultaSeguimientos.CAMPO_DNI,
                () -> servicio.listar("12345678A"));
        assertTrue(llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU05-123: Listar con un DNI de 7 dígitos: dni no válido")
    void cp123DniCorto() {
        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloConsultaSeguimientos.CAMPO_DNI,
                () -> servicio.listar("1234567Z"));
    }

    @Test
    @DisplayName("CP-CU05-124: Paciente no registrado: PACIENTE_NO_ENCONTRADO y no se consulta CU07 (FA-02)")
    void cp124PacienteNoExiste() {
        assertRechazo(CodigoError.PACIENTE_NO_ENCONTRADO, null, () -> servicio.listar(NO_EXISTE));
        assertFalse(llamadas.contains("listarSeguimientosPaciente:" + NO_EXISTE));
    }

    @Test
    @DisplayName("CP-CU05-125: Paciente de baja: PACIENTE_DE_BAJA y no se consulta CU07 (FA-03)")
    void cp125PacienteDeBaja() {
        assertRechazo(CodigoError.PACIENTE_DE_BAJA, null, () -> servicio.listar(DE_BAJA));
        assertFalse(llamadas.contains("listarSeguimientosPaciente:" + DE_BAJA));
    }

    @Test
    @DisplayName("CP-CU05-126: Detalle con id 0: idSeguimiento no válido")
    void cp126IdCero() {
        seguimientos.agregar(activo(1, dic(31)));

        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloConsultaSeguimientos.CAMPO_ID_SEGUIMIENTO,
                () -> servicio.obtener(DNI, 0));
    }

    @Test
    @DisplayName("CP-CU05-127: Detalle de un seguimiento que no existe: SEGUIMIENTO_NO_ENCONTRADO (FA-05)")
    void cp127SeguimientoInexistente() {
        seguimientos.agregar(activo(1, dic(31)));

        assertRechazo(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, null, () -> servicio.obtener(DNI, 99));
    }

    @Test
    @DisplayName("CP-CU05-128: Detalle de un seguimiento de otro paciente: SEGUIMIENTO_NO_ENCONTRADO (RN-01, CA-03)")
    void cp128SeguimientoAjeno() {
        seguimientos.agregar(activo(1, dic(31)));
        seguimientos.agregar(seguimiento(2, NIE, EstadoSeguimiento.ACTIVO, dic(31), null, null));

        assertRechazo(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, null, () -> servicio.obtener(DNI, 2));
    }

    @Test
    @DisplayName("CP-CU05-129: Detalle pedido por un paciente de baja: PACIENTE_DE_BAJA")
    void cp129DetallePacienteDeBaja() {
        assertRechazo(CodigoError.PACIENTE_DE_BAJA, null, () -> servicio.obtener(DE_BAJA, 1));
    }

    @Test
    @DisplayName("CP-CU05-130: Si falla la base de datos, el error se propaga sin devolver un listado parcial (FA-11)")
    void cp130FalloBaseDatos() {
        seguimientos.agregar(activo(1, dic(31)));
        dao.falla = true;

        assertThrows(ErrorPersistencia.class, () -> servicio.listar(DNI));
    }

    // ------------------------------------------------------------------ dobles de prueba

    /** CU07: devuelve los seguimientos de cada DNI; el resto de operaciones no se deben llamar. */
    private static final class SeguimientosFalsos implements ISeguimientoService {

        private final List<String> llamadas;
        private final Map<String, List<PrescripcionSeguimiento>> porPaciente = new HashMap<>();

        SeguimientosFalsos(List<String> llamadas) {
            this.llamadas = llamadas;
        }

        void agregar(PrescripcionSeguimiento p) {
            porPaciente.computeIfAbsent(p.dniPaciente(), k -> new ArrayList<>()).add(p);
        }

        @Override
        public List<PrescripcionSeguimiento> listarSeguimientosPaciente(String dniPaciente) {
            llamadas.add("listarSeguimientosPaciente:" + dniPaciente);
            return porPaciente.getOrDefault(dniPaciente, List.of());
        }

        @Override
        public PrescripcionSeguimiento prescribirSeguimiento(PrescribirSeguimientoRequestDTO req) {
            llamadas.add("prescribirSeguimiento");
            throw new UnsupportedOperationException();
        }

        @Override
        public List<PrescripcionSeguimiento> buscarSeguimientos(String idMedico, FiltroSeguimientosDTO filtro) {
            llamadas.add("buscarSeguimientos");
            throw new UnsupportedOperationException();
        }

        @Override
        public DetalleSeguimientoDTO obtenerDetalle(String idMedico, long idSeguimiento) {
            llamadas.add("obtenerDetalle");
            throw new UnsupportedOperationException();
        }

        @Override
        public PrescripcionSeguimiento finalizarSeguimiento(FinalizarSeguimientoRequestDTO req) {
            llamadas.add("finalizarSeguimiento");
            throw new UnsupportedOperationException();
        }

        @Override
        public int revisarSeguimientos() {
            llamadas.add("revisarSeguimientos");
            throw new UnsupportedOperationException();
        }
    }

    /** CU12: DNI y NIE activos, un paciente de baja y el resto no registrados. */
    private static final class PacientesFalsos implements IPacienteService {

        private final List<String> llamadas;

        PacientesFalsos(List<String> llamadas) {
            this.llamadas = llamadas;
        }

        @Override
        public EstadoPaciente comprobar(String dni) {
            llamadas.add("comprobar:" + dni);
            if (DNI.equals(dni) || NIE.equals(dni)) {
                return EstadoPaciente.ACTIVO;
            }
            if (DE_BAJA.equals(dni)) {
                return EstadoPaciente.BAJA;
            }
            throw new PacienteException(CodigoError.PACIENTE_NO_ENCONTRADO);
        }

        @Override
        public Paciente alta(Paciente paciente) {
            llamadas.add("alta");
            throw new UnsupportedOperationException();
        }

        @Override
        public Paciente buscar(String dni) {
            llamadas.add("buscar");
            throw new UnsupportedOperationException();
        }

        @Override
        public Paciente modificar(Paciente paciente) {
            llamadas.add("modificar");
            throw new UnsupportedOperationException();
        }

        @Override
        public Paciente baja(String dni) {
            llamadas.add("baja");
            throw new UnsupportedOperationException();
        }
    }

    /** CU13: solo el catálogo de recursos (recurso 2, «Ecógrafo 1»). */
    private static final class CitasFalsas implements ICitaService {

        private final List<String> llamadas;

        CitasFalsas(List<String> llamadas) {
            this.llamadas = llamadas;
        }

        @Override
        public List<Recurso> listarRecursos() {
            llamadas.add("listarRecursos");
            return List.of(new Recurso(2, "Ecógrafo 1"));
        }

        private <T> T noEsperada(String nombre) {
            llamadas.add(nombre);
            throw new UnsupportedOperationException(nombre);
        }

        @Override
        public Cita asignarCita(DatosCita datos) {
            return noEsperada("asignarCita");
        }

        @Override
        public List<Cita> buscarCitas(String dni, LocalDate desde, LocalDate hasta, EstadoCita estado) {
            return noEsperada("buscarCitas");
        }

        @Override
        public Cita reprogramarCita(long id, Integer idRecurso, LocalDateTime inicio, Integer duracionMinutos) {
            return noEsperada("reprogramarCita");
        }

        @Override
        public Cita cancelarCita(long id, String motivo) {
            return noEsperada("cancelarCita");
        }

        @Override
        public List<TipoPrueba> listarTiposPrueba() {
            return noEsperada("listarTiposPrueba");
        }

        @Override
        public Cita obtenerCita(long id) {
            return noEsperada("obtenerCita");
        }

        @Override
        public Cita marcarRealizada(long id) {
            return noEsperada("marcarRealizada");
        }

        @Override
        public Cita marcarCancelada(long id, String motivo) {
            return noEsperada("marcarCancelada");
        }

        @Override
        public int cancelarCitasPendientes(String dni, String motivo) {
            llamadas.add("cancelarCitasPendientes");
            throw new UnsupportedOperationException();
        }
    }

    /** Acceso a datos de CU05: devuelve los datos guardados o falla si se indica. */
    private static final class DaoFalso implements IConsultaSeguimientosDAO {

        private final Map<Long, DatosConsultaSeguimiento> datos = new HashMap<>();
        private boolean falla;

        @Override
        public DatosConsultaSeguimiento datosSeguimiento(long idSeguimiento) {
            if (falla) {
                throw new ErrorPersistencia("Fallo simulado", null);
            }
            return datos.getOrDefault(idSeguimiento, new DatosConsultaSeguimiento("TAC craneal", null, List.of()));
        }

        @Override
        public List<RevisionSeguimiento> listarRevisiones(long idSeguimiento) {
            return datosSeguimiento(idSeguimiento).revisiones();
        }

        @Override
        public Optional<LocalDate> ultimaRealizacion(long idSeguimiento) {
            return Optional.ofNullable(datosSeguimiento(idSeguimiento).ultimaRealizacion());
        }

        @Override
        public String nombreTipoPrueba(int idTipoPrueba) {
            return "TAC craneal";
        }
    }
}

package es.uclm.esi.iso2.servidor.citas;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DatosCita;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitas;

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
import java.util.List;

/**
 * Pruebas cruzadas del CU13 en el servidor (DEC-052), diseñadas con la skill {@code pruebas-cu}:
 * clases de equivalencia, valores límite y combinación Each Use con aislamiento de inválidas.
 *
 * <p>Casos {@code CP-CU13-01} a {@code CP-CU13-64}. Cada test usa una base de datos H2 nueva en
 * memoria con los scripts de MySQL ({@link BaseDatosCitas}) y la comprobación simulada de
 * pacientes de CU12 ({@link PacientesSimulados}). El momento actual está fijado en el miércoles
 * 2026-12-02 a las 10:00.</p>
 */
class CitaServicePruebasCU13Test {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

    private static final String ACTIVO = PacientesSimulados.ACTIVO;
    private static final String OTRO_ACTIVO = PacientesSimulados.OTRO_ACTIVO;

    private CitaDAO dao;
    private ComprobacionPaciente pacientes;
    private CitaService servicio;
    /** DNI que se trata como dado de baja aunque los pacientes simulados digan que está activo (CP-CU13-52). */
    private String dadoDeBaja;

    @BeforeEach
    void setUp() {
        dao = new CitaDAO(BaseDatosCitas.nueva());
        PacientesSimulados simulados = new PacientesSimulados();
        pacientes = dni -> dni.equals(dadoDeBaja) ? EstadoPaciente.BAJA : simulados.comprobar(dni);
        servicio = new CitaService(dao, pacientes, HOY);
    }

    @AfterEach
    void tearDown() {
        servicio = null;
        pacientes = null;
        dao = null;
        dadoDeBaja = null;
    }

    // ------------------------------------------------------------------ datos de prueba

    /** Fecha y hora de diciembre de 2026 (el 2 es miércoles, el 7 lunes, el 11 viernes y el 12 sábado). */
    private static LocalDateTime dic(int dia, int hora, int minuto) {
        return LocalDateTime.of(2026, 12, dia, hora, minuto);
    }

    private static DatosCita datos(String dni, Integer tipo, Integer recurso, LocalDateTime inicio,
            Integer duracion) {
        return new DatosCita(dni, tipo, recurso, inicio, duracion);
    }

    /** Datos nominales: paciente activo, ecografía (30 min) en el ecógrafo, miércoles 09/12 a las 10:00. */
    private static DatosCita nominal() {
        return datos(ACTIVO, 2, 2, dic(9, 10, 0), null);
    }

    /** Asigna la cita A nominal (recurso 2, de 10:00 a 10:30 del 09/12). */
    private Cita citaA() {
        return servicio.asignarCita(nominal());
    }

    private List<Cita> todas() {
        return servicio.buscarCitas(null, null, null, null);
    }

    private static void assertRechazo(CodigoError codigo, String detalle, Executable operacion) {
        CitaException e = assertThrows(CitaException.class, operacion);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    /** Asignar con esos datos se rechaza y no se guarda ninguna cita. */
    private void assertAsignacionRechazada(CodigoError codigo, String detalle, DatosCita datos) {
        assertRechazo(codigo, detalle, () -> servicio.asignarCita(datos));
        assertTrue(todas().isEmpty());
    }

    // ============================================================ asignarCita: casos válidos

    @Test
    @DisplayName("CP-CU13-01: Asignar con datos nominales: queda PROGRAMADA, con la duración del tipo y se encuentra por DNI (CA-01)")
    void cp01AsignarNominal() {
        Cita cita = servicio.asignarCita(nominal());

        assertTrue(cita.id() > 0);
        assertEquals(EstadoCita.PROGRAMADA, cita.estado());
        assertEquals(30, cita.duracionMinutos());
        assertEquals(dic(9, 10, 30), cita.fin());
        assertEquals(List.of(cita), servicio.buscarCitas(ACTIVO, null, null, null));
    }

    @Test
    @DisplayName("CP-CU13-02: Asignar a un NIE con tipo 1, recurso 1, lunes a las 08:00 y duración 1")
    void cp02AsignarLimitesInferiores() {
        Cita cita = servicio.asignarCita(datos(OTRO_ACTIVO, 1, 1, dic(7, 8, 0), 1));

        assertEquals(OTRO_ACTIVO, cita.dniPaciente());
        assertEquals(1, cita.idTipoPrueba());
        assertEquals(1, cita.idRecurso());
        assertEquals(1, cita.duracionMinutos());
        assertEquals(EstadoCita.PROGRAMADA, cita.estado());
    }

    @Test
    @DisplayName("CP-CU13-03: Asignar con DNI en minúsculas y espacios, tipo 5, recurso 5, viernes terminando a las 20:00")
    void cp03AsignarLimitesSuperiores() {
        Cita cita = servicio.asignarCita(datos(" 12345678z ", 5, 5, dic(11, 19, 15), null));

        assertEquals(ACTIVO, cita.dniPaciente());
        assertEquals(45, cita.duracionMinutos());
        assertEquals(dic(11, 20, 0), cita.fin());
        assertEquals(1, servicio.buscarCitas(ACTIVO, null, null, null).size());
    }

    @Test
    @DisplayName("CP-CU13-04: Asignar hoy un minuto después de ahora (10:01) con duración explícita de 15")
    void cp04AsignarUnMinutoDespuesDeAhora() {
        Cita cita = servicio.asignarCita(datos(ACTIVO, 1, 3, dic(2, 10, 1), 15));

        assertEquals(dic(2, 10, 1), cita.inicio());
        assertEquals(15, cita.duracionMinutos());
        assertEquals(EstadoCita.PROGRAMADA, cita.estado());
    }

    // ============================================================ asignarCita: datos no válidos

    @Test
    @DisplayName("CP-CU13-05: Asignar sin DNI se rechaza con CAMPO_OBLIGATORIO (dni)")
    void cp05DniNulo() {
        assertAsignacionRechazada(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitas.CAMPO_DNI,
                datos(null, 2, 2, dic(9, 10, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-06: Asignar con el DNI en blanco se rechaza con CAMPO_OBLIGATORIO (dni)")
    void cp06DniEnBlanco() {
        assertAsignacionRechazada(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitas.CAMPO_DNI,
                datos("   ", 2, 2, dic(9, 10, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-07: Asignar con un DNI de letra incorrecta se rechaza con CAMPO_NO_VALIDO (dni)")
    void cp07DniLetraIncorrecta() {
        assertAsignacionRechazada(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitas.CAMPO_DNI,
                datos("12345678A", 2, 2, dic(9, 10, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-08: Asignar a un paciente que no existe se rechaza con PACIENTE_NO_ENCONTRADO (FA-02, CA-03)")
    void cp08PacienteNoExiste() {
        assertAsignacionRechazada(CodigoError.PACIENTE_NO_ENCONTRADO, null,
                datos(PacientesSimulados.NO_EXISTE, 2, 2, dic(9, 10, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-09: Asignar a un paciente dado de baja se rechaza con PACIENTE_DE_BAJA (RN-01, CA-03)")
    void cp09PacienteDeBaja() {
        assertAsignacionRechazada(CodigoError.PACIENTE_DE_BAJA, ProtocoloCitas.CAMPO_DNI,
                datos(PacientesSimulados.DE_BAJA, 2, 2, dic(9, 10, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-10: Asignar sin tipo de prueba se rechaza con CAMPO_OBLIGATORIO (idTipoPrueba)")
    void cp10TipoNulo() {
        assertAsignacionRechazada(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitas.CAMPO_TIPO_PRUEBA,
                datos(ACTIVO, null, 2, dic(9, 10, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-11: Asignar con el tipo de prueba 0 se rechaza con CAMPO_NO_VALIDO (idTipoPrueba)")
    void cp11TipoCero() {
        assertAsignacionRechazada(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitas.CAMPO_TIPO_PRUEBA,
                datos(ACTIVO, 0, 2, dic(9, 10, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-12: Asignar con el tipo de prueba 6 (fuera del catálogo) se rechaza con CAMPO_NO_VALIDO")
    void cp12TipoSeis() {
        assertAsignacionRechazada(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitas.CAMPO_TIPO_PRUEBA,
                datos(ACTIVO, 6, 2, dic(9, 10, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-13: Asignar sin recurso se rechaza con CAMPO_OBLIGATORIO (idRecurso)")
    void cp13RecursoNulo() {
        assertAsignacionRechazada(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitas.CAMPO_RECURSO,
                datos(ACTIVO, 2, null, dic(9, 10, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-14: Asignar con el recurso 0 se rechaza con CAMPO_NO_VALIDO (idRecurso)")
    void cp14RecursoCero() {
        assertAsignacionRechazada(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitas.CAMPO_RECURSO,
                datos(ACTIVO, 2, 0, dic(9, 10, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-15: Asignar con el recurso 6 (fuera de la lista) se rechaza con CAMPO_NO_VALIDO")
    void cp15RecursoSeis() {
        assertAsignacionRechazada(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitas.CAMPO_RECURSO,
                datos(ACTIVO, 2, 6, dic(9, 10, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-16: Asignar sin fecha y hora se rechaza con CAMPO_OBLIGATORIO (inicio) (FA-01)")
    void cp16InicioNulo() {
        assertAsignacionRechazada(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitas.CAMPO_INICIO,
                datos(ACTIVO, 2, 2, null, null));
    }

    @Test
    @DisplayName("CP-CU13-17: Asignar justo en el momento actual (10:00 de hoy) se rechaza con FECHA_PASADA (RN-02)")
    void cp17InicioIgualAAhora() {
        assertAsignacionRechazada(CodigoError.FECHA_PASADA, ProtocoloCitas.CAMPO_INICIO,
                datos(ACTIVO, 2, 2, dic(2, 10, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-18: Asignar con una fecha de ayer se rechaza con FECHA_PASADA (FA-03, CA-04)")
    void cp18InicioAyer() {
        assertAsignacionRechazada(CodigoError.FECHA_PASADA, ProtocoloCitas.CAMPO_INICIO,
                datos(ACTIVO, 2, 2, dic(1, 10, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-19: Asignar un lunes a las 07:59 se rechaza con FUERA_DE_HORARIO (RN-03)")
    void cp19AntesDeApertura() {
        assertAsignacionRechazada(CodigoError.FUERA_DE_HORARIO, ProtocoloCitas.CAMPO_INICIO,
                datos(ACTIVO, 2, 2, dic(7, 7, 59), null));
    }

    @Test
    @DisplayName("CP-CU13-20: Asignar un viernes a las 19:46 de 15 minutos (termina 20:01) se rechaza con FUERA_DE_HORARIO")
    void cp20TerminaDespuesDelCierre() {
        assertAsignacionRechazada(CodigoError.FUERA_DE_HORARIO, ProtocoloCitas.CAMPO_INICIO,
                datos(ACTIVO, 1, 1, dic(11, 19, 46), 15));
    }

    @Test
    @DisplayName("CP-CU13-21: Asignar un sábado se rechaza con FUERA_DE_HORARIO (RN-03)")
    void cp21Sabado() {
        assertAsignacionRechazada(CodigoError.FUERA_DE_HORARIO, ProtocoloCitas.CAMPO_INICIO,
                datos(ACTIVO, 2, 2, dic(12, 10, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-22: Asignar un domingo se rechaza con FUERA_DE_HORARIO (RN-03)")
    void cp22Domingo() {
        assertAsignacionRechazada(CodigoError.FUERA_DE_HORARIO, ProtocoloCitas.CAMPO_INICIO,
                datos(ACTIVO, 2, 2, dic(13, 10, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-23: Asignar con duración 0 se rechaza con CAMPO_NO_VALIDO (duracion)")
    void cp23DuracionCero() {
        assertAsignacionRechazada(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitas.CAMPO_DURACION,
                datos(ACTIVO, 2, 2, dic(9, 10, 0), 0));
    }

    @Test
    @DisplayName("CP-CU13-24: Asignar con duración -1 se rechaza con CAMPO_NO_VALIDO (duracion)")
    void cp24DuracionNegativa() {
        assertAsignacionRechazada(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitas.CAMPO_DURACION,
                datos(ACTIVO, 2, 2, dic(9, 10, 0), -1));
    }

    // ============================================================ asignarCita: solapes (RN-04 a RN-06)

    @Test
    @DisplayName("CP-CU13-25: Otro paciente en el mismo recurso a las 10:15 se rechaza con SOLAPE_RECURSO e indica la cita (CA-05)")
    void cp25SolapeRecurso() {
        Cita a = citaA();

        assertRechazo(CodigoError.SOLAPE_RECURSO, String.valueOf(a.id()),
                () -> servicio.asignarCita(datos(OTRO_ACTIVO, 2, 2, dic(9, 10, 15), null)));
        assertEquals(List.of(a), todas());
    }

    @Test
    @DisplayName("CP-CU13-26: El mismo paciente en otro recurso a las 10:15 se rechaza con SOLAPE_PACIENTE e indica la cita (CA-06)")
    void cp26SolapePaciente() {
        Cita a = citaA();

        assertRechazo(CodigoError.SOLAPE_PACIENTE, String.valueOf(a.id()),
                () -> servicio.asignarCita(datos(ACTIVO, 1, 1, dic(9, 10, 15), null)));
        assertEquals(List.of(a), todas());
    }

    @Test
    @DisplayName("CP-CU13-27: Empezar a las 10:29 (un minuto antes de que acabe A) se rechaza con SOLAPE_RECURSO")
    void cp27SolapeUnMinutoAlFinal() {
        Cita a = citaA();

        assertRechazo(CodigoError.SOLAPE_RECURSO, String.valueOf(a.id()),
                () -> servicio.asignarCita(datos(OTRO_ACTIVO, 2, 2, dic(9, 10, 29), null)));
        assertEquals(1, todas().size());
    }

    @Test
    @DisplayName("CP-CU13-28: Terminar a las 10:01 (un minuto después de que empiece A) se rechaza con SOLAPE_RECURSO")
    void cp28SolapeUnMinutoAlPrincipio() {
        Cita a = citaA();

        assertRechazo(CodigoError.SOLAPE_RECURSO, String.valueOf(a.id()),
                () -> servicio.asignarCita(datos(OTRO_ACTIVO, 2, 2, dic(9, 9, 31), 30)));
        assertEquals(1, todas().size());
    }

    @Test
    @DisplayName("CP-CU13-29: Empezar a las 10:30, justo cuando acaba A, se acepta (RN-06, CA-07)")
    void cp29ConsecutivaDespues() {
        citaA();

        Cita b = servicio.asignarCita(datos(OTRO_ACTIVO, 2, 2, dic(9, 10, 30), null));

        assertEquals(EstadoCita.PROGRAMADA, b.estado());
        assertEquals(2, todas().size());
    }

    @Test
    @DisplayName("CP-CU13-30: Terminar a las 10:00, justo cuando empieza A, se acepta (RN-06, CA-07)")
    void cp30ConsecutivaAntes() {
        citaA();

        Cita b = servicio.asignarCita(datos(OTRO_ACTIVO, 2, 2, dic(9, 9, 30), 30));

        assertEquals(dic(9, 10, 0), b.fin());
        assertEquals(2, todas().size());
    }

    @Test
    @DisplayName("CP-CU13-31: Si A está cancelada, otra cita puede ocupar su recurso a esa hora (CA-11)")
    void cp31HuecoLiberadoAlCancelar() {
        Cita a = citaA();
        servicio.cancelarCita(a.id(), "Anulada por el paciente");

        Cita b = servicio.asignarCita(datos(OTRO_ACTIVO, 2, 2, dic(9, 10, 0), null));

        assertEquals(EstadoCita.PROGRAMADA, b.estado());
        assertNotEquals(a.id(), b.id());
    }

    @Test
    @DisplayName("CP-CU13-32: Una cita de 09:00 a 11:00 que contiene a A en el mismo recurso se rechaza con SOLAPE_RECURSO")
    void cp32SolapeQueContiene() {
        Cita a = citaA();

        assertRechazo(CodigoError.SOLAPE_RECURSO, String.valueOf(a.id()),
                () -> servicio.asignarCita(datos(OTRO_ACTIVO, 2, 2, dic(9, 9, 0), 120)));
        assertEquals(1, todas().size());
    }

    // ============================================================ buscarCitas (CA-12)

    /** A: activo, 09/12 10:00. B: otro activo, 07/12 09:00. C: activo, 11/12 12:00, cancelada. */
    private Cita[] tresCitas() {
        Cita a = citaA();
        Cita b = servicio.asignarCita(datos(OTRO_ACTIVO, 1, 1, dic(7, 9, 0), null));
        Cita c = servicio.asignarCita(datos(ACTIVO, 3, 3, dic(11, 12, 0), null));
        c = servicio.cancelarCita(c.id(), "Cambio de planes");
        return new Cita[] {a, b, c};
    }

    @Test
    @DisplayName("CP-CU13-33: Buscar sin filtros devuelve todas las citas ordenadas por fecha y hora")
    void cp33BuscarSinFiltros() {
        Cita[] c = tresCitas();

        assertEquals(List.of(c[1], c[0], c[2]), servicio.buscarCitas(null, null, null, null));
    }

    @Test
    @DisplayName("CP-CU13-34: Buscar por DNI en minúsculas y con espacios devuelve solo las citas de ese paciente")
    void cp34BuscarPorDniNormalizado() {
        Cita[] c = tresCitas();

        assertEquals(List.of(c[0], c[2]), servicio.buscarCitas(" 12345678z ", null, null, null));
    }

    @Test
    @DisplayName("CP-CU13-35: Buscar con desde = hasta = 09/12 devuelve solo las citas de ese día")
    void cp35BuscarUnSoloDia() {
        Cita[] c = tresCitas();
        LocalDate dia = LocalDate.of(2026, 12, 9);

        assertEquals(List.of(c[0]), servicio.buscarCitas(null, dia, dia, null));
    }

    @Test
    @DisplayName("CP-CU13-36: Buscar del 07/12 al 11/12 incluye las citas de los dos días límite")
    void cp36BuscarRangoInclusivo() {
        Cita[] c = tresCitas();

        assertEquals(List.of(c[1], c[0], c[2]),
                servicio.buscarCitas(null, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 11), null));
    }

    @Test
    @DisplayName("CP-CU13-37: Buscar por estado CANCELADA devuelve solo las citas canceladas")
    void cp37BuscarPorEstado() {
        Cita[] c = tresCitas();

        assertEquals(List.of(c[2]), servicio.buscarCitas(null, null, null, EstadoCita.CANCELADA));
    }

    @Test
    @DisplayName("CP-CU13-38: Buscar por un DNI sin citas devuelve una lista vacía (FA-06)")
    void cp38BuscarSinResultados() {
        tresCitas();

        assertTrue(servicio.buscarCitas(PacientesSimulados.DE_BAJA, null, null, null).isEmpty());
    }

    @Test
    @DisplayName("CP-CU13-39: Buscar con «hasta» anterior a «desde» se rechaza con CAMPO_NO_VALIDO (hasta)")
    void cp39BuscarRangoInvertido() {
        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitas.CAMPO_HASTA,
                () -> servicio.buscarCitas(null, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 9), null));
    }

    // ============================================================ reprogramarCita (CA-08, CA-09)

    @Test
    @DisplayName("CP-CU13-40: Reprogramar solo la fecha y hora conserva el id, el recurso y la duración (CA-08)")
    void cp40ReprogramarInicio() {
        Cita a = citaA();

        Cita r = servicio.reprogramarCita(a.id(), null, dic(10, 11, 0), null);

        assertEquals(a.id(), r.id());
        assertEquals(dic(10, 11, 0), r.inicio());
        assertEquals(2, r.idRecurso());
        assertEquals(30, r.duracionMinutos());
        assertEquals(List.of(r), todas());
    }

    @Test
    @DisplayName("CP-CU13-41: Reprogramar solo el recurso conserva la fecha y hora")
    void cp41ReprogramarRecurso() {
        Cita a = citaA();

        Cita r = servicio.reprogramarCita(a.id(), 4, null, null);

        assertEquals(a.id(), r.id());
        assertEquals(4, r.idRecurso());
        assertEquals(a.inicio(), r.inicio());
        assertEquals(r, servicio.obtenerCita(a.id()));
    }

    @Test
    @DisplayName("CP-CU13-42: Reprogramar solo la duración conserva el inicio y el recurso")
    void cp42ReprogramarDuracion() {
        Cita a = citaA();

        Cita r = servicio.reprogramarCita(a.id(), null, null, 45);

        assertEquals(45, r.duracionMinutos());
        assertEquals(a.inicio(), r.inicio());
        assertEquals(a.idRecurso(), r.idRecurso());
    }

    @Test
    @DisplayName("CP-CU13-43: Reprogramar a las 10:15, solapándose con su propio horario, se acepta (RN-07)")
    void cp43ReprogramarSolapandoseConsigoMisma() {
        Cita a = citaA();

        Cita r = servicio.reprogramarCita(a.id(), null, dic(9, 10, 15), null);

        assertEquals(dic(9, 10, 15), r.inicio());
        assertEquals(1, todas().size());
    }

    @Test
    @DisplayName("CP-CU13-44: Reprogramar una cita que no existe se rechaza con CITA_NO_ENCONTRADA (CA-09)")
    void cp44ReprogramarInexistente() {
        assertRechazo(CodigoError.CITA_NO_ENCONTRADA, null,
                () -> servicio.reprogramarCita(999, null, dic(10, 11, 0), null));
    }

    @Test
    @DisplayName("CP-CU13-45: Reprogramar una cita cancelada se rechaza con CITA_NO_MODIFICABLE (FA-08)")
    void cp45ReprogramarCancelada() {
        Cita a = citaA();
        Cita cancelada = servicio.cancelarCita(a.id(), "Anulada");

        assertRechazo(CodigoError.CITA_NO_MODIFICABLE, null,
                () -> servicio.reprogramarCita(a.id(), null, dic(10, 11, 0), null));
        assertEquals(cancelada, servicio.obtenerCita(a.id()));
    }

    @Test
    @DisplayName("CP-CU13-46: Reprogramar una cita cuyo inicio es justo ahora se rechaza con CITA_NO_MODIFICABLE (RN-08)")
    void cp46ReprogramarYaEmpezada() {
        Cita a = citaA();
        Clock alInicio = Clock.fixed(Instant.parse("2026-12-09T10:00:00Z"), ZoneOffset.UTC);
        CitaService despues = new CitaService(dao, pacientes, alInicio);

        assertRechazo(CodigoError.CITA_NO_MODIFICABLE, null,
                () -> despues.reprogramarCita(a.id(), null, dic(10, 11, 0), null));
        assertEquals(a, servicio.obtenerCita(a.id()));
    }

    @Test
    @DisplayName("CP-CU13-47: Reprogramar a un recurso que no existe se rechaza con CAMPO_NO_VALIDO y la cita no cambia")
    void cp47ReprogramarRecursoNoValido() {
        Cita a = citaA();

        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitas.CAMPO_RECURSO,
                () -> servicio.reprogramarCita(a.id(), 6, null, null));
        assertEquals(a, servicio.obtenerCita(a.id()));
    }

    @Test
    @DisplayName("CP-CU13-48: Reprogramar a una fecha pasada se rechaza con FECHA_PASADA y la cita no cambia (FA-07)")
    void cp48ReprogramarFechaPasada() {
        Cita a = citaA();

        assertRechazo(CodigoError.FECHA_PASADA, ProtocoloCitas.CAMPO_INICIO,
                () -> servicio.reprogramarCita(a.id(), null, dic(1, 10, 0), null));
        assertEquals(a, servicio.obtenerCita(a.id()));
    }

    @Test
    @DisplayName("CP-CU13-49: Reprogramar a un sábado se rechaza con FUERA_DE_HORARIO y la cita no cambia")
    void cp49ReprogramarSabado() {
        Cita a = citaA();

        assertRechazo(CodigoError.FUERA_DE_HORARIO, ProtocoloCitas.CAMPO_INICIO,
                () -> servicio.reprogramarCita(a.id(), null, dic(12, 10, 0), null));
        assertEquals(a, servicio.obtenerCita(a.id()));
    }

    @Test
    @DisplayName("CP-CU13-50: Reprogramar con duración 0 se rechaza con CAMPO_NO_VALIDO y la cita no cambia")
    void cp50ReprogramarDuracionCero() {
        Cita a = citaA();

        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitas.CAMPO_DURACION,
                () -> servicio.reprogramarCita(a.id(), null, null, 0));
        assertEquals(a, servicio.obtenerCita(a.id()));
    }

    @Test
    @DisplayName("CP-CU13-51: Reprogramar sobre otra cita del mismo recurso se rechaza con SOLAPE_RECURSO y la cita no cambia (FA-07)")
    void cp51ReprogramarConSolape() {
        Cita a = citaA();
        Cita b = servicio.asignarCita(datos(OTRO_ACTIVO, 2, 2, dic(10, 11, 0), null));

        assertRechazo(CodigoError.SOLAPE_RECURSO, String.valueOf(b.id()),
                () -> servicio.reprogramarCita(a.id(), null, dic(10, 11, 15), null));
        assertEquals(a, servicio.obtenerCita(a.id()));
    }

    @Test
    @DisplayName("CP-CU13-52: Reprogramar la cita de un paciente dado de baja después se rechaza con PACIENTE_DE_BAJA (RN-07)")
    void cp52ReprogramarPacienteDadoDeBaja() {
        Cita a = citaA();
        dadoDeBaja = ACTIVO;

        assertRechazo(CodigoError.PACIENTE_DE_BAJA, ProtocoloCitas.CAMPO_DNI,
                () -> servicio.reprogramarCita(a.id(), null, dic(10, 11, 0), null));
        assertEquals(a, servicio.obtenerCita(a.id()));
    }

    // ============================================================ cancelarCita (CA-09, CA-10)

    private void assertCancelada(Cita a, String motivoEsperado, Cita resultado) {
        assertEquals(a.id(), resultado.id());
        assertEquals(EstadoCita.CANCELADA, resultado.estado());
        assertEquals(motivoEsperado, resultado.motivoCancelacion());
        assertEquals(List.of(resultado), servicio.buscarCitas(ACTIVO, null, null, EstadoCita.CANCELADA));
    }

    @Test
    @DisplayName("CP-CU13-53: Cancelar con motivo deja la cita CANCELADA con su motivo y no la borra (CA-10)")
    void cp53CancelarNominal() {
        Cita a = citaA();

        assertCancelada(a, "Paciente indispuesto", servicio.cancelarCita(a.id(), "Paciente indispuesto"));
    }

    @Test
    @DisplayName("CP-CU13-54: Cancelar con un motivo de 1 carácter se acepta")
    void cp54CancelarMotivoUnCaracter() {
        Cita a = citaA();

        assertCancelada(a, "x", servicio.cancelarCita(a.id(), "x"));
    }

    @Test
    @DisplayName("CP-CU13-55: Cancelar con un motivo de 255 caracteres se acepta")
    void cp55CancelarMotivo255() {
        Cita a = citaA();
        String motivo = "m".repeat(255);

        assertCancelada(a, motivo, servicio.cancelarCita(a.id(), motivo));
    }

    @Test
    @DisplayName("CP-CU13-56: Cancelar con un motivo rodeado de espacios guarda el motivo sin ellos")
    void cp56CancelarMotivoConEspacios() {
        Cita a = citaA();

        assertCancelada(a, "Viaje", servicio.cancelarCita(a.id(), "  Viaje  "));
    }

    @Test
    @DisplayName("CP-CU13-57: Cancelar sin motivo se rechaza con CAMPO_OBLIGATORIO (motivo) y la cita sigue PROGRAMADA (FA-09)")
    void cp57CancelarMotivoNulo() {
        Cita a = citaA();

        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitas.CAMPO_MOTIVO,
                () -> servicio.cancelarCita(a.id(), null));
        assertEquals(a, servicio.obtenerCita(a.id()));
    }

    @Test
    @DisplayName("CP-CU13-58: Cancelar con el motivo en blanco se rechaza con CAMPO_OBLIGATORIO (motivo)")
    void cp58CancelarMotivoEnBlanco() {
        Cita a = citaA();

        assertRechazo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitas.CAMPO_MOTIVO,
                () -> servicio.cancelarCita(a.id(), "   "));
        assertEquals(a, servicio.obtenerCita(a.id()));
    }

    @Test
    @DisplayName("CP-CU13-59: Cancelar con un motivo de 256 caracteres se rechaza con CAMPO_NO_VALIDO (motivo)")
    void cp59CancelarMotivo256() {
        Cita a = citaA();

        assertRechazo(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitas.CAMPO_MOTIVO,
                () -> servicio.cancelarCita(a.id(), "m".repeat(256)));
        assertEquals(a, servicio.obtenerCita(a.id()));
    }

    @Test
    @DisplayName("CP-CU13-60: Cancelar una cita que no existe se rechaza con CITA_NO_ENCONTRADA (CA-09)")
    void cp60CancelarInexistente() {
        assertRechazo(CodigoError.CITA_NO_ENCONTRADA, null, () -> servicio.cancelarCita(999, "Motivo"));
    }

    @Test
    @DisplayName("CP-CU13-61: Cancelar una cita ya cancelada se rechaza con CITA_NO_MODIFICABLE y conserva el primer motivo")
    void cp61CancelarYaCancelada() {
        Cita a = citaA();
        servicio.cancelarCita(a.id(), "Primer motivo");

        assertRechazo(CodigoError.CITA_NO_MODIFICABLE, null, () -> servicio.cancelarCita(a.id(), "Otro motivo"));
        assertEquals("Primer motivo", servicio.obtenerCita(a.id()).motivoCancelacion());
    }

    @Test
    @DisplayName("CP-CU13-62: Cancelar una cita cuyo inicio es justo ahora se rechaza con CITA_NO_MODIFICABLE (RN-08)")
    void cp62CancelarYaEmpezada() {
        Cita a = citaA();
        Clock alInicio = Clock.fixed(Instant.parse("2026-12-09T10:00:00Z"), ZoneOffset.UTC);
        CitaService despues = new CitaService(dao, pacientes, alInicio);

        assertRechazo(CodigoError.CITA_NO_MODIFICABLE, null, () -> despues.cancelarCita(a.id(), "Tarde"));
        assertEquals(EstadoCita.PROGRAMADA, servicio.obtenerCita(a.id()).estado());
    }

    // ============================================================ catálogo de ejemplo (DEC-047)

    @Test
    @DisplayName("CP-CU13-63: Listar los tipos de prueba devuelve los 5 de ejemplo ordenados por nombre, con su duración")
    void cp63ListarTiposPrueba() {
        List<TipoPrueba> tipos = servicio.listarTiposPrueba();

        assertEquals(5, tipos.size());
        assertEquals("Ecografía abdominal", tipos.get(0).nombre());
        assertEquals("TAC craneal", tipos.get(4).nombre());
        assertEquals(15, servicio.listarTiposPrueba().stream()
                .filter(t -> t.id() == 1).findFirst().orElseThrow().duracionMinutos());
    }

    @Test
    @DisplayName("CP-CU13-64: Listar los recursos devuelve los 5 de ejemplo ordenados por nombre")
    void cp64ListarRecursos() {
        List<Recurso> recursos = servicio.listarRecursos();

        assertEquals(5, recursos.size());
        assertEquals(new Recurso(2, "Ecógrafo 1"), recursos.get(0));
        assertEquals(new Recurso(4, "TAC 1"), recursos.get(4));
    }
}

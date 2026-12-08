package es.uclm.esi.iso2.servidor.citaspaciente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CancelarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.ConfirmarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.DatosCita;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.RespuestaCitaDTO;
import es.uclm.esi.iso2.comun.dominio.SolicitudCambioRequestDTO;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.citas.CitaException;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * Pruebas cruzadas de CU01 sobre las reglas de negocio del servidor
 * ({@link CitaPacienteServiceImpl}), con un repositorio, un servicio de pacientes y un servicio de
 * citas simulados (sin Mockito) y un reloj fijo: lunes 14/12/2026 a las 09:00.
 *
 * <p>Casos CP-CU01-01 a 12, 33 a 71. El orden cronológico real lo garantiza el DAO
 * (CP-CU01-14); aquí el repositorio simulado respeta el contrato de la interfaz.</p>
 */
class CitaPacienteServicePruebasCU01Test {

    private static final String DNI = "12345678Z";
    private static final String OTRO_DNI = "X1234567L";
    private static final String DNI_BAJA = "87654321X";
    private static final String DNI_DESCONOCIDO = "99999999R";
    private static final String ESPECIALIDAD = "Radiografía de tórax";
    private static final String FACULTATIVO = "Sala de rayos X 1";

    /** Lunes 14/12/2026 09:00. */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 14, 9, 0);
    /** Jueves 17/12/2026 10:00: cita futura. */
    private static final LocalDateTime FUTURA = LocalDateTime.of(2026, 12, 17, 10, 0);
    /** Martes 15/12/2026 10:00: nueva fecha válida. */
    private static final LocalDateTime NUEVA = LocalDateTime.of(2026, 12, 15, 10, 0);
    private static final LocalDateTime AYER = AHORA.minusDays(1);

    private RepositorioSimulado repositorio;
    private PacientesSimulados pacientes;
    private CitasSimuladas citas;
    private CitaPacienteServiceImpl servicio;

    @BeforeEach
    void preparar() {
        repositorio = new RepositorioSimulado();
        pacientes = new PacientesSimulados();
        citas = new CitasSimuladas();
        Clock reloj = Clock.fixed(AHORA.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        servicio = new CitaPacienteServiceImpl(repositorio, pacientes, citas, reloj);
    }

    // ---- Listar (FP, FE-01) ----

    @Test
    @DisplayName("CP-CU01-01: listar devuelve solo las citas del paciente, ordenadas por fecha y hora (CA-01, RN-01)")
    void listarDevuelveSusCitasOrdenadas() {
        repositorio.guardar(cita(3, DNI, FUTURA.plusDays(2), EstadoCitaPaciente.PENDIENTE));
        repositorio.guardar(cita(1, DNI, FUTURA, EstadoCitaPaciente.CONFIRMADA));
        repositorio.guardar(cita(2, DNI, FUTURA.plusDays(1), EstadoCitaPaciente.CANCELADA));
        repositorio.guardar(cita(4, OTRO_DNI, FUTURA.minusDays(1), EstadoCitaPaciente.PENDIENTE));

        List<CitaPacienteDTO> lista = servicio.listarCitasPaciente(DNI);

        assertEquals(List.of(1L, 2L, 3L), lista.stream().map(CitaPacienteDTO::idCita).toList());
        assertTrue(lista.stream().allMatch(c -> c.dniPaciente().equals(DNI)));
        assertEquals(EstadoCitaPaciente.CONFIRMADA, lista.get(0).estado());
        assertEquals(ESPECIALIDAD, lista.get(0).especialidad());
        assertEquals(FACULTATIVO, lista.get(0).facultativo());
    }

    @Test
    @DisplayName("CP-CU01-02: listar de un NIE válido sin citas devuelve una lista vacía y no falla (FE-01, CA-02)")
    void listarSinCitasDevuelveListaVacia() {
        repositorio.guardar(cita(1, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertEquals(List.of(), servicio.listarCitasPaciente(OTRO_DNI));
    }

    @Test
    @DisplayName("CP-CU01-03: listar normaliza un DNI en minúsculas y con espacios")
    void listarNormalizaElDni() {
        repositorio.guardar(cita(1, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertEquals(servicio.listarCitasPaciente(DNI), servicio.listarCitasPaciente(" 12345678z "));
        assertEquals(1, servicio.listarCitasPaciente(" 12345678z ").size());
    }

    @Test
    @DisplayName("CP-CU01-33: listar con DNI vacío o en blanco → CAMPO_OBLIGATORIO (dniPaciente)")
    void listarConDniVacio() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "dniPaciente", () -> servicio.listarCitasPaciente(""));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "dniPaciente", () -> servicio.listarCitasPaciente("   "));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "dniPaciente", () -> servicio.listarCitasPaciente(null));
    }

    @Test
    @DisplayName("CP-CU01-34: listar con DNI de formato incorrecto → CAMPO_NO_VALIDO (dniPaciente)")
    void listarConDniMalFormado() {
        assertError(CodigoError.CAMPO_NO_VALIDO, "dniPaciente", () -> servicio.listarCitasPaciente("1234"));
        assertError(CodigoError.CAMPO_NO_VALIDO, "dniPaciente", () -> servicio.listarCitasPaciente("12345678A"));
    }

    @Test
    @DisplayName("CP-CU01-35: listar de un paciente que no existe → PACIENTE_NO_ENCONTRADO (dniPaciente)")
    void listarDePacienteInexistente() {
        assertError(CodigoError.PACIENTE_NO_ENCONTRADO, "dniPaciente",
                () -> servicio.listarCitasPaciente(DNI_DESCONOCIDO));
    }

    @Test
    @DisplayName("CP-CU01-36: listar de un paciente dado de baja → PACIENTE_DE_BAJA (dniPaciente)")
    void listarDePacienteDeBaja() {
        assertError(CodigoError.PACIENTE_DE_BAJA, "dniPaciente", () -> servicio.listarCitasPaciente(DNI_BAJA));
    }

    // ---- Confirmar (FA-01) ----

    @Test
    @DisplayName("CP-CU01-04: confirmar una cita PENDIENTE futura propia la deja CONFIRMADA y la guarda (CA-03)")
    void confirmarCitaPendiente() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        RespuestaCitaDTO respuesta = servicio.confirmarCita(new ConfirmarCitaRequestDTO(7, DNI));

        assertTrue(respuesta.esExito());
        assertEquals(EstadoCitaPaciente.CONFIRMADA, respuesta.cita().estado());
        assertEquals(7, respuesta.cita().idCita());
        assertEquals("Cita confirmada correctamente.", respuesta.mensaje());
        assertEquals(List.of("actualizarEstado 7 CONFIRMADA"), repositorio.eventos);
    }

    @Test
    @DisplayName("CP-CU01-05: confirmar una cita que empieza en ahora + 1 min (límite válido) la confirma")
    void confirmarCitaQueEmpiezaEnUnMinuto() {
        repositorio.guardar(cita(7, DNI, AHORA.plusMinutes(1), EstadoCitaPaciente.PENDIENTE));

        assertEquals(EstadoCitaPaciente.CONFIRMADA,
                servicio.confirmarCita(new ConfirmarCitaRequestDTO(7, DNI)).cita().estado());
    }

    @Test
    @DisplayName("CP-CU01-37: confirmar una cita que no existe → CITA_NO_ENCONTRADA")
    void confirmarCitaInexistente() {
        assertError(CodigoError.CITA_NO_ENCONTRADA, null,
                () -> servicio.confirmarCita(new ConfirmarCitaRequestDTO(9999, DNI)));
    }

    @Test
    @DisplayName("CP-CU01-38: confirmar la cita de otro paciente → CITA_NO_AUTORIZADA y no cambia su estado (RN-01)")
    void confirmarCitaAjena() {
        repositorio.guardar(cita(7, OTRO_DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.CITA_NO_AUTORIZADA, null,
                () -> servicio.confirmarCita(new ConfirmarCitaRequestDTO(7, DNI)));

        assertEquals(EstadoCitaPaciente.PENDIENTE, repositorio.estadoDe(7));
        assertEquals(List.of(), repositorio.eventos);
    }

    @Test
    @DisplayName("CP-CU01-39: confirmar una cita ya CONFIRMADA → CITA_NO_MODIFICABLE")
    void confirmarCitaYaConfirmada() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.CONFIRMADA));

        assertError(CodigoError.CITA_NO_MODIFICABLE, null,
                () -> servicio.confirmarCita(new ConfirmarCitaRequestDTO(7, DNI)));
    }

    @Test
    @DisplayName("CP-CU01-40: confirmar una cita con CAMBIO_SOLICITADO → CITA_NO_MODIFICABLE")
    void confirmarCitaConCambioSolicitado() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.CAMBIO_SOLICITADO));

        assertError(CodigoError.CITA_NO_MODIFICABLE, null,
                () -> servicio.confirmarCita(new ConfirmarCitaRequestDTO(7, DNI)));
    }

    @Test
    @DisplayName("CP-CU01-41: confirmar una cita CANCELADA → CITA_NO_MODIFICABLE (RN-02, CA-07)")
    void confirmarCitaCancelada() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.CANCELADA));

        assertError(CodigoError.CITA_NO_MODIFICABLE, null,
                () -> servicio.confirmarCita(new ConfirmarCitaRequestDTO(7, DNI)));
    }

    @Test
    @DisplayName("CP-CU01-42: confirmar una cita FINALIZADA → CITA_NO_MODIFICABLE (RN-02, CA-07)")
    void confirmarCitaFinalizada() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.FINALIZADA));

        assertError(CodigoError.CITA_NO_MODIFICABLE, null,
                () -> servicio.confirmarCita(new ConfirmarCitaRequestDTO(7, DNI)));
    }

    @Test
    @DisplayName("CP-CU01-43: confirmar una cita PENDIENTE que empieza exactamente ahora (límite inválido) → CITA_NO_MODIFICABLE (RN-03)")
    void confirmarCitaQueEmpiezaAhora() {
        repositorio.guardar(cita(7, DNI, AHORA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.CITA_NO_MODIFICABLE, null,
                () -> servicio.confirmarCita(new ConfirmarCitaRequestDTO(7, DNI)));
    }

    @Test
    @DisplayName("CP-CU01-44: confirmar una cita PENDIENTE que ya pasó → CITA_NO_MODIFICABLE (RN-03)")
    void confirmarCitaPasada() {
        repositorio.guardar(cita(7, DNI, AYER, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.CITA_NO_MODIFICABLE, null,
                () -> servicio.confirmarCita(new ConfirmarCitaRequestDTO(7, DNI)));
    }

    @Test
    @DisplayName("CP-CU01-45: confirmar con un paciente de baja → PACIENTE_DE_BAJA")
    void confirmarConPacienteDeBaja() {
        repositorio.guardar(cita(7, DNI_BAJA, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.PACIENTE_DE_BAJA, "dniPaciente",
                () -> servicio.confirmarCita(new ConfirmarCitaRequestDTO(7, DNI_BAJA)));
    }

    @Test
    @DisplayName("CP-CU01-46: confirmar con una petición nula → CAMPO_OBLIGATORIO (idCita)")
    void confirmarConPeticionNula() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idCita", () -> servicio.confirmarCita(null));
    }

    // ---- Solicitar cambio (FA-02, FE-03) ----

    @Test
    @DisplayName("CP-CU01-06: solicitar cambio de una cita PENDIENTE con fecha válida guarda la solicitud y deja CAMBIO_SOLICITADO (CA-04)")
    void solicitarCambioValido() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        RespuestaCitaDTO respuesta = servicio.solicitarCambio(
                new SolicitudCambioRequestDTO(7, DNI, NUEVA, "Tengo otra visita"));

        assertTrue(respuesta.esExito());
        assertEquals(EstadoCitaPaciente.CAMBIO_SOLICITADO, respuesta.cita().estado());
        assertEquals(1, repositorio.solicitudes.size());
        SolicitudCambioEntity guardada = repositorio.solicitudes.get(0);
        assertEquals(7, guardada.getIdCita());
        assertEquals(NUEVA, guardada.getNuevaFechaHora());
        assertEquals("Tengo otra visita", guardada.getMotivoCambio());
        assertEquals(AHORA, guardada.getFechaSolicitud());
        assertEquals(List.of("guardarSolicitud 7", "actualizarEstado 7 CAMBIO_SOLICITADO"), repositorio.eventos);
        assertEquals(List.of(ESPECIALIDAD + "|" + FACULTATIVO + "|" + NUEVA), repositorio.consultasDisponibilidad);
    }

    @Test
    @DisplayName("CP-CU01-07: solicitar cambio de una cita CONFIRMADA a las 08:00 (apertura) sin motivo se acepta con motivo vacío")
    void solicitarCambioALaApertura() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.CONFIRMADA));

        RespuestaCitaDTO respuesta = servicio.solicitarCambio(
                new SolicitudCambioRequestDTO(7, DNI, LocalDateTime.of(2026, 12, 15, 8, 0), null));

        assertEquals(EstadoCitaPaciente.CAMBIO_SOLICITADO, respuesta.cita().estado());
        assertEquals("", repositorio.solicitudes.get(0).getMotivoCambio());
    }

    @Test
    @DisplayName("CP-CU01-08: solicitar cambio al viernes 19:30 con un motivo de 250 caracteres se acepta")
    void solicitarCambioALaUltimaFranjaConMotivoMaximo() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));
        String motivo = "a".repeat(250);

        RespuestaCitaDTO respuesta = servicio.solicitarCambio(
                new SolicitudCambioRequestDTO(7, DNI, LocalDateTime.of(2026, 12, 18, 19, 30), motivo));

        assertEquals(EstadoCitaPaciente.CAMBIO_SOLICITADO, respuesta.cita().estado());
        assertEquals(motivo, repositorio.solicitudes.get(0).getMotivoCambio());
    }

    @Test
    @DisplayName("CP-CU01-09: solicitar cambio con un motivo de 1 carácter y la franja contigua libre se acepta")
    void solicitarCambioConMotivoMinimo() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        RespuestaCitaDTO respuesta = servicio.solicitarCambio(
                new SolicitudCambioRequestDTO(7, DNI, LocalDateTime.of(2026, 12, 15, 11, 0), "x"));

        assertEquals(EstadoCitaPaciente.CAMBIO_SOLICITADO, respuesta.cita().estado());
        assertEquals("x", repositorio.solicitudes.get(0).getMotivoCambio());
    }

    @Test
    @DisplayName("CP-CU01-47: solicitar cambio sin nueva fecha y hora → CAMPO_OBLIGATORIO (nuevaFechaHora)")
    void solicitarCambioSinFecha() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.CAMPO_OBLIGATORIO, "nuevaFechaHora",
                () -> servicio.solicitarCambio(new SolicitudCambioRequestDTO(7, DNI, null, "x")));
    }

    @Test
    @DisplayName("CP-CU01-48: solicitar cambio a exactamente ahora (límite inválido) → FECHA_PASADA")
    void solicitarCambioAAhora() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.FECHA_PASADA, "nuevaFechaHora", () -> solicitar(7, AHORA, "x"));
    }

    @Test
    @DisplayName("CP-CU01-49: solicitar cambio a un minuto antes de ahora → FECHA_PASADA")
    void solicitarCambioAUnMinutoAntes() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.FECHA_PASADA, "nuevaFechaHora", () -> solicitar(7, AHORA.minusMinutes(1), "x"));
    }

    @Test
    @DisplayName("CP-CU01-50: solicitar cambio a las 07:59 (un minuto antes de abrir) → FUERA_DE_HORARIO (DEC-044)")
    void solicitarCambioAntesDeLaApertura() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.FUERA_DE_HORARIO, "nuevaFechaHora",
                () -> solicitar(7, LocalDateTime.of(2026, 12, 15, 7, 59), "x"));
    }

    @Test
    @DisplayName("CP-CU01-51: solicitar cambio a las 20:01 (después del cierre) → FUERA_DE_HORARIO (DEC-044)")
    void solicitarCambioDespuesDelCierre() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.FUERA_DE_HORARIO, "nuevaFechaHora",
                () -> solicitar(7, LocalDateTime.of(2026, 12, 15, 20, 1), "x"));
    }

    @Test
    @DisplayName("CP-CU01-52: solicitar cambio a un sábado → FUERA_DE_HORARIO (DEC-044)")
    void solicitarCambioUnSabado() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.FUERA_DE_HORARIO, "nuevaFechaHora",
                () -> solicitar(7, LocalDateTime.of(2026, 12, 19, 10, 0), "x"));
    }

    @Test
    @DisplayName("CP-CU01-53: solicitar cambio a un domingo → FUERA_DE_HORARIO (DEC-044)")
    void solicitarCambioUnDomingo() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.FUERA_DE_HORARIO, "nuevaFechaHora",
                () -> solicitar(7, LocalDateTime.of(2026, 12, 20, 10, 0), "x"));
    }

    @Test
    @DisplayName("CP-CU01-54: solicitar cambio a las 20:00 (la cita acabaría después del cierre) → FUERA_DE_HORARIO (DEC-044) [hipótesis H-01]")
    void solicitarCambioJustoALasVeinte() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.FUERA_DE_HORARIO, "nuevaFechaHora",
                () -> solicitar(7, LocalDateTime.of(2026, 12, 15, 20, 0), "x"));
    }

    @Test
    @DisplayName("CP-CU01-54: solicitar cambio a las 19:31 (la cita de 30 min acabaría a las 20:01) → FUERA_DE_HORARIO; a las 19:30 acaba a las 20:00 y se acepta")
    void solicitarCambioConElFinFueraDeHorario() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.FUERA_DE_HORARIO, "nuevaFechaHora",
                () -> solicitar(7, LocalDateTime.of(2026, 12, 15, 19, 31), "x"));
        assertEquals(EstadoCitaPaciente.CAMBIO_SOLICITADO,
                solicitar(7, LocalDateTime.of(2026, 12, 15, 19, 30), "x").cita().estado());
    }

    @Test
    @DisplayName("CP-CU01-55: solicitar cambio a una hora sin hueco para el facultativo → SIN_DISPONIBILIDAD (CA-05)")
    void solicitarCambioSinDisponibilidad() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));
        repositorio.hayHueco = false;

        assertError(CodigoError.SIN_DISPONIBILIDAD, "nuevaFechaHora", () -> solicitar(7, NUEVA, "x"));
    }

    @Test
    @DisplayName("CP-CU01-56: solicitar cambio con un motivo de 251 caracteres (límite inválido) → CAMPO_NO_VALIDO (motivoCambio)")
    void solicitarCambioConMotivoDemasiadoLargo() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.CAMPO_NO_VALIDO, "motivoCambio", () -> solicitar(7, NUEVA, "a".repeat(251)));
    }

    @Test
    @DisplayName("CP-CU01-57: solicitar cambio de una cita con CAMBIO_SOLICITADO → CITA_NO_MODIFICABLE")
    void solicitarCambioDeCitaConCambioSolicitado() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.CAMBIO_SOLICITADO));

        assertError(CodigoError.CITA_NO_MODIFICABLE, null, () -> solicitar(7, NUEVA, "x"));
    }

    @Test
    @DisplayName("CP-CU01-58: solicitar cambio de una cita CANCELADA → CITA_NO_MODIFICABLE (RN-02, CA-07)")
    void solicitarCambioDeCitaCancelada() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.CANCELADA));

        assertError(CodigoError.CITA_NO_MODIFICABLE, null, () -> solicitar(7, NUEVA, "x"));
    }

    @Test
    @DisplayName("CP-CU01-59: solicitar cambio de una cita FINALIZADA → CITA_NO_MODIFICABLE (RN-02, CA-07)")
    void solicitarCambioDeCitaFinalizada() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.FINALIZADA));

        assertError(CodigoError.CITA_NO_MODIFICABLE, null, () -> solicitar(7, NUEVA, "x"));
    }

    @Test
    @DisplayName("CP-CU01-60: solicitar cambio de una cita PENDIENTE que ya pasó → CITA_NO_MODIFICABLE (RN-03)")
    void solicitarCambioDeCitaPasada() {
        repositorio.guardar(cita(7, DNI, AYER, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.CITA_NO_MODIFICABLE, null, () -> solicitar(7, NUEVA, "x"));
    }

    @Test
    @DisplayName("CP-CU01-61: solicitar cambio de la cita de otro paciente → CITA_NO_AUTORIZADA (RN-01)")
    void solicitarCambioDeCitaAjena() {
        repositorio.guardar(cita(7, OTRO_DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.CITA_NO_AUTORIZADA, null, () -> solicitar(7, NUEVA, "x"));
        assertEquals(List.of(), repositorio.eventos);
    }

    @Test
    @DisplayName("CP-CU01-62: solicitar cambio de una cita que no existe → CITA_NO_ENCONTRADA")
    void solicitarCambioDeCitaInexistente() {
        assertError(CodigoError.CITA_NO_ENCONTRADA, null, () -> solicitar(9999, NUEVA, "x"));
    }

    @Test
    @DisplayName("CP-CU01-63: solicitar cambio con un paciente de baja → PACIENTE_DE_BAJA")
    void solicitarCambioConPacienteDeBaja() {
        assertError(CodigoError.PACIENTE_DE_BAJA, "dniPaciente",
                () -> servicio.solicitarCambio(new SolicitudCambioRequestDTO(7, DNI_BAJA, NUEVA, "x")));
    }

    @Test
    @DisplayName("CP-CU01-64: un rechazo no guarda ninguna solicitud ni cambia el estado de la cita (postcondición de fallo)")
    void unRechazoNoAlteraNada() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.FECHA_PASADA, "nuevaFechaHora", () -> solicitar(7, AHORA, "x"));

        assertEquals(List.of(), repositorio.solicitudes);
        assertEquals(List.of(), repositorio.eventos);
        assertEquals(EstadoCitaPaciente.PENDIENTE, repositorio.estadoDe(7));
    }

    @Test
    @DisplayName("CP-CU01-64: solicitar cambio con una petición nula → CAMPO_OBLIGATORIO (idCita)")
    void solicitarCambioConPeticionNula() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idCita", () -> servicio.solicitarCambio(null));
    }

    // ---- Cancelar (FA-03) ----

    @Test
    @DisplayName("CP-CU01-10: cancelar una cita PENDIENTE la deja CANCELADA, delega en CU13 con el motivo del paciente y libera el hueco (CA-06, DEC-089)")
    void cancelarCitaPendiente() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        RespuestaCitaDTO respuesta = servicio.cancelarCita(new CancelarCitaRequestDTO(7, DNI));

        assertTrue(respuesta.esExito());
        assertEquals(EstadoCitaPaciente.CANCELADA, respuesta.cita().estado());
        assertEquals("Cita anulada correctamente.", respuesta.mensaje());
        assertEquals(List.of("cancelarCita 7 Cancelada por el paciente"), citas.llamadas);
        assertEquals(List.of("liberarHueco 7"), repositorio.eventos);
    }

    @Test
    @DisplayName("CP-CU01-11: cancelar una cita CONFIRMADA la deja CANCELADA")
    void cancelarCitaConfirmada() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.CONFIRMADA));

        assertEquals(EstadoCitaPaciente.CANCELADA,
                servicio.cancelarCita(new CancelarCitaRequestDTO(7, DNI)).cita().estado());
    }

    @Test
    @DisplayName("CP-CU01-12: cancelar una cita con CAMBIO_SOLICITADO que empieza en ahora + 1 min la deja CANCELADA")
    void cancelarCitaConCambioSolicitadoAPuntoDeEmpezar() {
        repositorio.guardar(cita(7, DNI, AHORA.plusMinutes(1), EstadoCitaPaciente.CAMBIO_SOLICITADO));

        assertEquals(EstadoCitaPaciente.CANCELADA,
                servicio.cancelarCita(new CancelarCitaRequestDTO(7, DNI)).cita().estado());
    }

    @Test
    @DisplayName("CP-CU01-65: cancelar una cita ya CANCELADA → CITA_NO_MODIFICABLE y no se llama a CU13")
    void cancelarCitaCancelada() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.CANCELADA));

        assertError(CodigoError.CITA_NO_MODIFICABLE, null, () -> servicio.cancelarCita(new CancelarCitaRequestDTO(7, DNI)));
        assertEquals(List.of(), citas.llamadas);
    }

    @Test
    @DisplayName("CP-CU01-66: cancelar una cita FINALIZADA → CITA_NO_MODIFICABLE (RN-02)")
    void cancelarCitaFinalizada() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.FINALIZADA));

        assertError(CodigoError.CITA_NO_MODIFICABLE, null, () -> servicio.cancelarCita(new CancelarCitaRequestDTO(7, DNI)));
    }

    @Test
    @DisplayName("CP-CU01-67: cancelar una cita PENDIENTE que ya pasó → CITA_NO_MODIFICABLE (RN-03)")
    void cancelarCitaPasada() {
        repositorio.guardar(cita(7, DNI, AYER, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.CITA_NO_MODIFICABLE, null, () -> servicio.cancelarCita(new CancelarCitaRequestDTO(7, DNI)));
    }

    @Test
    @DisplayName("CP-CU01-68: cancelar la cita de otro paciente → CITA_NO_AUTORIZADA y no se cancela (RN-01)")
    void cancelarCitaAjena() {
        repositorio.guardar(cita(7, OTRO_DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));

        assertError(CodigoError.CITA_NO_AUTORIZADA, null, () -> servicio.cancelarCita(new CancelarCitaRequestDTO(7, DNI)));
        assertEquals(List.of(), citas.llamadas);
        assertEquals(List.of(), repositorio.eventos);
    }

    @Test
    @DisplayName("CP-CU01-69: cancelar una cita que no existe → CITA_NO_ENCONTRADA")
    void cancelarCitaInexistente() {
        assertError(CodigoError.CITA_NO_ENCONTRADA, null,
                () -> servicio.cancelarCita(new CancelarCitaRequestDTO(9999, DNI)));
    }

    @Test
    @DisplayName("CP-CU01-70: cancelar con un paciente de baja → PACIENTE_DE_BAJA")
    void cancelarConPacienteDeBaja() {
        assertError(CodigoError.PACIENTE_DE_BAJA, "dniPaciente",
                () -> servicio.cancelarCita(new CancelarCitaRequestDTO(7, DNI_BAJA)));
    }

    @Test
    @DisplayName("CP-CU01-71: si CU13 rechaza la cancelación, el error se propaga y no se libera el hueco")
    void cancelarCitaCuandoCu13Rechaza() {
        repositorio.guardar(cita(7, DNI, FUTURA, EstadoCitaPaciente.PENDIENTE));
        citas.error = new CitaException(CodigoError.CITA_NO_MODIFICABLE);

        assertError(CodigoError.CITA_NO_MODIFICABLE, null, () -> servicio.cancelarCita(new CancelarCitaRequestDTO(7, DNI)));

        assertEquals(List.of(), repositorio.eventos);
        assertEquals(EstadoCitaPaciente.PENDIENTE, repositorio.estadoDe(7));
    }

    @Test
    @DisplayName("CP-CU01-71: cancelar con una petición nula → CAMPO_OBLIGATORIO (idCita)")
    void cancelarConPeticionNula() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idCita", () -> servicio.cancelarCita(null));
        assertEquals(List.of(), citas.llamadas);
    }

    // ---- Auxiliares ----

    private RespuestaCitaDTO solicitar(long idCita, LocalDateTime nueva, String motivo) {
        return servicio.solicitarCambio(new SolicitudCambioRequestDTO(idCita, DNI, nueva, motivo));
    }

    private static CitaEntity cita(long id, String dni, LocalDateTime inicio, EstadoCitaPaciente estado) {
        return new CitaEntity(id, dni, inicio, ESPECIALIDAD, FACULTATIVO, estado);
    }

    private static void assertError(CodigoError codigo, String detalle, Executable accion) {
        CitaException e = assertThrows(CitaException.class, accion);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    /** Repositorio en memoria que respeta el contrato de {@link ICitaPacienteRepository}. */
    private static final class RepositorioSimulado implements ICitaPacienteRepository {
        final Map<Long, CitaEntity> citas = new HashMap<>();
        final List<SolicitudCambioEntity> solicitudes = new ArrayList<>();
        final List<String> eventos = new ArrayList<>();
        final List<String> consultasDisponibilidad = new ArrayList<>();
        boolean hayHueco = true;

        void guardar(CitaEntity cita) {
            citas.put(cita.getIdCita(), cita);
        }

        EstadoCitaPaciente estadoDe(long id) {
            return citas.get(id).getEstado();
        }

        @Override
        public List<CitaEntity> findByDniPacienteOrderByFechaHora(String dni) {
            return citas.values().stream()
                    .filter(c -> c.getDniPaciente().equalsIgnoreCase(dni))
                    .sorted(Comparator.comparing(CitaEntity::getFechaHora).thenComparingLong(CitaEntity::getIdCita))
                    .toList();
        }

        @Override
        public Optional<CitaEntity> findById(long idCita) {
            return Optional.ofNullable(citas.get(idCita));
        }

        @Override
        public boolean actualizarEstado(long idCita, EstadoCitaPaciente nuevoEstado) {
            eventos.add("actualizarEstado " + idCita + " " + nuevoEstado);
            return true;
        }

        @Override
        public boolean existeDisponibilidad(String especialidad, String facultativo, LocalDateTime fechaHora) {
            consultasDisponibilidad.add(especialidad + "|" + facultativo + "|" + fechaHora);
            return hayHueco;
        }

        @Override
        public SolicitudCambioEntity guardarSolicitudCambio(SolicitudCambioEntity solicitud) {
            eventos.add("guardarSolicitud " + solicitud.getIdCita());
            SolicitudCambioEntity conId = solicitud.conId(solicitudes.size() + 1L);
            solicitudes.add(conId);
            return conId;
        }

        @Override
        public void liberarHueco(long idCita) {
            eventos.add("liberarHueco " + idCita);
        }
    }

    /** Servicio de pacientes simulado: 12345678Z y X1234567L activos, 87654321X de baja. */
    private static final class PacientesSimulados implements IPacienteService {
        private final Map<String, EstadoPaciente> estados = Map.of(
                DNI, EstadoPaciente.ACTIVO,
                OTRO_DNI, EstadoPaciente.ACTIVO,
                DNI_BAJA, EstadoPaciente.BAJA);

        @Override
        public EstadoPaciente comprobar(String dni) {
            EstadoPaciente estado = estados.get(dni);
            if (estado == null) {
                throw new PacienteException(CodigoError.PACIENTE_NO_ENCONTRADO);
            }
            return estado;
        }

        @Override
        public Paciente alta(Paciente paciente) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Paciente buscar(String dni) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Paciente modificar(Paciente paciente) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Paciente baja(String dni) {
            throw new UnsupportedOperationException();
        }
    }

    /** Servicio de citas (CU13) simulado: solo importa {@code cancelarCita}. */
    private static final class CitasSimuladas implements ICitaService {
        final List<String> llamadas = new ArrayList<>();
        CitaException error;

        @Override
        public Cita cancelarCita(long id, String motivo) {
            if (error != null) {
                throw error;
            }
            llamadas.add("cancelarCita " + id + " " + motivo);
            return null;
        }

        @Override
        public Cita asignarCita(DatosCita datos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Cita> buscarCitas(String dni, LocalDate desde, LocalDate hasta,
                EstadoCita estado) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Cita reprogramarCita(long id, Integer idRecurso, LocalDateTime inicio,
                Integer duracionMinutos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<TipoPrueba> listarTiposPrueba() {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Recurso> listarRecursos() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Cita obtenerCita(long id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Cita marcarRealizada(long id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Cita marcarCancelada(long id, String motivo) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int cancelarCitasPendientes(String dni, String motivo) {
            throw new UnsupportedOperationException();
        }
    }
}

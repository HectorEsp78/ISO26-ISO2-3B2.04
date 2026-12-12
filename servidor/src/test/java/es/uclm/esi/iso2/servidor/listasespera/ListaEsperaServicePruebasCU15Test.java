package es.uclm.esi.iso2.servidor.listasespera;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.AltaListaEsperaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.AsignacionHuecoResponseDTO;
import es.uclm.esi.iso2.comun.dominio.AsignarHuecoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CambiarPrioridadRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CampoPaciente;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosCita;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.dominio.HuecoDisponibleDTO;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.ResultadoAgenda;
import es.uclm.esi.iso2.comun.dominio.RetirarEntradaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.agendas.IAgendaService;
import es.uclm.esi.iso2.servidor.citas.CitaException;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;
import es.uclm.esi.iso2.servidor.solicitudes.ISolicitudService;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU15 sobre {@link ListaEsperaService} (DEC-052), diseñadas con la skill
 * {@code pruebas-cu}: clases de equivalencia, valores límite y Each Use con aislamiento de casos
 * inválidos. Casos {@code CP-CU15-01} a {@code CP-CU15-45}.
 *
 * <p>Todas las dependencias (DAO, pacientes, solicitudes, citas y agendas) son dobles escritos a
 * mano, sin Mockito. El momento actual está fijado en el miércoles 2026-12-02 a las 10:00.</p>
 */
class ListaEsperaServicePruebasCU15Test {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 2, 10, 0);
    private static final LocalDate JUEVES = LocalDate.of(2026, 12, 3);
    private static final LocalDate SABADO = LocalDate.of(2026, 12, 5);

    private static final String ACTIVO = "12345678Z";
    private static final String OTRO_ACTIVO = "X1234567L";
    private static final String DE_BAJA = "87654321X";

    private DaoFalso dao;
    private PacientesFalsos pacientes;
    private SolicitudesFalsas solicitudes;
    private CitasFalsas citas;
    private AgendasFalsas agendas;
    private ListaEsperaService servicio;

    @BeforeEach
    void setUp() {
        dao = new DaoFalso();
        pacientes = new PacientesFalsos();
        solicitudes = new SolicitudesFalsas();
        citas = new CitasFalsas();
        agendas = new AgendasFalsas();
        servicio = new ListaEsperaService(dao, pacientes, solicitudes, citas, agendas, HOY);

        pacientes.estados.put(ACTIVO, EstadoPaciente.ACTIVO);
        pacientes.estados.put(OTRO_ACTIVO, EstadoPaciente.ACTIVO);
        pacientes.estados.put(DE_BAJA, EstadoPaciente.BAJA);
        solicitudes.anadir(45, ACTIVO, 5, Prioridad.URGENTE, EstadoSolicitud.PENDIENTE_DE_CITAR);
        solicitudes.anadir(46, OTRO_ACTIVO, 2, Prioridad.PREFERENTE, EstadoSolicitud.PENDIENTE_DE_CITAR);
        solicitudes.anadir(47, ACTIVO, 1, Prioridad.ORDINARIO, EstadoSolicitud.PENDIENTE_DE_CITAR);
        solicitudes.anadir(48, ACTIVO, 1, Prioridad.ORDINARIO, EstadoSolicitud.CITADA);
        solicitudes.anadir(49, DE_BAJA, 1, Prioridad.ORDINARIO, EstadoSolicitud.PENDIENTE_DE_CITAR);
    }

    // ---------------------------------------------------------------- 6.1 Consultar y filtrar

    @Test
    @DisplayName("CP-CU15-01: sin filtros (o filtro null) se devuelven todas las entradas ordenadas por prioridad y antigüedad (RN-04)")
    void listarSinFiltrosOrdenado() {
        dao.sembrar(Prioridad.ORDINARIO, AHORA.minusDays(3), 1, ACTIVO);
        dao.sembrar(Prioridad.URGENTE, AHORA.minusDays(1), 5, ACTIVO);
        dao.sembrar(Prioridad.URGENTE, AHORA.minusDays(2), 2, OTRO_ACTIVO);
        dao.sembrar(Prioridad.PREFERENTE, AHORA.minusDays(9), 1, ACTIVO);
        assertEquals(List.of(3L, 2L, 4L, 1L), ids(servicio.buscarEntradas(FiltroListaEsperaDTO.SIN_FILTROS)));
        assertEquals(List.of(3L, 2L, 4L, 1L), ids(servicio.buscarEntradas(null)));
    }

    @Test
    @DisplayName("CP-CU15-02: el filtro por tipo de prueba devuelve solo las entradas de ese tipo")
    void filtroPorTipo() {
        dao.sembrar(Prioridad.URGENTE, AHORA, 5, ACTIVO);
        dao.sembrar(Prioridad.URGENTE, AHORA, 2, ACTIVO);
        assertEquals(List.of(2L), ids(servicio.buscarEntradas(new FiltroListaEsperaDTO(2, null, null, null))));
    }

    @Test
    @DisplayName("CP-CU15-03: el filtro por prioridad devuelve solo las entradas de esa prioridad")
    void filtroPorPrioridad() {
        dao.sembrar(Prioridad.URGENTE, AHORA, 5, ACTIVO);
        dao.sembrar(Prioridad.ORDINARIO, AHORA, 5, ACTIVO);
        assertEquals(List.of(2L),
                ids(servicio.buscarEntradas(new FiltroListaEsperaDTO(null, Prioridad.ORDINARIO, null, null))));
    }

    @Test
    @DisplayName("CP-CU15-04: el filtro por estado devuelve solo las entradas en ese estado (EN_ESPERA, ASIGNADA y RETIRADA)")
    void filtroPorEstado() {
        dao.sembrar(Prioridad.URGENTE, AHORA, 5, ACTIVO);
        dao.sembrar(Prioridad.URGENTE, AHORA, 5, ACTIVO);
        dao.sembrar(Prioridad.URGENTE, AHORA, 5, ACTIVO);
        dao.reemplazar(2, e -> e.asignada(9, AHORA));
        dao.reemplazar(3, e -> e.retirada("Motivo", AHORA));
        assertEquals(List.of(1L), ids(servicio.buscarEntradas(
                new FiltroListaEsperaDTO(null, null, EstadoListaEspera.EN_ESPERA, null))));
        assertEquals(List.of(2L), ids(servicio.buscarEntradas(
                new FiltroListaEsperaDTO(null, null, EstadoListaEspera.ASIGNADA, null))));
        assertEquals(List.of(3L), ids(servicio.buscarEntradas(
                new FiltroListaEsperaDTO(null, null, EstadoListaEspera.RETIRADA, null))));
    }

    @Test
    @DisplayName("CP-CU15-05: el DNI del filtro se normaliza (espacios y minúsculas) antes de buscar")
    void filtroPorDniNormalizado() {
        dao.sembrar(Prioridad.URGENTE, AHORA, 5, ACTIVO);
        dao.sembrar(Prioridad.URGENTE, AHORA, 5, OTRO_ACTIVO);
        assertEquals(List.of(1L), ids(servicio.buscarEntradas(
                new FiltroListaEsperaDTO(null, null, null, " 12345678z "))));
        assertEquals(List.of(1L, 2L), ids(servicio.buscarEntradas(
                new FiltroListaEsperaDTO(null, null, null, "  "))));
    }

    @Test
    @DisplayName("CP-CU15-06: los filtros combinados se aplican a la vez (AND)")
    void filtrosCombinados() {
        dao.sembrar(Prioridad.URGENTE, AHORA, 5, ACTIVO);
        dao.sembrar(Prioridad.URGENTE, AHORA, 2, ACTIVO);
        dao.sembrar(Prioridad.ORDINARIO, AHORA, 5, ACTIVO);
        assertEquals(List.of(1L), ids(servicio.buscarEntradas(new FiltroListaEsperaDTO(
                5, Prioridad.URGENTE, EstadoListaEspera.EN_ESPERA, ACTIVO))));
    }

    @Test
    @DisplayName("CP-CU15-07: si ninguna entrada cumple el filtro el resultado es una lista vacía, sin error (FA-04)")
    void listarSinResultados() {
        dao.sembrar(Prioridad.URGENTE, AHORA, 5, ACTIVO);
        assertEquals(List.of(), servicio.buscarEntradas(new FiltroListaEsperaDTO(3, null, null, null)));
    }

    @Test
    @DisplayName("CP-CU15-08: un DNI con formato no válido se rechaza con CAMPO_NO_VALIDO en dniPaciente (FA-01)")
    void listarDniNoValido() {
        assertError(CodigoError.CAMPO_NO_VALIDO, "dniPaciente",
                () -> servicio.buscarEntradas(new FiltroListaEsperaDTO(null, null, null, "1234")));
    }

    // ---------------------------------------------------------------- 6.2 Registrar entrada

    @Test
    @DisplayName("CP-CU15-09: se registra una entrada URGENTE: queda EN_ESPERA, con la fecha del reloj y los datos de la solicitud")
    void registrarUrgente() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(46L, Prioridad.URGENTE, ""));
        assertEquals(Prioridad.URGENTE, e.prioridad());
        assertEquals(EstadoListaEspera.EN_ESPERA, e.estado());
        assertEquals(AHORA, e.fechaEntrada());
        assertEquals(46L, e.idSolicitud());
        assertEquals(OTRO_ACTIVO, e.dniPaciente());
        assertEquals(2, e.idTipoPrueba());
        assertTrue(e.id() > 0);
        assertEquals(1, dao.entradas.size());
    }

    @Test
    @DisplayName("CP-CU15-10: se registra una entrada PREFERENTE con la prioridad indicada aunque la solicitud sea otra")
    void registrarPreferente() {
        assertEquals(Prioridad.PREFERENTE,
                servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, Prioridad.PREFERENTE, "")).prioridad());
    }

    @Test
    @DisplayName("CP-CU15-11: se registra una entrada ORDINARIO con la prioridad indicada")
    void registrarOrdinario() {
        assertEquals(Prioridad.ORDINARIO,
                servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, Prioridad.ORDINARIO, "")).prioridad());
    }

    @Test
    @DisplayName("CP-CU15-12: sin prioridad se usa la de la solicitud; 500 caracteres de observaciones es el límite válido y se recorta con strip")
    void registrarPrioridadPorDefectoYObservacionesLimite() {
        String quinientos = "x".repeat(500);
        EntradaListaEspera e = servicio.registrarEntrada(
                new AltaListaEsperaRequestDTO(47L, null, " " + quinientos + " "));
        assertEquals(Prioridad.ORDINARIO, e.prioridad());
        assertEquals(quinientos, e.observaciones());
    }

    @Test
    @DisplayName("CP-CU15-13: sin identificador de solicitud se rechaza con CAMPO_OBLIGATORIO en idSolicitud (FA-01)")
    void registrarSinSolicitud() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idSolicitud",
                () -> servicio.registrarEntrada(new AltaListaEsperaRequestDTO(null, null, "")));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idSolicitud", () -> servicio.registrarEntrada(null));
    }

    @Test
    @DisplayName("CP-CU15-14: un identificador de solicitud 0 o negativo se rechaza con CAMPO_NO_VALIDO en idSolicitud")
    void registrarSolicitudNoPositiva() {
        assertError(CodigoError.CAMPO_NO_VALIDO, "idSolicitud",
                () -> servicio.registrarEntrada(new AltaListaEsperaRequestDTO(0L, null, "")));
        assertError(CodigoError.CAMPO_NO_VALIDO, "idSolicitud",
                () -> servicio.registrarEntrada(new AltaListaEsperaRequestDTO(-3L, null, "")));
    }

    @Test
    @DisplayName("CP-CU15-15: una solicitud que no existe se rechaza con SOLICITUD_NO_ENCONTRADA (FA-02)")
    void registrarSolicitudInexistente() {
        assertError(CodigoError.SOLICITUD_NO_ENCONTRADA, null,
                () -> servicio.registrarEntrada(new AltaListaEsperaRequestDTO(999L, null, "")));
    }

    @Test
    @DisplayName("CP-CU15-16: una solicitud que no está PENDIENTE_DE_CITAR se rechaza con SOLICITUD_NO_MODIFICABLE (FA-02, RN-02)")
    void registrarSolicitudNoPendiente() {
        assertError(CodigoError.SOLICITUD_NO_MODIFICABLE, null,
                () -> servicio.registrarEntrada(new AltaListaEsperaRequestDTO(48L, null, "")));
    }

    @Test
    @DisplayName("CP-CU15-17: si el paciente de la solicitud está de baja se rechaza con PACIENTE_DE_BAJA en dniPaciente (FA-02)")
    void registrarPacienteDeBaja() {
        assertError(CodigoError.PACIENTE_DE_BAJA, "dniPaciente",
                () -> servicio.registrarEntrada(new AltaListaEsperaRequestDTO(49L, null, "")));
        assertTrue(dao.entradas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU15-18: no se puede registrar dos veces la misma solicitud mientras esté EN_ESPERA (FA-03, RN-03)")
    void registrarDuplicada() {
        servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        assertError(CodigoError.ENTRADA_ESPERA_DUPLICADA, "45",
                () -> servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, "")));
        assertEquals(1, dao.entradas.size());
    }

    @Test
    @DisplayName("CP-CU15-18: una solicitud con una entrada RETIRADA anterior sí se puede volver a registrar (RN-03 solo bloquea EN_ESPERA)")
    void registrarTrasRetirada() {
        EntradaListaEspera primera = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        servicio.retirarEntrada(new RetirarEntradaRequestDTO(primera.id(), "Se retira"));
        EntradaListaEspera segunda = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        assertEquals(EstadoListaEspera.EN_ESPERA, segunda.estado());
    }

    @Test
    @DisplayName("CP-CU15-19: 501 caracteres de observaciones se rechazan con CAMPO_NO_VALIDO en observaciones (FA-01)")
    void registrarObservacionesDemasiadoLargas() {
        assertError(CodigoError.CAMPO_NO_VALIDO, "observaciones", () -> servicio.registrarEntrada(
                new AltaListaEsperaRequestDTO(45L, null, "x".repeat(501))));
        assertTrue(dao.entradas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU15-17: si CU12 no encuentra al paciente de la solicitud se propaga su código con detalle dniPaciente")
    void registrarPacienteInexistente() {
        solicitudes.anadir(60, "99999999R", 1, Prioridad.ORDINARIO, EstadoSolicitud.PENDIENTE_DE_CITAR);
        assertError(CodigoError.PACIENTE_NO_ENCONTRADO, "dniPaciente",
                () -> servicio.registrarEntrada(new AltaListaEsperaRequestDTO(60L, null, "")));
    }

    // ---------------------------------------------------------------- 6.3 Cambiar prioridad

    @Test
    @DisplayName("CP-CU15-20: cambiar la prioridad con un motivo de 1 carácter guarda el motivo y conserva la fecha de entrada (RN-05)")
    void cambiarPrioridad() {
        EntradaListaEspera original = dao.sembrar(Prioridad.ORDINARIO, AHORA.minusDays(4), 5, ACTIVO);
        EntradaListaEspera cambiada = servicio.cambiarPrioridad(
                new CambiarPrioridadRequestDTO(original.id(), Prioridad.URGENTE, "x"));
        assertEquals(Prioridad.URGENTE, cambiada.prioridad());
        assertEquals("x", cambiada.motivoCambioPrioridad());
        assertEquals(original.fechaEntrada(), cambiada.fechaEntrada());
        assertEquals(Prioridad.URGENTE, dao.entradas.get(original.id()).prioridad());
        assertEquals(EstadoListaEspera.EN_ESPERA, cambiada.estado());
    }

    @Test
    @DisplayName("CP-CU15-21: un motivo de 255 caracteres es válido (límite superior) y se recorta con strip")
    void cambiarPrioridadMotivoLimite() {
        EntradaListaEspera original = dao.sembrar(Prioridad.ORDINARIO, AHORA, 5, ACTIVO);
        String motivo = "m".repeat(255);
        assertEquals(motivo, servicio.cambiarPrioridad(
                new CambiarPrioridadRequestDTO(original.id(), Prioridad.PREFERENTE, " " + motivo + " ")).motivoCambioPrioridad());
    }

    @Test
    @DisplayName("CP-CU15-22: un motivo vacío o solo de espacios se rechaza con CAMPO_OBLIGATORIO en motivo (FA-05)")
    void cambiarPrioridadSinMotivo() {
        EntradaListaEspera e = dao.sembrar(Prioridad.ORDINARIO, AHORA, 5, ACTIVO);
        assertError(CodigoError.CAMPO_OBLIGATORIO, "motivo",
                () -> servicio.cambiarPrioridad(new CambiarPrioridadRequestDTO(e.id(), Prioridad.URGENTE, "")));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "motivo",
                () -> servicio.cambiarPrioridad(new CambiarPrioridadRequestDTO(e.id(), Prioridad.URGENTE, "   ")));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "motivo",
                () -> servicio.cambiarPrioridad(new CambiarPrioridadRequestDTO(e.id(), Prioridad.URGENTE, null)));
        assertEquals(Prioridad.ORDINARIO, dao.entradas.get(e.id()).prioridad());
    }

    @Test
    @DisplayName("CP-CU15-23: un motivo de 256 caracteres se rechaza con CAMPO_NO_VALIDO en motivo (límite superior + 1)")
    void cambiarPrioridadMotivoDemasiadoLargo() {
        EntradaListaEspera e = dao.sembrar(Prioridad.ORDINARIO, AHORA, 5, ACTIVO);
        assertError(CodigoError.CAMPO_NO_VALIDO, "motivo", () -> servicio.cambiarPrioridad(
                new CambiarPrioridadRequestDTO(e.id(), Prioridad.URGENTE, "m".repeat(256))));
    }

    @Test
    @DisplayName("CP-CU15-24: pedir la misma prioridad que ya tiene se rechaza con PRIORIDAD_SIN_CAMBIO (FA-05)")
    void cambiarPrioridadSinCambio() {
        EntradaListaEspera e = dao.sembrar(Prioridad.PREFERENTE, AHORA, 5, ACTIVO);
        assertError(CodigoError.PRIORIDAD_SIN_CAMBIO, null, () -> servicio.cambiarPrioridad(
                new CambiarPrioridadRequestDTO(e.id(), Prioridad.PREFERENTE, "Motivo")));
    }

    @Test
    @DisplayName("CP-CU15-25: sin nueva prioridad se rechaza con CAMPO_OBLIGATORIO en prioridad")
    void cambiarPrioridadNula() {
        EntradaListaEspera e = dao.sembrar(Prioridad.PREFERENTE, AHORA, 5, ACTIVO);
        assertError(CodigoError.CAMPO_OBLIGATORIO, "prioridad", () -> servicio.cambiarPrioridad(
                new CambiarPrioridadRequestDTO(e.id(), null, "Motivo")));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idEntrada", () -> servicio.cambiarPrioridad(null));
    }

    @Test
    @DisplayName("CP-CU15-26: una entrada que no existe se rechaza con ENTRADA_ESPERA_NO_ENCONTRADA (FA-06)")
    void cambiarPrioridadEntradaInexistente() {
        assertError(CodigoError.ENTRADA_ESPERA_NO_ENCONTRADA, null, () -> servicio.cambiarPrioridad(
                new CambiarPrioridadRequestDTO(999, Prioridad.URGENTE, "Motivo")));
    }

    @Test
    @DisplayName("CP-CU15-27: una entrada ASIGNADA o RETIRADA se rechaza con ENTRADA_ESPERA_NO_MODIFICABLE (FA-06, RN-09)")
    void cambiarPrioridadEntradaNoModificable() {
        dao.sembrar(Prioridad.PREFERENTE, AHORA, 5, ACTIVO);
        dao.sembrar(Prioridad.PREFERENTE, AHORA, 5, ACTIVO);
        dao.reemplazar(1, e -> e.asignada(9, AHORA));
        dao.reemplazar(2, e -> e.retirada("Motivo", AHORA));
        assertError(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE, null, () -> servicio.cambiarPrioridad(
                new CambiarPrioridadRequestDTO(1, Prioridad.URGENTE, "Motivo")));
        assertError(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE, null, () -> servicio.cambiarPrioridad(
                new CambiarPrioridadRequestDTO(2, Prioridad.URGENTE, "Motivo")));
    }

    @Test
    @DisplayName("CP-CU15-27: si la entrada deja de estar EN_ESPERA justo al guardar (otro usuario), se rechaza con ENTRADA_ESPERA_NO_MODIFICABLE")
    void cambiarPrioridadCarreraConOtroUsuario() {
        EntradaListaEspera e = dao.sembrar(Prioridad.ORDINARIO, AHORA, 5, ACTIVO);
        dao.rechazarActualizaciones = true;
        assertError(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE, null, () -> servicio.cambiarPrioridad(
                new CambiarPrioridadRequestDTO(e.id(), Prioridad.URGENTE, "Motivo")));
    }

    // ---------------------------------------------------------------- 6.4 Consultar huecos

    @Test
    @DisplayName("CP-CU15-28: en un día laborable sin agenda se ofrecen los huecos de 08:00 a 20:00 (DEC-044) menos los ocupados por citas PROGRAMADAS del recurso o del paciente (RN-06)")
    void huecosDescuentanCitas() {
        EntradaListaEspera e = dao.sembrar(Prioridad.URGENTE, AHORA, 2, ACTIVO); // ecografía, 30 min
        citas.programadas.add(cita(1, OTRO_ACTIVO, 2, 1, JUEVES.atTime(9, 0), 30));   // mismo recurso
        citas.programadas.add(cita(2, ACTIVO, 2, 2, JUEVES.atTime(10, 0), 30));       // mismo paciente, otro recurso
        citas.programadas.add(cita(3, OTRO_ACTIVO, 2, 2, JUEVES.atTime(11, 0), 30));  // otro recurso y otro paciente
        List<HuecoDisponibleDTO> huecos = servicio.consultarHuecos(e.id(), 1, JUEVES, JUEVES);
        assertEquals(22, huecos.size());
        assertFalse(contieneInicio(huecos, JUEVES.atTime(9, 0)));
        assertFalse(contieneInicio(huecos, JUEVES.atTime(10, 0)));
        assertTrue(contieneInicio(huecos, JUEVES.atTime(11, 0)));
        assertEquals(JUEVES.atTime(8, 0), huecos.get(0).inicio());
        assertEquals(JUEVES.atTime(8, 30), huecos.get(0).fin());
        assertEquals(30, huecos.get(0).duracionMinutos());
        assertEquals(1, huecos.get(0).idRecurso());
        assertEquals(JUEVES.atTime(19, 30), huecos.get(huecos.size() - 1).inicio());
    }

    @Test
    @DisplayName("CP-CU15-28: una cita CANCELADA no ocupa hueco")
    void huecosIgnoranCitasCanceladas() {
        EntradaListaEspera e = dao.sembrar(Prioridad.URGENTE, AHORA, 2, ACTIVO);
        citas.canceladas.add(new Cita(1, OTRO_ACTIVO, 2, 1, JUEVES.atTime(9, 0), 30, EstadoCita.CANCELADA, "x"));
        assertEquals(24, servicio.consultarHuecos(e.id(), 1, JUEVES, JUEVES).size());
    }

    @Test
    @DisplayName("CP-CU15-29: con desde = hasta (límite) se devuelven los huecos de ese único día; con varios días, los de todos los laborables")
    void huecosUnDiaYVariosDias() {
        EntradaListaEspera e = dao.sembrar(Prioridad.URGENTE, AHORA, 5, ACTIVO); // 45 min
        assertEquals(16, servicio.consultarHuecos(e.id(), 1, JUEVES, JUEVES).size());
        assertEquals(32, servicio.consultarHuecos(e.id(), 1, JUEVES, JUEVES.plusDays(1)).size());
    }

    @Test
    @DisplayName("CP-CU15-30: un sábado o domingo sin agenda no tiene huecos: lista vacía, sin error (FA-07)")
    void huecosFinDeSemana() {
        EntradaListaEspera e = dao.sembrar(Prioridad.URGENTE, AHORA, 2, ACTIVO);
        assertEquals(List.of(), servicio.consultarHuecos(e.id(), 1, SABADO, SABADO.plusDays(1)));
    }

    @Test
    @DisplayName("CP-CU15-28: con agenda abierta solo cuentan las franjas DISPONIBLES, no las BLOQUEADAS (CU14)")
    void huecosConAgendaAbierta() {
        EntradaListaEspera e = dao.sembrar(Prioridad.URGENTE, AHORA, 2, ACTIVO);
        agendas.agendas.add(agenda(1, JUEVES, EstadoAgenda.ABIERTA,
                franja(1, 8, 10, EstadoFranja.DISPONIBLE), franja(2, 10, 11, EstadoFranja.BLOQUEADA)));
        List<HuecoDisponibleDTO> huecos = servicio.consultarHuecos(e.id(), 1, JUEVES, JUEVES);
        assertEquals(List.of(JUEVES.atTime(8, 0), JUEVES.atTime(8, 30), JUEVES.atTime(9, 0), JUEVES.atTime(9, 30)),
                huecos.stream().map(HuecoDisponibleDTO::inicio).toList());
    }

    @Test
    @DisplayName("CP-CU15-30: con la agenda CERRADA no hay huecos ese día y no se aplica el horario provisional (DEC-044)")
    void huecosConAgendaCerrada() {
        EntradaListaEspera e = dao.sembrar(Prioridad.URGENTE, AHORA, 2, ACTIVO);
        agendas.agendas.add(agenda(1, JUEVES, EstadoAgenda.CERRADA, franja(1, 8, 20, EstadoFranja.DISPONIBLE)));
        assertEquals(List.of(), servicio.consultarHuecos(e.id(), 1, JUEVES, JUEVES));
    }

    @Test
    @DisplayName("CP-CU15-28: una franja que no es múltiplo de la duración solo ofrece los huecos completos que caben")
    void huecosFranjaNoMultiplo() {
        EntradaListaEspera e = dao.sembrar(Prioridad.URGENTE, AHORA, 2, ACTIVO);
        agendas.agendas.add(new Agenda(1, 1, JUEVES, LocalTime.of(8, 0), LocalTime.of(20, 0), EstadoAgenda.ABIERTA, "",
                List.of(new FranjaAgenda(1, LocalTime.of(8, 0), LocalTime.of(9, 10), EstadoFranja.DISPONIBLE, null))));
        assertEquals(2, servicio.consultarHuecos(e.id(), 1, JUEVES, JUEVES).size());
    }

    @Test
    @DisplayName("CP-CU15-28: el día de hoy solo se ofrecen huecos posteriores a la hora actual (10:00)")
    void huecosSoloFuturos() {
        EntradaListaEspera e = dao.sembrar(Prioridad.URGENTE, AHORA, 2, ACTIVO);
        List<HuecoDisponibleDTO> huecos = servicio.consultarHuecos(e.id(), 1, AHORA.toLocalDate(), AHORA.toLocalDate());
        assertEquals(AHORA.toLocalDate().atTime(10, 30), huecos.get(0).inicio());
        assertEquals(19, huecos.size());
    }

    @Test
    @DisplayName("CP-CU15-31: un recurso que no existe se rechaza con CAMPO_NO_VALIDO en idRecurso")
    void huecosRecursoInexistente() {
        EntradaListaEspera e = dao.sembrar(Prioridad.URGENTE, AHORA, 2, ACTIVO);
        assertError(CodigoError.CAMPO_NO_VALIDO, "idRecurso", () -> servicio.consultarHuecos(e.id(), 77, JUEVES, JUEVES));
    }

    @Test
    @DisplayName("CP-CU15-32: sin fecha desde o sin fecha hasta se rechaza con CAMPO_OBLIGATORIO")
    void huecosFechasNulas() {
        EntradaListaEspera e = dao.sembrar(Prioridad.URGENTE, AHORA, 2, ACTIVO);
        assertError(CodigoError.CAMPO_OBLIGATORIO, "desde", () -> servicio.consultarHuecos(e.id(), 1, null, JUEVES));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "hasta", () -> servicio.consultarHuecos(e.id(), 1, JUEVES, null));
    }

    @Test
    @DisplayName("CP-CU15-33: hasta anterior a desde se rechaza con CAMPO_NO_VALIDO en hasta (límite desde - 1 día)")
    void huecosRangoInvertido() {
        EntradaListaEspera e = dao.sembrar(Prioridad.URGENTE, AHORA, 2, ACTIVO);
        assertError(CodigoError.CAMPO_NO_VALIDO, "hasta",
                () -> servicio.consultarHuecos(e.id(), 1, JUEVES, JUEVES.minusDays(1)));
    }

    @Test
    @DisplayName("CP-CU15-26: consultar huecos de una entrada inexistente o no EN_ESPERA se rechaza igual que las demás operaciones (FA-06)")
    void huecosEntradaNoValida() {
        dao.sembrar(Prioridad.URGENTE, AHORA, 2, ACTIVO);
        dao.reemplazar(1, e -> e.retirada("Motivo", AHORA));
        assertError(CodigoError.ENTRADA_ESPERA_NO_ENCONTRADA, null, () -> servicio.consultarHuecos(99, 1, JUEVES, JUEVES));
        assertError(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE, null, () -> servicio.consultarHuecos(1, 1, JUEVES, JUEVES));
    }

    // ---------------------------------------------------------------- 6.4 Asignar hueco (RN-07)

    @Test
    @DisplayName("CP-CU15-34: asignar un hueco crea la cita con la solicitud, marca la entrada ASIGNADA y devuelve ambas (RN-07)")
    void asignarHueco() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        AsignacionHuecoResponseDTO r = servicio.asignarHueco(
                new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), 45));
        assertEquals(EstadoListaEspera.ASIGNADA, r.entrada().estado());
        assertEquals(Long.valueOf(r.cita().id()), r.entrada().idCitaAsignada());
        assertEquals(AHORA, r.entrada().fechaResolucion());
        assertEquals(EstadoListaEspera.ASIGNADA, dao.entradas.get(e.id()).estado());
        assertEquals(1, citas.pedidas.size());
        DatosCita datos = citas.pedidas.get(0);
        assertEquals(ACTIVO, datos.dniPaciente());
        assertEquals(Integer.valueOf(5), datos.idTipoPrueba());
        assertEquals(Integer.valueOf(1), datos.idRecurso());
        assertEquals(JUEVES.atTime(10, 0), datos.inicio());
        assertEquals(Integer.valueOf(45), datos.duracionMinutos());
        assertEquals(Long.valueOf(45), datos.idSolicitud());
        assertTrue(citas.canceladasPorCompensacion.isEmpty());
    }

    @Test
    @DisplayName("CP-CU15-35: sin duración se delega en CU13 la duración del tipo de prueba (se envía null)")
    void asignarHuecoDuracionPorDefecto() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        servicio.asignarHueco(new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), null));
        assertEquals(null, citas.pedidas.get(0).duracionMinutos());
    }

    @Test
    @DisplayName("CP-CU15-36: una duración 0 o negativa se rechaza con CAMPO_NO_VALIDO en duracionMinutos (límite 1 válido)")
    void asignarHuecoDuracionNoValida() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        assertError(CodigoError.CAMPO_NO_VALIDO, "duracionMinutos", () -> servicio.asignarHueco(
                new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), 0)));
        assertError(CodigoError.CAMPO_NO_VALIDO, "duracionMinutos", () -> servicio.asignarHueco(
                new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), -5)));
        assertEquals(EstadoListaEspera.EN_ESPERA, dao.entradas.get(e.id()).estado());
        servicio.asignarHueco(new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), 1));
    }

    @Test
    @DisplayName("CP-CU15-37/38/39/40: los errores de CU13 al crear la cita (fecha pasada, fuera de horario, solape de recurso o de paciente, FUERA_DE_AGENDA) se propagan con su código y la entrada sigue EN_ESPERA (FA-08)")
    void asignarHuecoErroresDeCitas() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        for (CodigoError codigo : List.of(CodigoError.FECHA_PASADA, CodigoError.FUERA_DE_HORARIO,
                CodigoError.SOLAPE_RECURSO, CodigoError.SOLAPE_PACIENTE, CodigoError.FUERA_DE_AGENDA)) {
            citas.fallo = new CitaException(codigo, "detalle");
            assertError(codigo, "detalle", () -> servicio.asignarHueco(
                    new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), 45)));
            assertEquals(EstadoListaEspera.EN_ESPERA, dao.entradas.get(e.id()).estado());
        }
        assertTrue(citas.canceladasPorCompensacion.isEmpty());
    }

    @Test
    @DisplayName("CP-CU15-41: si el paciente se da de baja antes de confirmar se rechaza con PACIENTE_DE_BAJA y no se crea ninguna cita (FA-09)")
    void asignarHuecoPacienteDeBajaAntesDeConfirmar() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        pacientes.estados.put(ACTIVO, EstadoPaciente.BAJA);
        assertError(CodigoError.PACIENTE_DE_BAJA, "dniPaciente", () -> servicio.asignarHueco(
                new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), 45)));
        assertTrue(citas.pedidas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU15-41: si la solicitud deja de estar pendiente antes de confirmar se rechaza con SOLICITUD_NO_MODIFICABLE y no se crea ninguna cita (FA-09)")
    void asignarHuecoSolicitudYaNoPendiente() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        solicitudes.anadir(45, ACTIVO, 5, Prioridad.URGENTE, EstadoSolicitud.CITADA);
        assertError(CodigoError.SOLICITUD_NO_MODIFICABLE, null, () -> servicio.asignarHueco(
                new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), 45)));
        assertTrue(citas.pedidas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU15-42: si no se puede marcar la entrada como ASIGNADA (carrera con otro usuario) se cancela la cita creada y se informa ENTRADA_ESPERA_NO_MODIFICABLE (atomicidad RN-07)")
    void asignarHuecoCompensaLaCitaSiLaEntradaYaNoEsModificable() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        dao.rechazarActualizaciones = true;
        assertError(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE, null, () -> servicio.asignarHueco(
                new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), 45)));
        assertEquals(List.of(300L), citas.canceladasPorCompensacion);
    }

    @Test
    @DisplayName("CP-CU15-42: si el DAO falla con una excepción al marcar la asignación también se cancela la cita y se relanza el error")
    void asignarHuecoCompensaLaCitaSiFallaElDao() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        dao.fallarAlAsignar = true;
        assertThrows(IllegalStateException.class, () -> servicio.asignarHueco(
                new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), 45)));
        assertEquals(List.of(300L), citas.canceladasPorCompensacion);
    }

    @Test
    @DisplayName("CP-CU15-42: si además falla la cancelación de la cita, el error original sigue siendo el que ve el usuario")
    void asignarHuecoFallaLaCompensacion() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        dao.rechazarActualizaciones = true;
        citas.falloAlCancelar = true;
        assertError(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE, null, () -> servicio.asignarHueco(
                new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), 45)));
    }

    @Test
    @DisplayName("CP-CU15-34: campos obligatorios al asignar: petición, recurso e inicio (CAMPO_OBLIGATORIO) y entrada válida (FA-06)")
    void asignarHuecoCamposObligatoriosYEntrada() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idEntrada", () -> servicio.asignarHueco(null));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idRecurso", () -> servicio.asignarHueco(
                new AsignarHuecoRequestDTO(e.id(), null, JUEVES.atTime(10, 0), 45)));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "inicio", () -> servicio.asignarHueco(
                new AsignarHuecoRequestDTO(e.id(), 1, null, 45)));
        assertError(CodigoError.ENTRADA_ESPERA_NO_ENCONTRADA, null, () -> servicio.asignarHueco(
                new AsignarHuecoRequestDTO(999, 1, JUEVES.atTime(10, 0), 45)));
    }

    // ---------------------------------------------------------------- 6.5 Retirar

    @Test
    @DisplayName("CP-CU15-43: retirar con motivo pasa la entrada a RETIRADA (baja lógica), guarda el motivo y la fecha, y no la borra (RN-08)")
    void retirar() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        EntradaListaEspera retirada = servicio.retirarEntrada(new RetirarEntradaRequestDTO(e.id(), "  No acude  "));
        assertEquals(EstadoListaEspera.RETIRADA, retirada.estado());
        assertEquals("No acude", retirada.motivoRetirada());
        assertEquals(AHORA, retirada.fechaResolucion());
        assertEquals(EstadoListaEspera.RETIRADA, dao.entradas.get(e.id()).estado());
        assertEquals(List.of(e.id()), ids(servicio.buscarEntradas(
                new FiltroListaEsperaDTO(null, null, EstadoListaEspera.RETIRADA, null))));
    }

    @Test
    @DisplayName("CP-CU15-43: un motivo de retirada de 255 caracteres es válido y de 256 se rechaza con CAMPO_NO_VALIDO (límites)")
    void retirarMotivoLimites() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        assertError(CodigoError.CAMPO_NO_VALIDO, "motivo",
                () -> servicio.retirarEntrada(new RetirarEntradaRequestDTO(e.id(), "m".repeat(256))));
        assertEquals("m".repeat(255),
                servicio.retirarEntrada(new RetirarEntradaRequestDTO(e.id(), "m".repeat(255))).motivoRetirada());
    }

    @Test
    @DisplayName("CP-CU15-44: retirar sin motivo (vacío, espacios o null) se rechaza con CAMPO_OBLIGATORIO en motivo (FA-10)")
    void retirarSinMotivo() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "motivo", () -> servicio.retirarEntrada(new RetirarEntradaRequestDTO(e.id(), "")));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "motivo", () -> servicio.retirarEntrada(new RetirarEntradaRequestDTO(e.id(), "  ")));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "motivo", () -> servicio.retirarEntrada(new RetirarEntradaRequestDTO(e.id(), null)));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idEntrada", () -> servicio.retirarEntrada(null));
        assertEquals(EstadoListaEspera.EN_ESPERA, dao.entradas.get(e.id()).estado());
    }

    @Test
    @DisplayName("CP-CU15-45: retirar una entrada inexistente, ya retirada o ya asignada se rechaza (FA-06, RN-09)")
    void retirarEntradaNoValida() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        servicio.retirarEntrada(new RetirarEntradaRequestDTO(e.id(), "Motivo"));
        assertError(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE, null,
                () -> servicio.retirarEntrada(new RetirarEntradaRequestDTO(e.id(), "Otra vez")));
        assertError(CodigoError.ENTRADA_ESPERA_NO_ENCONTRADA, null,
                () -> servicio.retirarEntrada(new RetirarEntradaRequestDTO(999, "Motivo")));
        EntradaListaEspera asignada = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(46L, null, ""));
        servicio.asignarHueco(new AsignarHuecoRequestDTO(asignada.id(), 1, JUEVES.atTime(9, 0), null));
        assertError(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE, null,
                () -> servicio.retirarEntrada(new RetirarEntradaRequestDTO(asignada.id(), "Motivo")));
    }

    @Test
    @DisplayName("CP-CU15-45: si la entrada deja de estar EN_ESPERA justo al retirarla (otro usuario), se rechaza con ENTRADA_ESPERA_NO_MODIFICABLE")
    void retirarCarreraConOtroUsuario() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, ""));
        dao.rechazarActualizaciones = true;
        assertError(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE, null,
                () -> servicio.retirarEntrada(new RetirarEntradaRequestDTO(e.id(), "Motivo")));
    }

    // ---------------------------------------------------------------- Auxiliares

    private static List<Long> ids(List<EntradaListaEspera> entradas) {
        return entradas.stream().map(EntradaListaEspera::id).toList();
    }

    private static boolean contieneInicio(List<HuecoDisponibleDTO> huecos, LocalDateTime inicio) {
        return huecos.stream().anyMatch(h -> h.inicio().equals(inicio));
    }

    private static Cita cita(long id, String dni, int tipo, int recurso, LocalDateTime inicio, int duracion) {
        return new Cita(id, dni, tipo, recurso, inicio, duracion, EstadoCita.PROGRAMADA, "");
    }

    private static FranjaAgenda franja(long id, int desde, int hasta, EstadoFranja estado) {
        return new FranjaAgenda(id, LocalTime.of(desde, 0), LocalTime.of(hasta, 0), estado,
                estado == EstadoFranja.BLOQUEADA ? "Mantenimiento" : null);
    }

    private static Agenda agenda(long id, LocalDate fecha, EstadoAgenda estado, FranjaAgenda... franjas) {
        return new Agenda(id, 1, fecha, LocalTime.of(8, 0), LocalTime.of(20, 0), estado, "", List.of(franjas));
    }

    private static void assertError(CodigoError codigo, String detalle, Runnable accion) {
        ListaEsperaException e = assertThrows(ListaEsperaException.class, accion::run);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    // ---------------------------------------------------------------- Dobles

    /** DAO en memoria; asigna identificadores desde 1 y respeta los filtros y el orden de {@code buscar}. */
    private static final class DaoFalso implements IListaEsperaDAO {
        final Map<Long, EntradaListaEspera> entradas = new LinkedHashMap<>();
        boolean rechazarActualizaciones;
        boolean fallarAlAsignar;
        private long ultimo;

        EntradaListaEspera sembrar(Prioridad prioridad, LocalDateTime fecha, int tipo, String dni) {
            long id = ++ultimo;
            EntradaListaEspera e = new EntradaListaEspera(id, 100 + id, dni, tipo, prioridad, fecha,
                    EstadoListaEspera.EN_ESPERA, "", "", null, null, "");
            entradas.put(id, e);
            return e;
        }

        void reemplazar(long id, java.util.function.UnaryOperator<EntradaListaEspera> cambio) {
            entradas.put(id, cambio.apply(entradas.get(id)));
        }

        @Override
        public List<EntradaListaEspera> buscar(FiltroListaEsperaDTO f) {
            return entradas.values().stream()
                    .filter(e -> f.idTipoPrueba() == null || e.idTipoPrueba() == f.idTipoPrueba())
                    .filter(e -> f.prioridad() == null || e.prioridad() == f.prioridad())
                    .filter(e -> f.estado() == null || e.estado() == f.estado())
                    .filter(e -> f.dniPaciente() == null || f.dniPaciente().isBlank()
                            || e.dniPaciente().equals(f.dniPaciente()))
                    .toList();
        }

        @Override
        public Optional<EntradaListaEspera> buscarPorId(long id) {
            return Optional.ofNullable(entradas.get(id));
        }

        @Override
        public boolean existeActivaPorSolicitud(long idSolicitud) {
            return entradas.values().stream().anyMatch(e -> e.idSolicitud() == idSolicitud && e.enEspera());
        }

        @Override
        public EntradaListaEspera crear(EntradaListaEspera entrada) {
            EntradaListaEspera guardada = entrada.conId(++ultimo);
            entradas.put(guardada.id(), guardada);
            return guardada;
        }

        @Override
        public boolean actualizarPrioridad(long id, Prioridad prioridad, String motivo) {
            if (rechazarActualizaciones) {
                return false;
            }
            reemplazar(id, e -> e.conPrioridad(prioridad, motivo));
            return true;
        }

        @Override
        public boolean marcarAsignada(long id, long idCita, LocalDateTime fecha) {
            if (fallarAlAsignar) {
                throw new IllegalStateException("fallo de base de datos simulado");
            }
            if (rechazarActualizaciones) {
                return false;
            }
            reemplazar(id, e -> e.asignada(idCita, fecha));
            return true;
        }

        @Override
        public boolean marcarRetirada(long id, String motivo, LocalDateTime fecha) {
            if (rechazarActualizaciones) {
                return false;
            }
            reemplazar(id, e -> e.retirada(motivo, fecha));
            return true;
        }
    }

    private static final class PacientesFalsos implements IPacienteService {
        final Map<String, EstadoPaciente> estados = new LinkedHashMap<>();

        @Override
        public EstadoPaciente comprobar(String dni) {
            EstadoPaciente estado = estados.get(dni);
            if (estado == null) {
                throw new PacienteException(CodigoError.PACIENTE_NO_ENCONTRADO, CampoPaciente.DNI);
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

    private static final class SolicitudesFalsas implements ISolicitudService {
        final Map<Long, Solicitud> porId = new LinkedHashMap<>();

        void anadir(long id, String dni, int tipo, Prioridad prioridad, EstadoSolicitud estado) {
            porId.put(id, new Solicitud(id, dni, "med1", tipo, "Indicación", "Justificación", prioridad,
                    AHORA.minusDays(1), estado, null));
        }

        @Override
        public Solicitud obtenerSolicitud(long id) {
            Solicitud s = porId.get(id);
            if (s == null) {
                throw new SolicitudException(CodigoError.SOLICITUD_NO_ENCONTRADA);
            }
            return s;
        }

        @Override
        public Solicitud crearSolicitud(String idMedico, DatosSolicitud datos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Solicitud> buscarSolicitudes(String idMedico, FiltroSolicitudes filtro) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Solicitud> solicitudesConCita(String idMedico, String dni) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Solicitud asignarCita(long idSolicitud, long idCita) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Solicitud marcarRealizada(long idSolicitud) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Solicitud marcarCancelada(long idSolicitud) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void desasignarCita(long idCita) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class CitasFalsas implements ICitaService {
        final List<Cita> programadas = new ArrayList<>();
        final List<Cita> canceladas = new ArrayList<>();
        final List<DatosCita> pedidas = new ArrayList<>();
        final List<Long> canceladasPorCompensacion = new ArrayList<>();
        CitaException fallo;
        boolean falloAlCancelar;

        @Override
        public List<TipoPrueba> listarTiposPrueba() {
            return List.of(new TipoPrueba(1, "Radiografía de tórax", 15), new TipoPrueba(2, "Ecografía abdominal", 30),
                    new TipoPrueba(5, "Resonancia magnética de rodilla", 45));
        }

        @Override
        public List<Recurso> listarRecursos() {
            return List.of(new Recurso(1, "Sala de rayos X 1"), new Recurso(2, "Ecógrafo 1"));
        }

        @Override
        public List<Cita> buscarCitas(String dni, LocalDate desde, LocalDate hasta, EstadoCita estado) {
            return estado == EstadoCita.PROGRAMADA ? List.copyOf(programadas) : List.copyOf(canceladas);
        }

        @Override
        public Cita asignarCita(DatosCita datos) {
            if (fallo != null) {
                throw fallo;
            }
            pedidas.add(datos);
            int duracion = datos.duracionMinutos() == null ? 30 : datos.duracionMinutos();
            return new Cita(300, datos.dniPaciente(), datos.idTipoPrueba(), datos.idRecurso(), datos.inicio(),
                    duracion, EstadoCita.PROGRAMADA, "");
        }

        @Override
        public Cita cancelarCita(long id, String motivo) {
            canceladasPorCompensacion.add(id);
            if (falloAlCancelar) {
                throw new IllegalStateException("no se puede cancelar");
            }
            return new Cita(id, ACTIVO, 5, 1, AHORA, 30, EstadoCita.CANCELADA, motivo);
        }

        @Override
        public Cita reprogramarCita(long id, Integer idRecurso, LocalDateTime inicio, Integer duracionMinutos) {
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

    private static final class AgendasFalsas implements IAgendaService {
        final List<Agenda> agendas = new ArrayList<>();

        @Override
        public List<Agenda> buscarAgendas(Integer idRecurso, LocalDate desde, LocalDate hasta) {
            return agendas.stream()
                    .filter(a -> idRecurso == null || a.idRecurso() == idRecurso)
                    .filter(a -> !a.fecha().isBefore(desde) && !a.fecha().isAfter(hasta))
                    .toList();
        }

        @Override
        public Agenda crearAgenda(DatosAgenda datos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Agenda buscarAgenda(Integer idRecurso, LocalDate fecha) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Agenda cerrarAgenda(long id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void eliminarAgenda(long id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Agenda anadirFranja(long idAgenda, DatosFranja datos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Agenda modificarFranja(long idAgenda, long idFranja, DatosFranja datos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Agenda bloquearFranja(long idAgenda, long idFranja, String motivo) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Agenda desbloquearFranja(long idAgenda, long idFranja) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Agenda> consultarDisponibilidad(Integer idRecurso, LocalDate desde, LocalDate hasta) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ResultadoAgenda comprobar(int idRecurso, LocalDateTime inicio, LocalDateTime fin) {
            throw new UnsupportedOperationException();
        }
    }
}

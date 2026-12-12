package es.uclm.esi.iso2.servidor.listasespera;

import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.AltaListaEsperaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AsignacionHuecoResponseDTO;
import es.uclm.esi.iso2.comun.dominio.AsignarHuecoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CambiarPrioridadRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DatosCita;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.dominio.HuecoDisponibleDTO;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.RetirarEntradaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloListasEspera;
import es.uclm.esi.iso2.servidor.agendas.IAgendaService;
import es.uclm.esi.iso2.servidor.citas.CitaException;
import es.uclm.esi.iso2.servidor.citas.CitaService;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;
import es.uclm.esi.iso2.servidor.solicitudes.ISolicitudService;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Reglas de negocio de CU15 (Administrar listas de espera).
 *
 * <p>Coordina {@link IPacienteService} (CU12), {@link ISolicitudService} (CU06),
 * {@link ICitaService} (CU13) e {@link IAgendaService} (CU14) sin modificar sus implementaciones.</p>
 */
public class ListaEsperaService implements IListaEsperaService {

    public static final int MAX_MOTIVO = 255;
    public static final int MAX_OBSERVACIONES = 500;

    private static final System.Logger LOG = System.getLogger(ListaEsperaService.class.getName());

    private final IListaEsperaDAO dao;
    private final IPacienteService pacientes;
    private final ISolicitudService solicitudes;
    private final ICitaService citas;
    private final IAgendaService agendas;
    private final Clock reloj;

    public ListaEsperaService(IListaEsperaDAO dao, IPacienteService pacientes, ISolicitudService solicitudes,
            ICitaService citas, IAgendaService agendas) {
        this(dao, pacientes, solicitudes, citas, agendas, Clock.systemDefaultZone());
    }

    public ListaEsperaService(IListaEsperaDAO dao, IPacienteService pacientes, ISolicitudService solicitudes,
            ICitaService citas, IAgendaService agendas, Clock reloj) {
        this.dao = dao;
        this.pacientes = pacientes;
        this.solicitudes = solicitudes;
        this.citas = citas;
        this.agendas = agendas;
        this.reloj = reloj;
    }

    @Override
    public List<EntradaListaEspera> buscarEntradas(FiltroListaEsperaDTO filtro) {
        FiltroListaEsperaDTO f = filtro == null ? FiltroListaEsperaDTO.SIN_FILTROS : filtro;
        String dni = f.dniPaciente() == null ? "" : Paciente.normalizarDni(f.dniPaciente());
        if (!dni.isEmpty() && !ValidadorPaciente.dniValido(dni)) {
            throw new ListaEsperaException(CodigoError.CAMPO_NO_VALIDO, ProtocoloListasEspera.CAMPO_DNI);
        }
        FiltroListaEsperaDTO normalizado = new FiltroListaEsperaDTO(
                f.idTipoPrueba(), f.prioridad(), f.estado(), dni.isEmpty() ? null : dni);
        return dao.buscar(normalizado).stream()
                .sorted(EntradaListaEspera.ORDEN_LISTA)
                .toList();
    }

    @Override
    public EntradaListaEspera registrarEntrada(AltaListaEsperaRequestDTO req) {
        if (req == null || req.idSolicitud() == null) {
            throw new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_SOLICITUD);
        }
        if (req.idSolicitud() <= 0) {
            throw new ListaEsperaException(CodigoError.CAMPO_NO_VALIDO, ProtocoloListasEspera.CAMPO_SOLICITUD);
        }
        String observaciones = req.observaciones().strip();
        if (observaciones.length() > MAX_OBSERVACIONES) {
            throw new ListaEsperaException(CodigoError.CAMPO_NO_VALIDO,
                    ProtocoloListasEspera.CAMPO_OBSERVACIONES);
        }
        Solicitud solicitud = obtenerSolicitudPendiente(req.idSolicitud());
        comprobarPacienteActivo(solicitud.dniPaciente());
        if (dao.existeActivaPorSolicitud(solicitud.id())) {
            throw new ListaEsperaException(CodigoError.ENTRADA_ESPERA_DUPLICADA, String.valueOf(solicitud.id()));
        }
        Prioridad prioridad = req.prioridad() == null ? solicitud.prioridad() : req.prioridad();
        EntradaListaEspera nueva = new EntradaListaEspera(0, solicitud.id(), solicitud.dniPaciente(),
                solicitud.idTipoPrueba(), prioridad, LocalDateTime.now(reloj), EstadoListaEspera.EN_ESPERA,
                "", "", null, null, observaciones);
        return dao.crear(nueva);
    }

    @Override
    public EntradaListaEspera cambiarPrioridad(CambiarPrioridadRequestDTO req) {
        if (req == null) {
            throw new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_ID);
        }
        EntradaListaEspera actual = entradaModificable(req.idEntrada());
        if (req.nuevaPrioridad() == null) {
            throw new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_PRIORIDAD);
        }
        String motivo = motivoObligatorio(req.motivo());
        if (req.nuevaPrioridad() == actual.prioridad()) {
            throw new ListaEsperaException(CodigoError.PRIORIDAD_SIN_CAMBIO);
        }
        if (!dao.actualizarPrioridad(actual.id(), req.nuevaPrioridad(), motivo)) {
            throw new ListaEsperaException(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE);
        }
        return actual.conPrioridad(req.nuevaPrioridad(), motivo);
    }

    @Override
    public List<HuecoDisponibleDTO> consultarHuecos(long idEntrada, int idRecurso, LocalDate desde, LocalDate hasta) {
        EntradaListaEspera entrada = entradaModificable(idEntrada);
        comprobarRecursoExiste(idRecurso);
        if (desde == null) {
            throw new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_DESDE);
        }
        if (hasta == null) {
            throw new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_HASTA);
        }
        if (hasta.isBefore(desde)) {
            throw new ListaEsperaException(CodigoError.CAMPO_NO_VALIDO, ProtocoloListasEspera.CAMPO_HASTA);
        }

        int duracion = duracionTipoPrueba(entrada.idTipoPrueba());
        // Se usa buscarAgendas en lugar de consultarDisponibilidad para distinguir días sin agenda
        // (respaldo DEC-044) de días con agenda CERRADA (0 huecos, DEC-117 y DEC-122).
        Map<LocalDate, Agenda> agendasPorDia = agendas == null
                ? Map.of()
                : agendas.buscarAgendas(idRecurso, desde, hasta).stream()
                        .collect(Collectors.toMap(Agenda::fecha, Function.identity(), (a, b) -> a));

        List<Cita> ocupadas = citas.buscarCitas(null, desde, hasta, EstadoCita.PROGRAMADA).stream()
                .filter(c -> c.idRecurso() == idRecurso || c.dniPaciente().equals(entrada.dniPaciente()))
                .toList();

        List<HuecoDisponibleDTO> huecos = new ArrayList<>();
        for (LocalDate dia = desde; !dia.isAfter(hasta); dia = dia.plusDays(1)) {
            Agenda agenda = agendasPorDia.get(dia);
            if (agenda != null) {
                if (!agenda.cerrada()) {
                    for (FranjaAgenda franja : agenda.franjas()) {
                        if (franja.disponible()) {
                            huecos.addAll(calcularHuecosEnFranja(idRecurso,
                                    dia.atTime(franja.inicio()), dia.atTime(franja.fin()),
                                    ocupadas, duracion));
                        }
                    }
                }
            } else if (esLaborable(dia)) {
                huecos.addAll(calcularHuecosEnFranja(idRecurso,
                        dia.atTime(CitaService.APERTURA), dia.atTime(CitaService.CIERRE),
                        ocupadas, duracion));
            }
        }
        return huecos;
    }

    @Override
    public AsignacionHuecoResponseDTO asignarHueco(AsignarHuecoRequestDTO req) {
        if (req == null) {
            throw new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_ID);
        }
        EntradaListaEspera entrada = entradaModificable(req.idEntrada());
        if (req.idRecurso() == null) {
            throw new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_RECURSO);
        }
        if (req.inicio() == null) {
            throw new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_INICIO);
        }
        if (req.duracionMinutos() != null && req.duracionMinutos() <= 0) {
            throw new ListaEsperaException(CodigoError.CAMPO_NO_VALIDO, ProtocoloListasEspera.CAMPO_DURACION);
        }
        // Revalida antes de citar (FA-09)
        obtenerSolicitudPendiente(entrada.idSolicitud());
        comprobarPacienteActivo(entrada.dniPaciente());

        // CitaService valida paciente (CU12), agenda/DEC-044 (CU14), solapes y enlaza solicitud -> CITADA (CU06, DEC-088).
        DatosCita datosCita = new DatosCita(entrada.dniPaciente(), entrada.idTipoPrueba(), req.idRecurso(),
                req.inicio(), req.duracionMinutos(), entrada.idSolicitud());
        Cita citaCreada;
        try {
            citaCreada = citas.asignarCita(datosCita);
        } catch (CitaException e) {
            throw new ListaEsperaException(e.codigo(), e.detalle());
        }

        LocalDateTime ahora = LocalDateTime.now(reloj);
        boolean actualizada;
        try {
            actualizada = dao.marcarAsignada(entrada.id(), citaCreada.id(), ahora);
        } catch (RuntimeException e) {
            compensarCita(citaCreada.id());
            throw e;
        }
        if (!actualizada) {
            compensarCita(citaCreada.id());
            throw new ListaEsperaException(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE);
        }
        return new AsignacionHuecoResponseDTO(entrada.asignada(citaCreada.id(), ahora), citaCreada);
    }

    @Override
    public EntradaListaEspera retirarEntrada(RetirarEntradaRequestDTO req) {
        if (req == null) {
            throw new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_ID);
        }
        EntradaListaEspera actual = entradaModificable(req.idEntrada());
        String motivo = motivoObligatorio(req.motivo());
        LocalDateTime ahora = LocalDateTime.now(reloj);
        if (!dao.marcarRetirada(actual.id(), motivo, ahora)) {
            throw new ListaEsperaException(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE);
        }
        return actual.retirada(motivo, ahora);
    }

    // ---- Cálculo de huecos ----

    private List<HuecoDisponibleDTO> calcularHuecosEnFranja(int idRecurso, LocalDateTime inicio,
            LocalDateTime fin, List<Cita> ocupadas, int duracion) {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<HuecoDisponibleDTO> huecos = new ArrayList<>();
        LocalDateTime cursor = inicio;
        while (!cursor.plusMinutes(duracion).isAfter(fin)) {
            LocalDateTime finHueco = cursor.plusMinutes(duracion);
            if (cursor.isAfter(ahora) && !haySolape(cursor, finHueco, ocupadas)) {
                huecos.add(new HuecoDisponibleDTO(idRecurso, cursor, finHueco, duracion));
            }
            cursor = cursor.plusMinutes(duracion);
        }
        return huecos;
    }

    private static boolean haySolape(LocalDateTime inicio, LocalDateTime fin, List<Cita> ocupadas) {
        return ocupadas.stream().anyMatch(c -> c.inicio().isBefore(fin) && inicio.isBefore(c.fin()));
    }

    // ---- Validaciones y compensación ----

    private EntradaListaEspera entradaModificable(long idEntrada) {
        EntradaListaEspera entrada = dao.buscarPorId(idEntrada)
                .orElseThrow(() -> new ListaEsperaException(CodigoError.ENTRADA_ESPERA_NO_ENCONTRADA));
        if (!entrada.enEspera()) {
            throw new ListaEsperaException(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE);
        }
        return entrada;
    }

    private Solicitud obtenerSolicitudPendiente(long idSolicitud) {
        Solicitud solicitud;
        try {
            solicitud = solicitudes.obtenerSolicitud(idSolicitud);
        } catch (SolicitudException e) {
            throw new ListaEsperaException(e.codigo(), e.detalle());
        }
        if (solicitud.estado() != EstadoSolicitud.PENDIENTE_DE_CITAR) {
            throw new ListaEsperaException(CodigoError.SOLICITUD_NO_MODIFICABLE);
        }
        return solicitud;
    }

    private void comprobarPacienteActivo(String dni) {
        EstadoPaciente estado;
        try {
            estado = pacientes.comprobar(dni);
        } catch (PacienteException e) {
            throw new ListaEsperaException(e.codigo(),
                    e.campo() == null ? null : ProtocoloListasEspera.CAMPO_DNI);
        }
        if (estado != EstadoPaciente.ACTIVO) {
            throw new ListaEsperaException(CodigoError.PACIENTE_DE_BAJA, ProtocoloListasEspera.CAMPO_DNI);
        }
    }

    private void comprobarRecursoExiste(int idRecurso) {
        boolean existe = citas.listarRecursos().stream().anyMatch(r -> r.id() == idRecurso);
        if (!existe) {
            throw new ListaEsperaException(CodigoError.CAMPO_NO_VALIDO, ProtocoloListasEspera.CAMPO_RECURSO);
        }
    }

    private int duracionTipoPrueba(int idTipoPrueba) {
        return citas.listarTiposPrueba().stream()
                .filter(t -> t.id() == idTipoPrueba)
                .mapToInt(TipoPrueba::duracionMinutos)
                .findFirst()
                .orElse(30);
    }

    private void compensarCita(long idCita) {
        try {
            citas.cancelarCita(idCita, "Conflicto concurrente en lista de espera");
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING,
                    "No se pudo cancelar la cita " + idCita + " al compensar un conflicto en lista de espera", e);
        }
    }

    private static String motivoObligatorio(String motivo) {
        String m = motivo == null ? "" : motivo.strip();
        if (m.isEmpty()) {
            throw new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_MOTIVO);
        }
        if (m.length() > MAX_MOTIVO) {
            throw new ListaEsperaException(CodigoError.CAMPO_NO_VALIDO, ProtocoloListasEspera.CAMPO_MOTIVO);
        }
        return m;
    }

    private static boolean esLaborable(LocalDate dia) {
        DayOfWeek dow = dia.getDayOfWeek();
        return dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY;
    }
}

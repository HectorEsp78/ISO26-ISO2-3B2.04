package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.AltaListaEsperaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AsignacionHuecoResponseDTO;
import es.uclm.esi.iso2.comun.dominio.AsignarHuecoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CambiarPrioridadRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.HuecoDisponibleDTO;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.RetirarEntradaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloListasEspera;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Servicio de listas de espera sin red ni base de datos (DEC-059).
 *
 * <p>Aplica las mismas reglas de negocio que el servidor (RN-02 a RN-09) usando el horario
 * provisional de DEC-044 (lunes a viernes de 08:00 a 20:00) y los catálogos de ejemplo de CU13.</p>
 */
public class ServicioListasEsperaEnMemoria implements IServicioListasEspera {

    public static final int MAX_MOTIVO = 255;
    public static final int MAX_OBSERVACIONES = 500;

    private final Map<String, EstadoPaciente> pacientes;
    private final Map<Long, Solicitud> solicitudes = new LinkedHashMap<>();
    private final Map<Long, EntradaListaEspera> entradas = new LinkedHashMap<>();
    private final Map<Long, Cita> citas = new LinkedHashMap<>();
    private final Clock reloj;
    private long ultimoIdEntrada = 100;
    private long ultimoIdCita = 200;

    public ServicioListasEsperaEnMemoria(Map<String, EstadoPaciente> pacientes,
            List<Solicitud> solicitudesIniciales, Clock reloj) {
        this.pacientes = new HashMap<>(pacientes);
        this.reloj = reloj;
        for (Solicitud s : solicitudesIniciales) {
            this.solicitudes.put(s.id(), s);
        }
    }

    /** Servicio precargado con pacientes, solicitudes pendientes, entradas en espera y una cita ocupada. */
    public static ServicioListasEsperaEnMemoria conDatosDeEjemplo() {
        return conDatosDeEjemplo(Clock.systemDefaultZone());
    }

    static ServicioListasEsperaEnMemoria conDatosDeEjemplo(Clock reloj) {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<Solicitud> solicitudes = List.of(
                new Solicitud(45, "12345678Z", "med1", 5, "Dolor agudo en rodilla", "Sospecha de rotura",
                        Prioridad.URGENTE, ahora.minusDays(3), EstadoSolicitud.PENDIENTE_DE_CITAR, null),
                new Solicitud(47, "X1234567L", "med1", 2, "Dolor abdominal", "Seguimiento clínico",
                        Prioridad.PREFERENTE, ahora.minusDays(2), EstadoSolicitud.PENDIENTE_DE_CITAR, null),
                new Solicitud(49, "12345678Z", "med2", 1, "Control rutinario", "Chequeo anual",
                        Prioridad.ORDINARIO, ahora.minusDays(1), EstadoSolicitud.PENDIENTE_DE_CITAR, null),
                new Solicitud(52, "X1234567L", "med1", 4, "Cefalea persistente", "Descartar lesión",
                        Prioridad.URGENTE, ahora.minusHours(5), EstadoSolicitud.PENDIENTE_DE_CITAR, null),
                new Solicitud(55, "12345678Z", "med2", 3, "Revisión preventiva", "Cribado",
                        Prioridad.PREFERENTE, ahora.minusHours(2), EstadoSolicitud.PENDIENTE_DE_CITAR, null),
                new Solicitud(56, "87654321X", "med1", 1, "Paciente dado de baja", "Prueba de baja",
                        Prioridad.ORDINARIO, ahora.minusHours(1), EstadoSolicitud.PENDIENTE_DE_CITAR, null));

        ServicioListasEsperaEnMemoria servicio = new ServicioListasEsperaEnMemoria(
                Map.of(
                        "12345678Z", EstadoPaciente.ACTIVO,
                        "X1234567L", EstadoPaciente.ACTIVO,
                        "87654321X", EstadoPaciente.BAJA),
                solicitudes,
                reloj);

        servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, Prioridad.URGENTE, "Paciente con dolor agudo"));
        servicio.registrarEntrada(new AltaListaEsperaRequestDTO(47L, Prioridad.PREFERENTE, "Preferir mañana"));
        servicio.registrarEntrada(new AltaListaEsperaRequestDTO(49L, Prioridad.ORDINARIO, ""));

        LocalDate dia = ServicioCitasEnMemoria.siguienteDiaLaborable(ahora.toLocalDate());
        Cita ocupada = new Cita(++servicio.ultimoIdCita, "X1234567L", 5, 5, dia.atTime(9, 0), 45,
                EstadoCita.PROGRAMADA, "");
        servicio.citas.put(ocupada.id(), ocupada);
        return servicio;
    }

    @Override
    public List<TipoPrueba> listarTiposPrueba() {
        return ServicioCitasEnMemoria.TIPOS_EJEMPLO;
    }

    @Override
    public List<Recurso> listarRecursos() {
        return ServicioCitasEnMemoria.RECURSOS_EJEMPLO;
    }

    @Override
    public synchronized List<EntradaListaEspera> buscarEntradas(FiltroListaEsperaDTO filtro) {
        FiltroListaEsperaDTO f = filtro == null ? FiltroListaEsperaDTO.SIN_FILTROS : filtro;
        String dni = f.dniPaciente() == null ? "" : Paciente.normalizarDni(f.dniPaciente());
        return entradas.values().stream()
                .filter(e -> f.idTipoPrueba() == null || e.idTipoPrueba() == f.idTipoPrueba())
                .filter(e -> f.prioridad() == null || e.prioridad() == f.prioridad())
                .filter(e -> f.estado() == null || e.estado() == f.estado())
                .filter(e -> dni.isEmpty() || e.dniPaciente().equals(dni))
                .sorted(EntradaListaEspera.ORDEN_LISTA)
                .toList();
    }

    @Override
    public synchronized EntradaListaEspera registrarEntrada(AltaListaEsperaRequestDTO req) {
        if (req == null || req.idSolicitud() == null) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_SOLICITUD);
        }
        if (req.idSolicitud() <= 0) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_NO_VALIDO, ProtocoloListasEspera.CAMPO_SOLICITUD);
        }
        String obs = req.observaciones().strip();
        if (obs.length() > MAX_OBSERVACIONES) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_NO_VALIDO,
                    ProtocoloListasEspera.CAMPO_OBSERVACIONES);
        }
        Solicitud sol = obtenerSolicitudPendiente(req.idSolicitud());
        comprobarPacienteActivo(sol.dniPaciente());
        boolean duplicada = entradas.values().stream()
                .anyMatch(e -> e.idSolicitud() == sol.id() && e.enEspera());
        if (duplicada) {
            throw new ExcepcionServicioListasEspera(CodigoError.ENTRADA_ESPERA_DUPLICADA,
                    String.valueOf(sol.id()));
        }
        Prioridad prioridad = req.prioridad() == null ? sol.prioridad() : req.prioridad();
        EntradaListaEspera nueva = new EntradaListaEspera(++ultimoIdEntrada, sol.id(), sol.dniPaciente(),
                sol.idTipoPrueba(), prioridad, LocalDateTime.now(reloj), EstadoListaEspera.EN_ESPERA,
                "", "", null, null, obs);
        entradas.put(nueva.id(), nueva);
        return nueva;
    }

    @Override
    public synchronized EntradaListaEspera cambiarPrioridad(CambiarPrioridadRequestDTO req) {
        if (req == null) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_ID);
        }
        EntradaListaEspera actual = entradaModificable(req.idEntrada());
        if (req.nuevaPrioridad() == null) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_OBLIGATORIO,
                    ProtocoloListasEspera.CAMPO_PRIORIDAD);
        }
        String motivo = motivoObligatorio(req.motivo());
        if (req.nuevaPrioridad() == actual.prioridad()) {
            throw new ExcepcionServicioListasEspera(CodigoError.PRIORIDAD_SIN_CAMBIO);
        }
        EntradaListaEspera actualizada = actual.conPrioridad(req.nuevaPrioridad(), motivo);
        entradas.put(actual.id(), actualizada);
        return actualizada;
    }

    @Override
    public synchronized List<HuecoDisponibleDTO> consultarHuecos(long idEntrada, int idRecurso,
            LocalDate desde, LocalDate hasta) {
        EntradaListaEspera entrada = entradaModificable(idEntrada);
        comprobarRecurso(idRecurso);
        if (desde == null) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_DESDE);
        }
        if (hasta == null) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_HASTA);
        }
        if (hasta.isBefore(desde)) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_NO_VALIDO, ProtocoloListasEspera.CAMPO_HASTA);
        }
        int duracion = duracionTipoPrueba(entrada.idTipoPrueba());
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<HuecoDisponibleDTO> huecos = new ArrayList<>();
        for (LocalDate dia = desde; !dia.isAfter(hasta); dia = dia.plusDays(1)) {
            if (esLaborable(dia)) {
                huecosEnDia(idRecurso, entrada.dniPaciente(), dia, duracion, ahora, huecos);
            }
        }
        return huecos;
    }

    @Override
    public synchronized AsignacionHuecoResponseDTO asignarHueco(AsignarHuecoRequestDTO req) {
        if (req == null) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_ID);
        }
        EntradaListaEspera entrada = entradaModificable(req.idEntrada());
        if (req.idRecurso() == null) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_RECURSO);
        }
        comprobarRecurso(req.idRecurso());
        if (req.inicio() == null) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_INICIO);
        }
        int duracion = req.duracionMinutos() == null
                ? duracionTipoPrueba(entrada.idTipoPrueba())
                : req.duracionMinutos();
        if (duracion <= 0) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_NO_VALIDO, ProtocoloListasEspera.CAMPO_DURACION);
        }

        Solicitud solicitud = obtenerSolicitudPendiente(entrada.idSolicitud());
        comprobarPacienteActivo(entrada.dniPaciente());

        LocalDateTime ahora = LocalDateTime.now(reloj);
        if (!req.inicio().isAfter(ahora)) {
            throw new ExcepcionServicioListasEspera(CodigoError.FECHA_PASADA, ProtocoloListasEspera.CAMPO_INICIO);
        }
        Cita candidata = new Cita(0, entrada.dniPaciente(), entrada.idTipoPrueba(), req.idRecurso(),
                req.inicio(), duracion, EstadoCita.PROGRAMADA, "");
        if (!ServicioCitasEnMemoria.dentroDeHorario(candidata)) {
            throw new ExcepcionServicioListasEspera(CodigoError.FUERA_DE_HORARIO, ProtocoloListasEspera.CAMPO_INICIO);
        }
        comprobarSolapes(candidata);

        Cita citaCreada = candidata.conId(++ultimoIdCita);
        citas.put(citaCreada.id(), citaCreada);
        solicitudes.put(solicitud.id(), new Solicitud(solicitud.id(), solicitud.dniPaciente(), solicitud.idMedico(),
                solicitud.idTipoPrueba(), solicitud.indicacionClinica(), solicitud.justificacion(),
                solicitud.prioridad(), solicitud.fechaSolicitud(), EstadoSolicitud.CITADA, citaCreada.id()));
        EntradaListaEspera asignada = entrada.asignada(citaCreada.id(), ahora);
        entradas.put(asignada.id(), asignada);
        return new AsignacionHuecoResponseDTO(asignada, citaCreada);
    }

    @Override
    public synchronized EntradaListaEspera retirarEntrada(RetirarEntradaRequestDTO req) {
        if (req == null) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_ID);
        }
        EntradaListaEspera actual = entradaModificable(req.idEntrada());
        String motivo = motivoObligatorio(req.motivo());
        EntradaListaEspera retirada = actual.retirada(motivo, LocalDateTime.now(reloj));
        entradas.put(actual.id(), retirada);
        return retirada;
    }

    /** Añade una cita de ejemplo o de prueba para simular ocupación del recurso o paciente. */
    public synchronized Cita anadirCitaExistente(Cita cita) {
        Cita guardada = cita.id() == 0 ? cita.conId(++ultimoIdCita) : cita;
        citas.put(guardada.id(), guardada);
        return guardada;
    }

    // ---- Auxiliares ----

    private EntradaListaEspera entradaModificable(long idEntrada) {
        EntradaListaEspera entrada = entradas.get(idEntrada);
        if (entrada == null) {
            throw new ExcepcionServicioListasEspera(CodigoError.ENTRADA_ESPERA_NO_ENCONTRADA);
        }
        if (!entrada.enEspera()) {
            throw new ExcepcionServicioListasEspera(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE);
        }
        return entrada;
    }

    private Solicitud obtenerSolicitudPendiente(long idSolicitud) {
        Solicitud sol = solicitudes.get(idSolicitud);
        if (sol == null) {
            throw new ExcepcionServicioListasEspera(CodigoError.SOLICITUD_NO_ENCONTRADA);
        }
        if (sol.estado() != EstadoSolicitud.PENDIENTE_DE_CITAR) {
            throw new ExcepcionServicioListasEspera(CodigoError.SOLICITUD_NO_MODIFICABLE);
        }
        return sol;
    }

    private void comprobarPacienteActivo(String dni) {
        EstadoPaciente estado = pacientes.get(dni);
        if (estado == null) {
            throw new ExcepcionServicioListasEspera(CodigoError.PACIENTE_NO_ENCONTRADO);
        }
        if (estado != EstadoPaciente.ACTIVO) {
            throw new ExcepcionServicioListasEspera(CodigoError.PACIENTE_DE_BAJA, ProtocoloListasEspera.CAMPO_DNI);
        }
    }

    private static void comprobarRecurso(int idRecurso) {
        if (ServicioCitasEnMemoria.RECURSOS_EJEMPLO.stream().noneMatch(r -> r.id() == idRecurso)) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_NO_VALIDO, ProtocoloListasEspera.CAMPO_RECURSO);
        }
    }

    private static int duracionTipoPrueba(int idTipoPrueba) {
        return ServicioCitasEnMemoria.TIPOS_EJEMPLO.stream()
                .filter(t -> t.id() == idTipoPrueba)
                .mapToInt(TipoPrueba::duracionMinutos)
                .findFirst()
                .orElse(30);
    }

    private static String motivoObligatorio(String motivo) {
        String m = motivo == null ? "" : motivo.strip();
        if (m.isEmpty()) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_OBLIGATORIO, ProtocoloListasEspera.CAMPO_MOTIVO);
        }
        if (m.length() > MAX_MOTIVO) {
            throw new ExcepcionServicioListasEspera(CodigoError.CAMPO_NO_VALIDO, ProtocoloListasEspera.CAMPO_MOTIVO);
        }
        return m;
    }

    private static boolean esLaborable(LocalDate dia) {
        DayOfWeek dow = dia.getDayOfWeek();
        return dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY;
    }

    private void huecosEnDia(int idRecurso, String dniPaciente, LocalDate dia, int duracion,
            LocalDateTime ahora, List<HuecoDisponibleDTO> destino) {
        LocalTime cursor = ServicioCitasEnMemoria.APERTURA;
        LocalTime cierre = ServicioCitasEnMemoria.CIERRE;
        while (!cursor.plusMinutes(duracion).isAfter(cierre)) {
            LocalDateTime inicio = dia.atTime(cursor);
            LocalDateTime fin = inicio.plusMinutes(duracion);
            if (inicio.isAfter(ahora) && libre(idRecurso, dniPaciente, inicio, fin)) {
                destino.add(new HuecoDisponibleDTO(idRecurso, inicio, fin, duracion));
            }
            cursor = cursor.plusMinutes(duracion);
        }
    }

    private boolean libre(int idRecurso, String dniPaciente, LocalDateTime inicio, LocalDateTime fin) {
        return citas.values().stream()
                .filter(c -> c.estado() == EstadoCita.PROGRAMADA)
                .filter(c -> c.idRecurso() == idRecurso || c.dniPaciente().equals(dniPaciente))
                .noneMatch(c -> c.inicio().isBefore(fin) && inicio.isBefore(c.fin()));
    }

    private void comprobarSolapes(Cita nueva) {
        Optional<Cita> conRecurso = citas.values().stream()
                .filter(c -> c.estado() == EstadoCita.PROGRAMADA && c.idRecurso() == nueva.idRecurso())
                .filter(nueva::solapaCon)
                .findFirst();
        if (conRecurso.isPresent()) {
            throw new ExcepcionServicioListasEspera(CodigoError.SOLAPE_RECURSO,
                    String.valueOf(conRecurso.get().id()));
        }
        Optional<Cita> conPaciente = citas.values().stream()
                .filter(c -> c.estado() == EstadoCita.PROGRAMADA && c.dniPaciente().equals(nueva.dniPaciente()))
                .filter(nueva::solapaCon)
                .findFirst();
        if (conPaciente.isPresent()) {
            throw new ExcepcionServicioListasEspera(CodigoError.SOLAPE_PACIENTE,
                    String.valueOf(conPaciente.get().id()));
        }
    }
}

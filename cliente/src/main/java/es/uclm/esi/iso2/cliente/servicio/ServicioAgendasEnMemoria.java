package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.EstadoAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Servicio de agendas sin red ni base de datos (como {@link ServicioCitasEnMemoria}, DEC-059).
 *
 * <p>Aplica las mismas reglas y devuelve los mismos errores que {@code AgendaService} del servidor
 * (DEC-119), así que sirve para las pruebas y para usar la pantalla sin servidor. Los datos se
 * pierden al cerrar el cliente.</p>
 */
public class ServicioAgendasEnMemoria implements ServicioAgendas {

    /** Longitud máxima de las observaciones de la agenda (DEC-118). */
    public static final int MAX_OBSERVACIONES = 500;
    /** Longitud máxima del motivo de bloqueo (DEC-118). */
    public static final int MAX_MOTIVO = 255;

    private final Map<Long, Agenda> agendas = new LinkedHashMap<>();
    private final Clock reloj;
    private long ultimoIdAgenda;
    private long ultimoIdFranja;

    public ServicioAgendasEnMemoria() {
        this(Clock.systemDefaultZone());
    }

    /** Permite fijar el momento actual en las pruebas. */
    public ServicioAgendasEnMemoria(Clock reloj) {
        this.reloj = reloj;
    }

    /**
     * Servicio con una agenda de ejemplo para el primer recurso en el siguiente día laborable,
     * con dos franjas disponibles y una bloqueada, para probar la pantalla.
     */
    public static ServicioAgendasEnMemoria conDatosDeEjemplo() {
        return conDatosDeEjemplo(Clock.systemDefaultZone());
    }

    static ServicioAgendasEnMemoria conDatosDeEjemplo(Clock reloj) {
        ServicioAgendasEnMemoria servicio = new ServicioAgendasEnMemoria(reloj);
        LocalDate dia = ServicioCitasEnMemoria.siguienteDiaLaborable(LocalDate.now(reloj));
        Agenda agenda = servicio.crear(new DatosAgenda(1, dia, LocalTime.of(8, 0), LocalTime.of(20, 0),
                "Agenda de ejemplo"));
        servicio.anadirFranja(agenda.id(), new DatosFranja(LocalTime.of(8, 0), LocalTime.of(9, 0),
                EstadoFranja.DISPONIBLE, ""));
        servicio.anadirFranja(agenda.id(), new DatosFranja(LocalTime.of(9, 0), LocalTime.of(10, 0),
                EstadoFranja.BLOQUEADA, "Reunión de servicio"));
        servicio.anadirFranja(agenda.id(), new DatosFranja(LocalTime.of(10, 0), LocalTime.of(12, 0),
                EstadoFranja.DISPONIBLE, ""));
        return servicio;
    }

    @Override
    public List<Recurso> listarRecursos() {
        return ServicioCitasEnMemoria.RECURSOS_EJEMPLO;
    }

    @Override
    public synchronized Agenda buscar(Integer idRecurso, LocalDate fecha) {
        int recurso = obligatorio(idRecurso, ProtocoloAgendas.CAMPO_RECURSO);
        LocalDate dia = obligatorio(fecha, ProtocoloAgendas.CAMPO_FECHA);
        return buscarPorRecursoYFecha(recurso, dia)
                .orElseThrow(() -> new ExcepcionServicioAgendas(CodigoError.AGENDA_NO_ENCONTRADA));
    }

    @Override
    public synchronized List<Agenda> buscarRango(Integer idRecurso, LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw noValido(ProtocoloAgendas.CAMPO_HASTA);
        }
        List<Agenda> encontradas = new ArrayList<>();
        for (Agenda agenda : agendas.values()) {
            if ((idRecurso == null || agenda.idRecurso() == idRecurso)
                    && (desde == null || !agenda.fecha().isBefore(desde))
                    && (hasta == null || !agenda.fecha().isAfter(hasta))) {
                encontradas.add(agenda);
            }
        }
        encontradas.sort(Comparator.comparing(Agenda::fecha).thenComparingLong(Agenda::id));
        return encontradas;
    }

    @Override
    public synchronized Agenda crear(DatosAgenda datos) {
        if (datos == null) {
            throw new ExcepcionServicioAgendas(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_RECURSO);
        }
        int idRecurso = obligatorio(datos.idRecurso(), ProtocoloAgendas.CAMPO_RECURSO);
        LocalDate fecha = obligatorio(datos.fecha(), ProtocoloAgendas.CAMPO_FECHA);
        LocalTime apertura = obligatorio(datos.apertura(), ProtocoloAgendas.CAMPO_APERTURA);
        LocalTime cierre = obligatorio(datos.cierre(), ProtocoloAgendas.CAMPO_CIERRE);

        if (!existeRecurso(idRecurso)) {
            throw noValido(ProtocoloAgendas.CAMPO_RECURSO);
        }
        if (fecha.isBefore(LocalDate.now(reloj))) {
            throw new ExcepcionServicioAgendas(CodigoError.FECHA_PASADA, ProtocoloAgendas.CAMPO_FECHA);
        }
        if (!apertura.isBefore(cierre)) {
            throw noValido(ProtocoloAgendas.CAMPO_APERTURA);
        }
        String observaciones = observaciones(datos.observaciones());
        if (buscarPorRecursoYFecha(idRecurso, fecha).isPresent()) {
            throw new ExcepcionServicioAgendas(CodigoError.AGENDA_YA_EXISTE);
        }
        Agenda agenda = new Agenda(++ultimoIdAgenda, idRecurso, fecha, apertura, cierre, EstadoAgenda.ABIERTA,
                observaciones, List.of());
        agendas.put(agenda.id(), agenda);
        return agenda;
    }

    @Override
    public synchronized Agenda cerrar(long id) {
        Agenda agenda = obtener(id);
        if (agenda.cerrada()) {
            throw new ExcepcionServicioAgendas(CodigoError.AGENDA_CERRADA);
        }
        Agenda cerrada = new Agenda(agenda.id(), agenda.idRecurso(), agenda.fecha(), agenda.apertura(),
                agenda.cierre(), EstadoAgenda.CERRADA, agenda.observaciones(), agenda.franjas());
        agendas.put(id, cerrada);
        return cerrada;
    }

    @Override
    public synchronized void eliminar(long id) {
        obtener(id);
        agendas.remove(id);
    }

    @Override
    public synchronized Agenda anadirFranja(long idAgenda, DatosFranja datos) {
        Agenda agenda = abierta(idAgenda);
        if (datos == null) {
            throw new ExcepcionServicioAgendas(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_INICIO);
        }
        LocalTime inicio = obligatorio(datos.inicio(), ProtocoloAgendas.CAMPO_INICIO);
        LocalTime fin = obligatorio(datos.fin(), ProtocoloAgendas.CAMPO_FIN);
        EstadoFranja estado = datos.estado() == null ? EstadoFranja.DISPONIBLE : datos.estado();
        String motivo = estado == EstadoFranja.BLOQUEADA ? motivoObligatorio(datos.motivoBloqueo()) : "";
        validarFranja(agenda, inicio, fin);
        FranjaAgenda nueva = new FranjaAgenda(0, inicio, fin, estado, motivo);
        if (haySolape(agenda, 0, nueva)) {
            throw new ExcepcionServicioAgendas(CodigoError.FRANJA_SOLAPADA);
        }
        FranjaAgenda guardada = new FranjaAgenda(++ultimoIdFranja, inicio, fin, estado, motivo);
        return guardar(agenda.conFranjas(conAnadida(agenda.franjas(), guardada)));
    }

    @Override
    public synchronized Agenda modificarFranja(long idAgenda, long idFranja, DatosFranja datos) {
        Agenda agenda = abierta(idAgenda);
        if (datos == null) {
            throw new ExcepcionServicioAgendas(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_INICIO);
        }
        FranjaAgenda actual = buscarFranja(agenda, idFranja)
                .orElseThrow(() -> new ExcepcionServicioAgendas(CodigoError.FRANJA_NO_ENCONTRADA));
        LocalTime inicio = datos.inicio() == null ? actual.inicio() : datos.inicio();
        LocalTime fin = datos.fin() == null ? actual.fin() : datos.fin();
        EstadoFranja estado = datos.estado() == null ? actual.estado() : datos.estado();
        String motivo;
        if (estado == EstadoFranja.BLOQUEADA) {
            String texto = datos.motivoBloqueo() == null ? actual.motivoBloqueo() : datos.motivoBloqueo();
            motivo = motivoObligatorio(texto);
        } else {
            motivo = "";
        }
        validarFranja(agenda, inicio, fin);
        FranjaAgenda nueva = new FranjaAgenda(idFranja, inicio, fin, estado, motivo);
        if (haySolape(agenda, idFranja, nueva)) {
            throw new ExcepcionServicioAgendas(CodigoError.FRANJA_SOLAPADA);
        }
        return guardar(agenda.conFranjas(conSustituida(agenda.franjas(), nueva)));
    }

    @Override
    public synchronized Agenda bloquearFranja(long idAgenda, long idFranja, String motivo) {
        Agenda agenda = abierta(idAgenda);
        FranjaAgenda actual = buscarFranja(agenda, idFranja)
                .orElseThrow(() -> new ExcepcionServicioAgendas(CodigoError.FRANJA_NO_ENCONTRADA));
        String m = motivoObligatorio(motivo);
        return guardar(agenda.conFranjas(conSustituida(agenda.franjas(),
                actual.conEstado(EstadoFranja.BLOQUEADA, m))));
    }

    @Override
    public synchronized Agenda desbloquearFranja(long idAgenda, long idFranja) {
        Agenda agenda = abierta(idAgenda);
        FranjaAgenda actual = buscarFranja(agenda, idFranja)
                .orElseThrow(() -> new ExcepcionServicioAgendas(CodigoError.FRANJA_NO_ENCONTRADA));
        return guardar(agenda.conFranjas(conSustituida(agenda.franjas(),
                actual.conEstado(EstadoFranja.DISPONIBLE, ""))));
    }

    @Override
    public synchronized List<Agenda> consultarDisponibilidad(Integer idRecurso, LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw noValido(ProtocoloAgendas.CAMPO_HASTA);
        }
        return buscarRango(idRecurso, desde, hasta).stream()
                .filter(agenda -> !agenda.cerrada())
                .map(agenda -> agenda.conFranjas(agenda.franjas().stream()
                        .filter(FranjaAgenda::disponible)
                        .toList()))
                .toList();
    }

    // ---- Auxiliares ----

    private Optional<Agenda> buscarPorRecursoYFecha(int idRecurso, LocalDate fecha) {
        return agendas.values().stream()
                .filter(agenda -> agenda.idRecurso() == idRecurso && agenda.fecha().equals(fecha))
                .findFirst();
    }

    private Agenda obtener(long id) {
        Agenda agenda = agendas.get(id);
        if (agenda == null) {
            throw new ExcepcionServicioAgendas(CodigoError.AGENDA_NO_ENCONTRADA);
        }
        return agenda;
    }

    private Agenda abierta(long id) {
        Agenda agenda = obtener(id);
        if (agenda.cerrada()) {
            throw new ExcepcionServicioAgendas(CodigoError.AGENDA_CERRADA);
        }
        return agenda;
    }

    private Agenda guardar(Agenda agenda) {
        agendas.put(agenda.id(), agenda);
        return agenda;
    }

    private static Optional<FranjaAgenda> buscarFranja(Agenda agenda, long idFranja) {
        return agenda.franjas().stream().filter(franja -> franja.id() == idFranja).findFirst();
    }

    private static List<FranjaAgenda> conAnadida(List<FranjaAgenda> franjas, FranjaAgenda nueva) {
        List<FranjaAgenda> copia = new ArrayList<>(franjas);
        copia.add(nueva);
        return copia;
    }

    private static List<FranjaAgenda> conSustituida(List<FranjaAgenda> franjas, FranjaAgenda nueva) {
        List<FranjaAgenda> copia = new ArrayList<>(franjas);
        for (int i = 0; i < copia.size(); i++) {
            if (copia.get(i).id() == nueva.id()) {
                copia.set(i, nueva);
                return copia;
            }
        }
        return copia;
    }

    private static boolean haySolape(Agenda agenda, long idFranjaExcluir, FranjaAgenda nueva) {
        return agenda.franjas().stream()
                .filter(franja -> franja.id() != idFranjaExcluir)
                .anyMatch(nueva::solapaCon);
    }

    private static void validarFranja(Agenda agenda, LocalTime inicio, LocalTime fin) {
        if (!inicio.isBefore(fin)) {
            throw noValido(ProtocoloAgendas.CAMPO_INICIO);
        }
        if (inicio.isBefore(agenda.apertura()) || fin.isAfter(agenda.cierre())) {
            throw noValido(ProtocoloAgendas.CAMPO_INICIO);
        }
    }

    private boolean existeRecurso(int idRecurso) {
        return listarRecursos().stream().anyMatch(recurso -> recurso.id() == idRecurso);
    }

    private static String observaciones(String texto) {
        String observaciones = texto == null ? "" : texto.strip();
        if (observaciones.length() > MAX_OBSERVACIONES) {
            throw noValido(ProtocoloAgendas.CAMPO_OBSERVACIONES);
        }
        return observaciones;
    }

    private static String motivoObligatorio(String motivo) {
        String m = motivo == null ? "" : motivo.strip();
        if (m.isEmpty()) {
            throw new ExcepcionServicioAgendas(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_MOTIVO);
        }
        if (m.length() > MAX_MOTIVO) {
            throw noValido(ProtocoloAgendas.CAMPO_MOTIVO);
        }
        return m;
    }

    private static <T> T obligatorio(T valor, String campo) {
        if (valor == null) {
            throw new ExcepcionServicioAgendas(CodigoError.CAMPO_OBLIGATORIO, campo);
        }
        return valor;
    }

    private static ExcepcionServicioAgendas noValido(String campo) {
        return new ExcepcionServicioAgendas(CodigoError.CAMPO_NO_VALIDO, campo);
    }
}

package es.uclm.esi.iso2.servidor.agendas;

import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.EstadoAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.dominio.ResultadoAgenda;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Reglas de negocio de las agendas (CU14, DEC-119).
 *
 * <p>La agenda es diaria y de un único recurso de CU13 (DEC-117). Las franjas se solapan si el
 * inicio de una es anterior al fin de la otra, igual que las citas (DEC-043).</p>
 */
public class AgendaService implements IAgendaService {

    /** Longitud máxima de las observaciones de la agenda (DEC-118). */
    public static final int MAX_OBSERVACIONES = 500;
    /** Longitud máxima del motivo de bloqueo (DEC-118). */
    public static final int MAX_MOTIVO = 255;

    private final AgendaDAO dao;
    private final Clock reloj;

    public AgendaService(AgendaDAO dao) {
        this(dao, Clock.systemDefaultZone());
    }

    /** Permite fijar el momento actual en las pruebas. */
    public AgendaService(AgendaDAO dao, Clock reloj) {
        this.dao = dao;
        this.reloj = reloj;
    }

    @Override
    public Agenda crearAgenda(DatosAgenda datos) {
        if (datos == null) {
            throw new AgendaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_RECURSO);
        }
        int idRecurso = obligatorio(datos.idRecurso(), ProtocoloAgendas.CAMPO_RECURSO);
        LocalDate fecha = obligatorio(datos.fecha(), ProtocoloAgendas.CAMPO_FECHA);
        LocalTime apertura = obligatorio(datos.apertura(), ProtocoloAgendas.CAMPO_APERTURA);
        LocalTime cierre = obligatorio(datos.cierre(), ProtocoloAgendas.CAMPO_CIERRE);

        if (!dao.existeRecurso(idRecurso)) {
            throw noValido(ProtocoloAgendas.CAMPO_RECURSO);
        }
        if (fecha.isBefore(LocalDate.now(reloj))) {
            throw new AgendaException(CodigoError.FECHA_PASADA, ProtocoloAgendas.CAMPO_FECHA);
        }
        if (!apertura.isBefore(cierre)) {
            throw noValido(ProtocoloAgendas.CAMPO_APERTURA);
        }
        String observaciones = observaciones(datos.observaciones());
        if (dao.buscarPorRecursoYFecha(idRecurso, fecha).isPresent()) {
            throw new AgendaException(CodigoError.AGENDA_YA_EXISTE);
        }
        return dao.crear(new Agenda(0, idRecurso, fecha, apertura, cierre, EstadoAgenda.ABIERTA,
                observaciones, List.of()));
    }

    @Override
    public Agenda buscarAgenda(Integer idRecurso, LocalDate fecha) {
        int recurso = obligatorio(idRecurso, ProtocoloAgendas.CAMPO_RECURSO);
        LocalDate dia = obligatorio(fecha, ProtocoloAgendas.CAMPO_FECHA);
        return dao.buscarPorRecursoYFecha(recurso, dia)
                .orElseThrow(() -> new AgendaException(CodigoError.AGENDA_NO_ENCONTRADA));
    }

    @Override
    public List<Agenda> buscarAgendas(Integer idRecurso, LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw noValido(ProtocoloAgendas.CAMPO_HASTA);
        }
        return dao.buscar(idRecurso, desde, hasta);
    }

    @Override
    public Agenda cerrarAgenda(long id) {
        Agenda agenda = obtener(id);
        if (agenda.cerrada()) {
            throw new AgendaException(CodigoError.AGENDA_CERRADA);
        }
        if (!dao.cambiarEstado(id, EstadoAgenda.CERRADA)) {
            throw new AgendaException(CodigoError.AGENDA_NO_ENCONTRADA);
        }
        return obtener(id);
    }

    @Override
    public void eliminarAgenda(long id) {
        obtener(id);
        if (!dao.borrar(id)) {
            throw new AgendaException(CodigoError.AGENDA_NO_ENCONTRADA);
        }
    }

    @Override
    public Agenda anadirFranja(long idAgenda, DatosFranja datos) {
        Agenda agenda = abierta(idAgenda);
        if (datos == null) {
            throw new AgendaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_INICIO);
        }
        FranjaAgenda nueva = nuevaFranja(agenda, datos);
        if (dao.haySolape(idAgenda, 0, nueva.inicio(), nueva.fin())) {
            throw new AgendaException(CodigoError.FRANJA_SOLAPADA);
        }
        dao.anadirFranja(idAgenda, nueva);
        return obtener(idAgenda);
    }

    @Override
    public Agenda modificarFranja(long idAgenda, long idFranja, DatosFranja datos) {
        Agenda agenda = abierta(idAgenda);
        if (datos == null) {
            throw new AgendaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_INICIO);
        }
        FranjaAgenda actual = dao.buscarFranja(idAgenda, idFranja)
                .orElseThrow(() -> new AgendaException(CodigoError.FRANJA_NO_ENCONTRADA));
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
        if (dao.haySolape(idAgenda, idFranja, inicio, fin)) {
            throw new AgendaException(CodigoError.FRANJA_SOLAPADA);
        }
        if (!dao.modificarFranja(idAgenda, nueva)) {
            throw new AgendaException(CodigoError.FRANJA_NO_ENCONTRADA);
        }
        return obtener(idAgenda);
    }

    @Override
    public Agenda bloquearFranja(long idAgenda, long idFranja, String motivo) {
        abierta(idAgenda);
        FranjaAgenda actual = dao.buscarFranja(idAgenda, idFranja)
                .orElseThrow(() -> new AgendaException(CodigoError.FRANJA_NO_ENCONTRADA));
        String m = motivoObligatorio(motivo);
        if (!dao.modificarFranja(idAgenda, actual.conEstado(EstadoFranja.BLOQUEADA, m))) {
            throw new AgendaException(CodigoError.FRANJA_NO_ENCONTRADA);
        }
        return obtener(idAgenda);
    }

    @Override
    public Agenda desbloquearFranja(long idAgenda, long idFranja) {
        abierta(idAgenda);
        FranjaAgenda actual = dao.buscarFranja(idAgenda, idFranja)
                .orElseThrow(() -> new AgendaException(CodigoError.FRANJA_NO_ENCONTRADA));
        if (!dao.modificarFranja(idAgenda, actual.conEstado(EstadoFranja.DISPONIBLE, ""))) {
            throw new AgendaException(CodigoError.FRANJA_NO_ENCONTRADA);
        }
        return obtener(idAgenda);
    }

    @Override
    public List<Agenda> consultarDisponibilidad(Integer idRecurso, LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw noValido(ProtocoloAgendas.CAMPO_HASTA);
        }
        return dao.buscar(idRecurso, desde, hasta).stream()
                .filter(agenda -> !agenda.cerrada())
                .map(agenda -> agenda.conFranjas(agenda.franjas().stream()
                        .filter(FranjaAgenda::disponible)
                        .toList()))
                .toList();
    }

    @Override
    public ResultadoAgenda comprobar(int idRecurso, LocalDateTime inicio, LocalDateTime fin) {
        if (inicio == null || fin == null) {
            return ResultadoAgenda.SIN_AGENDA;
        }
        LocalDate fecha = inicio.toLocalDate();
        Optional<Agenda> encontrada = dao.buscarPorRecursoYFecha(idRecurso, fecha);
        if (encontrada.isEmpty()) {
            return ResultadoAgenda.SIN_AGENDA;
        }
        Agenda agenda = encontrada.get();
        if (agenda.cerrada() || !fin.toLocalDate().equals(fecha)) {
            return ResultadoAgenda.NO_DISPONIBLE;
        }
        return agenda.franjaQueContiene(inicio.toLocalTime(), fin.toLocalTime()).isPresent()
                ? ResultadoAgenda.DISPONIBLE
                : ResultadoAgenda.NO_DISPONIBLE;
    }

    // ---- Auxiliares ----

    private Agenda obtener(long id) {
        return dao.buscarPorId(id).orElseThrow(() -> new AgendaException(CodigoError.AGENDA_NO_ENCONTRADA));
    }

    private Agenda abierta(long id) {
        Agenda agenda = obtener(id);
        if (agenda.cerrada()) {
            throw new AgendaException(CodigoError.AGENDA_CERRADA);
        }
        return agenda;
    }

    private static FranjaAgenda nuevaFranja(Agenda agenda, DatosFranja datos) {
        LocalTime inicio = obligatorio(datos.inicio(), ProtocoloAgendas.CAMPO_INICIO);
        LocalTime fin = obligatorio(datos.fin(), ProtocoloAgendas.CAMPO_FIN);
        EstadoFranja estado = datos.estado() == null ? EstadoFranja.DISPONIBLE : datos.estado();
        String motivo = estado == EstadoFranja.BLOQUEADA ? motivoObligatorio(datos.motivoBloqueo()) : "";
        validarFranja(agenda, inicio, fin);
        return new FranjaAgenda(0, inicio, fin, estado, motivo);
    }

    private static void validarFranja(Agenda agenda, LocalTime inicio, LocalTime fin) {
        if (!inicio.isBefore(fin)) {
            throw noValido(ProtocoloAgendas.CAMPO_INICIO);
        }
        if (inicio.isBefore(agenda.apertura()) || fin.isAfter(agenda.cierre())) {
            throw noValido(ProtocoloAgendas.CAMPO_INICIO);
        }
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
            throw new AgendaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_MOTIVO);
        }
        if (m.length() > MAX_MOTIVO) {
            throw noValido(ProtocoloAgendas.CAMPO_MOTIVO);
        }
        return m;
    }

    private static <T> T obligatorio(T valor, String campo) {
        if (valor == null) {
            throw new AgendaException(CodigoError.CAMPO_OBLIGATORIO, campo);
        }
        return valor;
    }

    private static AgendaException noValido(String campo) {
        return new AgendaException(CodigoError.CAMPO_NO_VALIDO, campo);
    }
}

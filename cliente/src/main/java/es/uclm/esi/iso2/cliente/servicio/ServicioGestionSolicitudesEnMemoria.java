package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorSolicitud;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloGestionSolicitudes;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Servicio de CU08 sin red ni base de datos (DEC-059 y DEC-124).
 *
 * <p>Aplica las mismas reglas y devuelve los mismos errores que el servidor: una solicitud de otro
 * médico se trata como inexistente (RN-01), solo se cancelan las {@code PENDIENTE_DE_CITAR} y
 * {@code CITADA} (RN-03) y, al cancelar una citada, su cita pasa a {@code CANCELADA} con el motivo
 * de RN-04, o se rechaza con {@code CITA_NO_MODIFICABLE} si ya ha empezado. Sirve para las pruebas y
 * para usar la interfaz sin servidor; los datos se pierden al cerrar el cliente.</p>
 */
public class ServicioGestionSolicitudesEnMemoria implements ServicioGestionSolicitudes {

    private final Clock reloj;
    private final ValidadorSolicitud validador = new ValidadorSolicitud();
    private final Map<Integer, String> tipos = new LinkedHashMap<>();
    private final Map<Integer, String> recursos = new LinkedHashMap<>();
    private final Map<Long, Solicitud> solicitudes = new LinkedHashMap<>();
    private final Map<Long, Cita> citas = new LinkedHashMap<>();

    public ServicioGestionSolicitudesEnMemoria() {
        this(Clock.systemDefaultZone());
    }

    public ServicioGestionSolicitudesEnMemoria(Clock reloj) {
        this.reloj = reloj;
        tipos.put(1, "Radiografía de tórax");
        tipos.put(2, "Ecografía abdominal");
        tipos.put(3, "Mamografía");
        tipos.put(4, "TAC craneal");
        tipos.put(5, "Resonancia magnética de rodilla");
        // Mismos recursos que 02_datos.sql
        recursos.put(1, "Sala de rayos X 1");
        recursos.put(2, "Ecógrafo 1");
        recursos.put(3, "Mamógrafo 1");
        recursos.put(4, "TAC 1");
        recursos.put(5, "Resonancia 1");
    }

    /**
     * Servicio con solicitudes de ejemplo del médico indicado, una en cada estado salvo
     * {@code CANCELADA}, y una de otro médico que no debe verse (RN-01).
     */
    public static ServicioGestionSolicitudesEnMemoria conDatosDeEjemplo(String idMedico) {
        ServicioGestionSolicitudesEnMemoria s = new ServicioGestionSolicitudesEnMemoria();
        LocalDateTime hoy = s.ahora().truncatedTo(ChronoUnit.DAYS);
        String medico = s.validador.normalizar(idMedico);
        s.anadirCita(new Cita(1, "X1234567L", 2, 2, hoy.plusDays(5).with(LocalTime.of(9, 30)), 30,
                EstadoCita.PROGRAMADA, ""));
        s.anadirCita(new Cita(2, "12345678Z", 4, 4, hoy.minusDays(1).with(LocalTime.of(12, 0)), 30,
                EstadoCita.REALIZADA, ""));
        s.anadirSolicitud(new Solicitud(1, "12345678Z", medico, 1, "Dolor torácico", "Descartar neumonía",
                Prioridad.URGENTE, hoy.minusDays(5).withHour(9), EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        s.anadirSolicitud(new Solicitud(2, "X1234567L", medico, 2, "Dolor abdominal persistente",
                "Descartar litiasis biliar", Prioridad.PREFERENTE, hoy.minusDays(5).withHour(10).withMinute(30),
                EstadoSolicitud.CITADA, 1L));
        s.anadirSolicitud(new Solicitud(3, "12345678Z", medico, 4, "Cefalea brusca", "Descartar hemorragia",
                Prioridad.ORDINARIO, hoy.minusDays(4).withHour(12).withMinute(15), EstadoSolicitud.REALIZADA, 2L));
        s.anadirSolicitud(new Solicitud(4, "12345678Z", medico.equals("medico2") ? "medico3" : "medico2", 3,
                "Control anual", "Cribado", Prioridad.ORDINARIO, hoy.minusDays(3).withHour(11),
                EstadoSolicitud.PENDIENTE_DE_CITAR, null));
        return s;
    }

    /** Añade o sustituye una solicitud (útil para preparar las pruebas). */
    public synchronized void anadirSolicitud(Solicitud solicitud) {
        solicitudes.put(solicitud.id(), solicitud);
    }

    /** Añade o sustituye una cita (útil para preparar las pruebas). */
    public synchronized void anadirCita(Cita cita) {
        citas.put(cita.id(), cita);
    }

    /** Cita guardada con ese identificador, o vacío (útil para comprobar la cancelación). */
    public synchronized Optional<Cita> cita(long id) {
        return Optional.ofNullable(citas.get(id));
    }

    @Override
    public synchronized List<TipoPrueba> listarTiposPrueba() {
        return tipos.entrySet().stream()
                .map(t -> new TipoPrueba(t.getKey(), t.getValue(), 30, "", false, false, true))
                .toList();
    }

    @Override
    public synchronized List<Solicitud> buscar(String idMedico, FiltroSolicitudes filtro) {
        String medico = medicoValido(idMedico);
        FiltroSolicitudes f = filtro == null ? FiltroSolicitudes.SIN_FILTROS : filtro;
        if (f.desde() != null && f.hasta() != null && f.hasta().isBefore(f.desde())) {
            throw new ExcepcionServicioSolicitudes(CodigoError.CAMPO_NO_VALIDO, ProtocoloSolicitudes.CAMPO_HASTA,
                    null);
        }
        String dni = f.dniPaciente() == null ? "" : Paciente.normalizarDni(f.dniPaciente());
        return solicitudes.values().stream()
                .filter(s -> s.idMedico().equals(medico))
                .filter(s -> dni.isEmpty() || s.dniPaciente().equals(dni))
                .filter(s -> f.estado() == null || s.estado() == f.estado())
                .filter(s -> f.desde() == null || !s.fechaSolicitud().toLocalDate().isBefore(f.desde()))
                .filter(s -> f.hasta() == null || !s.fechaSolicitud().toLocalDate().isAfter(f.hasta()))
                .sorted(Comparator.comparing(Solicitud::fechaSolicitud).thenComparingLong(Solicitud::id))
                .toList();
    }

    @Override
    public synchronized DetalleSolicitud obtenerDetalle(String idMedico, long idSolicitud) {
        Solicitud solicitud = solicitudPropia(idMedico, idSolicitud);
        String nombreTipo = tipos.getOrDefault(solicitud.idTipoPrueba(), "");
        Cita cita = solicitud.idCita() == null ? null : citas.get(solicitud.idCita());
        if (cita == null) {
            return DetalleSolicitud.sinCita(solicitud, nombreTipo);
        }
        return new DetalleSolicitud(solicitud, nombreTipo, cita, recursos.getOrDefault(cita.idRecurso(), ""));
    }

    @Override
    public synchronized Solicitud cancelar(String idMedico, long idSolicitud) {
        Solicitud s = solicitudPropia(idMedico, idSolicitud);
        if (s.estado() != EstadoSolicitud.PENDIENTE_DE_CITAR && s.estado() != EstadoSolicitud.CITADA) {
            throw new ExcepcionServicioSolicitudes(CodigoError.SOLICITUD_NO_MODIFICABLE);
        }
        if (s.estado() == EstadoSolicitud.CITADA && s.idCita() != null) {
            Cita cita = citas.get(s.idCita());
            if (cita == null || cita.estado() != EstadoCita.PROGRAMADA || !cita.inicio().isAfter(ahora())) {
                throw new ExcepcionServicioSolicitudes(CodigoError.CITA_NO_MODIFICABLE);
            }
            citas.put(cita.id(), cita.conEstado(EstadoCita.CANCELADA, ProtocoloGestionSolicitudes.MOTIVO_CANCELACION));
        }
        // Como en el servidor, la solicitud queda sin cita al cancelarse la cita (DEC-089).
        Solicitud cancelada = new Solicitud(s.id(), s.dniPaciente(), s.idMedico(), s.idTipoPrueba(),
                s.indicacionClinica(), s.justificacion(), s.prioridad(), s.fechaSolicitud(),
                EstadoSolicitud.CANCELADA, null);
        solicitudes.put(cancelada.id(), cancelada);
        return cancelada;
    }

    // ---- Auxiliares ----

    private Solicitud solicitudPropia(String idMedico, long idSolicitud) {
        String medico = medicoValido(idMedico);
        Solicitud solicitud = solicitudes.get(idSolicitud);
        if (solicitud == null || !solicitud.idMedico().equals(medico)) {
            throw new ExcepcionServicioSolicitudes(CodigoError.SOLICITUD_NO_ENCONTRADA);
        }
        return solicitud;
    }

    private String medicoValido(String idMedico) {
        Optional<ErrorCampo> error = validador.validarMedico(idMedico);
        if (error.isPresent()) {
            throw new ExcepcionServicioSolicitudes(error.get().codigo(), error.get().campo(), null);
        }
        return validador.normalizar(idMedico);
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj).truncatedTo(ChronoUnit.MINUTES);
    }
}

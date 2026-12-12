package es.uclm.esi.iso2.servidor.notificaciones;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.citas.CitaException;
import es.uclm.esi.iso2.servidor.citas.ComprobacionPaciente;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.informes.INotificador;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;
import es.uclm.esi.iso2.servidor.solicitudes.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Reglas de CU02 «Enviar notificación» (DEC-103 a DEC-106). Implementa dos interfaces con funciones
 * distintas: {@link INotificador}, que usa CU09 al finalizar un informe (sin cambios, DEC-069), e
 * {@link INotificacionService}, que usan la red y el planificador.
 *
 * <p>No toca CU13, CU12 ni CU06: busca las citas con {@code ICitaService.buscarCitas}, comprueba al
 * paciente con {@link ComprobacionPaciente} y lee el nombre y la preparación del tipo de prueba del
 * catálogo de CU06 ({@link ICatalogoPruebas}), porque {@code ICitaService.listarTiposPrueba} no
 * devuelve la preparación. Un fallo del canal nunca revierte la operación que
 * originó el aviso (RN-06): la notificación queda {@code PENDIENTE} y se reintenta hasta
 * {@value #MAX_INTENTOS} veces.</p>
 */
public class NotificacionService implements INotificador, INotificacionService {

    private static final System.Logger LOG = System.getLogger(NotificacionService.class.getName());

    /** RN-06: intentos de envío por notificación. */
    public static final int MAX_INTENTOS = 3;
    /** RN-04: un recordatorio se genera cuando la cita empieza dentro de este plazo. */
    public static final Duration ANTELACION_RECORDATORIO = Duration.ofHours(24);
    /** RN-05: la preparación se avisa cuando la cita empieza dentro de este plazo. */
    public static final Duration ANTELACION_PREPARACION = Duration.ofHours(48);

    private final NotificacionDAO dao;
    private final ICitaService citas;
    private final ICatalogoPruebas catalogo;
    private final ComprobacionPaciente pacientes;
    private final ICanalNotificacion canal;
    private final Clock reloj;

    public NotificacionService(NotificacionDAO dao, ICitaService citas, ICatalogoPruebas catalogo,
            ComprobacionPaciente pacientes, ICanalNotificacion canal, Clock reloj) {
        this.dao = dao;
        this.citas = citas;
        this.catalogo = catalogo;
        this.pacientes = pacientes;
        this.canal = canal;
        this.reloj = reloj;
    }

    // ---- INotificador (CU09) ----

    /**
     * Flujo 6.1: avisa al paciente de que tiene un informe disponible.
     *
     * @throws NotificacionException si el paciente no existe, está de baja o el DNI falta (RN-01); no se
     *                               guarda nada. Si falla el envío, no lanza nada (RN-06).
     */
    @Override
    public void avisarInformeDisponible(String dniPaciente, long idInforme) {
        String dni = pacienteActivo(dniPaciente);
        Notificacion guardada = dao.obtenerOCrear(PlantillasNotificacion.informeDisponible(dni, idInforme, ahora()));
        if (reintentable(guardada)) {
            enviar(guardada);
        }
    }

    // ---- INotificacionService ----

    @Override
    public List<Notificacion> listarNotificaciones(String dni) {
        return dao.buscarDelPaciente(dniObligatorio(dni));
    }

    @Override
    public Notificacion abrirNotificacion(String dni, long id) {
        String paciente = dniObligatorio(dni);
        Notificacion notificacion = dao.buscarPorId(id)
                .filter(n -> n.dniPaciente().equals(paciente))
                .orElseThrow(() -> new NotificacionException(CodigoError.NOTIFICACION_NO_ENCONTRADA));
        if (notificacion.estado() == EstadoNotificacion.LEIDA) {
            return notificacion;
        }
        LocalDateTime fecha = ahora();
        dao.marcarLeida(id, fecha);
        return notificacion.leida(fecha);
    }

    @Override
    public int revisarAvisos() {
        LocalDateTime ahora = ahora();
        Set<Long> tratadas = new HashSet<>();
        int enviadas = 0;
        try {
            Map<Integer, Optional<TipoPrueba>> tipos = new HashMap<>();
            List<Cita> proximas = citas.buscarCitas(null, ahora.toLocalDate(),
                    ahora.plus(ANTELACION_PREPARACION).toLocalDate(), EstadoCita.PROGRAMADA);
            for (Cita cita : proximas) {
                try {
                    Optional<TipoPrueba> tipo = tipos.computeIfAbsent(cita.idTipoPrueba(), this::tipoDePrueba);
                    enviadas += avisosDeCita(cita, tipo.orElse(null), ahora, tratadas);
                } catch (RuntimeException e) {
                    LOG.log(System.Logger.Level.WARNING, "No se pudieron generar los avisos de la cita " + cita.id(), e);
                }
            }
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "No se pudieron buscar las citas próximas", e);
        }
        try {
            for (Notificacion pendiente : dao.buscarPendientes(MAX_INTENTOS)) {
                if (!tratadas.contains(pendiente.id()) && sigueVigente(pendiente, ahora) && enviar(pendiente)) {
                    enviadas++;
                }
            }
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "No se pudieron reintentar las notificaciones pendientes", e);
        }
        return enviadas;
    }

    // ---- Auxiliares ----

    /** RN-04 y RN-05 para una cita: crea los avisos que falten y envía los que toquen. */
    private int avisosDeCita(Cita cita, TipoPrueba tipo, LocalDateTime ahora, Set<Long> tratadas) {
        if (!cita.inicio().isAfter(ahora) || cita.inicio().isAfter(ahora.plus(ANTELACION_PREPARACION))
                || !pacienteActivoSinError(cita.dniPaciente())) {
            return 0;
        }
        String nombre = tipo == null ? "su prueba" : tipo.nombre();
        int enviadas = 0;
        if (!cita.inicio().isAfter(ahora.plus(ANTELACION_RECORDATORIO))) {
            enviadas += procesar(PlantillasNotificacion.recordatorioCita(cita, nombre, ahora), tratadas);
        }
        if (tipo != null && PlantillasNotificacion.preparacionNotificable(tipo.preparacion())) {
            enviadas += procesar(PlantillasNotificacion.preparacionPrueba(cita, nombre, tipo.preparacion(), ahora),
                    tratadas);
        }
        return enviadas;
    }

    /** Tipo de prueba del catálogo de CU06; vacío si ya no existe (el recordatorio se envía igualmente). */
    private Optional<TipoPrueba> tipoDePrueba(int id) {
        try {
            return Optional.of(catalogo.obtenerTipoPrueba(id));
        } catch (SolicitudException e) {
            LOG.log(System.Logger.Level.WARNING, "No se encuentra el tipo de prueba " + id + " en el catálogo", e);
            return Optional.empty();
        }
    }

    /** Guarda el aviso si no existe (RN-03) y lo envía si está pendiente y quedan intentos. */
    private int procesar(Notificacion nueva, Set<Long> tratadas) {
        Notificacion guardada = dao.obtenerOCrear(nueva);
        tratadas.add(guardada.id());
        return reintentable(guardada) && enviar(guardada) ? 1 : 0;
    }

    private static boolean reintentable(Notificacion n) {
        return n.estado() == EstadoNotificacion.PENDIENTE && n.intentos() < MAX_INTENTOS;
    }

    /**
     * Un aviso pendiente de una cita solo se envía mientras la cita siga {@code PROGRAMADA} y no haya
     * empezado (FA-05).
     */
    private boolean sigueVigente(Notificacion n, LocalDateTime ahora) {
        if (n.tipo() == TipoNotificacion.INFORME_DISPONIBLE) {
            return true;
        }
        try {
            Cita cita = citas.obtenerCita(n.idOrigen());
            return cita.estado() == EstadoCita.PROGRAMADA && cita.inicio().isAfter(ahora);
        } catch (CitaException e) {
            return false;
        }
    }

    /**
     * Envía por el canal. Si falla, cuenta el intento y la deja {@code PENDIENTE}; al llegar a
     * {@value #MAX_INTENTOS} no se reintenta más (RN-06).
     *
     * @return si se envió
     */
    private boolean enviar(Notificacion n) {
        try {
            canal.enviar(n);
        } catch (RuntimeException e) {
            dao.registrarIntentoFallido(n.id());
            LOG.log(System.Logger.Level.WARNING, "No se pudo enviar la notificación " + n.id() + " (intento "
                    + (n.intentos() + 1) + " de " + MAX_INTENTOS + ")"
                    + (n.intentos() + 1 >= MAX_INTENTOS ? ": se agotaron los reintentos" : ""), e);
            return false;
        }
        dao.registrarEnvio(n.id(), ahora());
        return true;
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj);
    }

    private static String dniObligatorio(String dni) {
        String normalizado = Paciente.normalizarDni(dni);
        if (normalizado.isEmpty()) {
            throw new NotificacionException(CodigoError.CAMPO_OBLIGATORIO, "dni");
        }
        return normalizado;
    }

    /** RN-01: el paciente existe y no está de baja. */
    private String pacienteActivo(String dni) {
        String normalizado = dniObligatorio(dni);
        EstadoPaciente estado;
        try {
            estado = pacientes.comprobar(normalizado);
        } catch (PacienteException e) {
            throw new NotificacionException(e.codigo());
        }
        if (estado == EstadoPaciente.BAJA) {
            throw new NotificacionException(CodigoError.PACIENTE_DE_BAJA);
        }
        return normalizado;
    }

    private boolean pacienteActivoSinError(String dni) {
        try {
            pacienteActivo(dni);
            return true;
        } catch (NotificacionException e) {
            LOG.log(System.Logger.Level.INFO, "Sin aviso para el paciente " + dni + ": " + e.codigo());
            return false;
        }
    }
}

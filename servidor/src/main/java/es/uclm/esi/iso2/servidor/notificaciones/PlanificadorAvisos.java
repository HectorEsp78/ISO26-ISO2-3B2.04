package es.uclm.esi.iso2.servidor.notificaciones;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Llama periódicamente a {@link INotificacionService#revisarAvisos()} para generar los recordatorios
 * y las preparaciones (DEC-105). Un solo hilo; la primera revisión se hace al arrancar. Un fallo de
 * una revisión no detiene las siguientes. El periodo se puede cambiar para las pruebas.
 */
public final class PlanificadorAvisos implements AutoCloseable {

    private static final System.Logger LOG = System.getLogger(PlanificadorAvisos.class.getName());

    /** Revisión cada hora (DEC-105). */
    public static final long PERIODO_POR_DEFECTO_MINUTOS = 60;

    private final INotificacionService servicio;
    private final long periodo;
    private final TimeUnit unidad;
    private ScheduledExecutorService ejecutor;

    public PlanificadorAvisos(INotificacionService servicio) {
        this(servicio, PERIODO_POR_DEFECTO_MINUTOS, TimeUnit.MINUTES);
    }

    /**
     * @throws IllegalArgumentException si el periodo no es positivo
     */
    public PlanificadorAvisos(INotificacionService servicio, long periodo, TimeUnit unidad) {
        if (periodo <= 0) {
            throw new IllegalArgumentException("El periodo debe ser mayor que 0");
        }
        this.servicio = servicio;
        this.periodo = periodo;
        this.unidad = unidad;
    }

    /** Empieza a revisar (la primera vez, enseguida). Si ya estaba arrancado, no hace nada. */
    public synchronized void arrancar() {
        if (ejecutor != null) {
            return;
        }
        ejecutor = Executors.newSingleThreadScheduledExecutor(tarea -> {
            Thread hilo = new Thread(tarea, "planificador-avisos");
            hilo.setDaemon(true);
            return hilo;
        });
        ejecutor.scheduleWithFixedDelay(this::revisar, 0, periodo, unidad);
    }

    /** Una revisión; captura todo para que el planificador siga funcionando. */
    void revisar() {
        try {
            int enviadas = servicio.revisarAvisos();
            LOG.log(System.Logger.Level.INFO, "Revisión de avisos: {0} notificaciones enviadas", enviadas);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.ERROR, "Fallo en la revisión de avisos", e);
        }
    }

    /** Detiene el planificador y espera un momento a que termine la revisión en curso. */
    @Override
    public synchronized void close() {
        if (ejecutor == null) {
            return;
        }
        ejecutor.shutdownNow();
        try {
            ejecutor.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        ejecutor = null;
    }
}

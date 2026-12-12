package es.uclm.esi.iso2.servidor.seguimientos;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Temporizador periódico del servidor para CU07: llama a
 * {@link ISeguimientoService#revisarSeguimientos()} al arrancar y cada hora para generar
 * automáticamente las necesidades de cita (RN-07). Sigue el patrón de {@code PlanificadorAvisos}.
 */
public final class PlanificadorSeguimientos implements AutoCloseable {

    private static final System.Logger LOG = System.getLogger(PlanificadorSeguimientos.class.getName());

    public static final long PERIODO_POR_DEFECTO_MINUTOS = 60;

    private final ISeguimientoService servicio;
    private final long periodo;
    private final TimeUnit unidad;
    private ScheduledExecutorService ejecutor;

    public PlanificadorSeguimientos(ISeguimientoService servicio) {
        this(servicio, PERIODO_POR_DEFECTO_MINUTOS, TimeUnit.MINUTES);
    }

    public PlanificadorSeguimientos(ISeguimientoService servicio, long periodo, TimeUnit unidad) {
        if (periodo <= 0) {
            throw new IllegalArgumentException("El periodo debe ser mayor que 0");
        }
        this.servicio = servicio;
        this.periodo = periodo;
        this.unidad = unidad;
    }

    public synchronized void arrancar() {
        if (ejecutor != null) {
            return;
        }
        ejecutor = Executors.newSingleThreadScheduledExecutor(tarea -> {
            Thread hilo = new Thread(tarea, "planificador-seguimientos");
            hilo.setDaemon(true);
            return hilo;
        });
        ejecutor.scheduleWithFixedDelay(this::revisar, 0, periodo, unidad);
    }

    void revisar() {
        try {
            int generadas = servicio.revisarSeguimientos();
            LOG.log(System.Logger.Level.INFO,
                    "Revisión de seguimientos: {0} solicitudes PENDIENTE_DE_CITAR generadas", generadas);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.ERROR, "Fallo en la revisión periódica de seguimientos", e);
        }
    }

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

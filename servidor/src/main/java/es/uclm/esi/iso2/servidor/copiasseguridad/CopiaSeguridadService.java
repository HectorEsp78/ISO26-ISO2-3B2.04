package es.uclm.esi.iso2.servidor.copiasseguridad;

import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Reglas de CU24 (DEC-164 a DEC-166): una sola copia a la vez, nombre con la fecha y la hora del
 * servidor, volcado a un temporal y publicación solo si el volcado es correcto.
 */
public class CopiaSeguridadService implements ICopiaSeguridadService {

    private static final System.Logger LOG = System.getLogger(CopiaSeguridadService.class.getName());

    private final IVolcadorBaseDatos volcador;
    private final AlmacenCopias almacen;
    private final Clock reloj;
    /**
     * Una copia a la vez en todo el servidor (RN-04). No es un cerrojo reentrante: una segunda petición
     * se rechaza aunque llegue por el mismo hilo.
     */
    private final AtomicBoolean enCurso = new AtomicBoolean(false);

    public CopiaSeguridadService(IVolcadorBaseDatos volcador, AlmacenCopias almacen, Clock reloj) {
        this.volcador = Objects.requireNonNull(volcador, "volcador");
        this.almacen = Objects.requireNonNull(almacen, "almacen");
        this.reloj = Objects.requireNonNull(reloj, "reloj");
    }

    @Override
    public List<CopiaSeguridad> listarCopias() {
        return almacen.listar();
    }

    @Override
    public CopiaSeguridad crearCopia() {
        // Si hay otra en curso no se espera: se rechaza (DEC-166).
        if (!enCurso.compareAndSet(false, true)) {
            throw CopiaSeguridadException.enCurso();
        }
        try {
            almacen.prepararCarpeta();
            LocalDateTime ahora = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);
            String nombre = almacen.nombreLibre(ahora);
            Path temporal = almacen.temporal(nombre);
            boolean publicada = false;
            try {
                volcador.volcar(temporal);
                CopiaSeguridad copia = almacen.publicar(temporal, nombre, ahora);
                publicada = true;
                LOG.log(System.Logger.Level.INFO, "Copia de seguridad creada: " + copia.nombre()
                        + " (" + copia.tamano() + " bytes)");
                return copia;
            } catch (CopiaSeguridadException e) {
                LOG.log(System.Logger.Level.WARNING, "No se ha podido crear la copia de seguridad: "
                        + e.getMessage(), e.getCause());
                throw e;
            } finally {
                if (!publicada) {
                    almacen.descartar(temporal);
                }
            }
        } finally {
            enCurso.set(false);
        }
    }
}

package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Copias de seguridad simuladas en memoria, para probar el cliente sin servidor (modo {@code memoria},
 * DEC-059). No vuelca nada: cada copia nueva tiene el nombre que le daría el servidor (DEC-166), con
 * {@code _2}, {@code _3}… si coincide el segundo, y un tamaño fijo.
 */
public class ServicioCopiasSeguridadEnMemoria implements ServicioCopiasSeguridad {

    /** Tamaño de las copias simuladas: 1,2 MB. */
    public static final long TAMANO_SIMULADO = 1_288_490;

    private static final String PREFIJO = "copia_radiodiagnostico_";
    private static final DateTimeFormatter FECHA_NOMBRE = DateTimeFormatter.ofPattern("uuuuMMdd_HHmmss");
    private static final Comparator<CopiaSeguridad> MAS_RECIENTE_PRIMERO =
            Comparator.comparing(CopiaSeguridad::fechaHora).thenComparing(CopiaSeguridad::nombre).reversed();

    private final List<CopiaSeguridad> copias = new ArrayList<>();
    private final Clock reloj;

    public ServicioCopiasSeguridadEnMemoria(List<CopiaSeguridad> copias, Clock reloj) {
        this.copias.addAll(copias);
        this.reloj = reloj;
    }

    /** Dos copias de ejemplo, de diciembre de 2026. */
    public static ServicioCopiasSeguridadEnMemoria conDatosDeEjemplo() {
        return new ServicioCopiasSeguridadEnMemoria(List.of(
                new CopiaSeguridad(PREFIJO + "20261210_093015.sql", LocalDateTime.of(2026, 12, 10, 9, 30, 15), 1_003_930),
                new CopiaSeguridad(PREFIJO + "20261214_120000.sql", LocalDateTime.of(2026, 12, 14, 12, 0, 0), 1_153_434)),
                Clock.systemDefaultZone());
    }

    @Override
    public synchronized List<CopiaSeguridad> copias() {
        return copias.stream().sorted(MAS_RECIENTE_PRIMERO).toList();
    }

    @Override
    public synchronized CopiaSeguridad crearCopia() {
        LocalDateTime ahora = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);
        CopiaSeguridad nueva = new CopiaSeguridad(nombreLibre(ahora), ahora, TAMANO_SIMULADO);
        copias.add(nueva);
        return nueva;
    }

    private String nombreLibre(LocalDateTime fechaHora) {
        String base = PREFIJO + fechaHora.format(FECHA_NOMBRE);
        String nombre = base + ".sql";
        for (int n = 2; existe(nombre); n++) {
            nombre = base + "_" + n + ".sql";
        }
        return nombre;
    }

    private boolean existe(String nombre) {
        return copias.stream().anyMatch(c -> c.nombre().equals(nombre));
    }
}

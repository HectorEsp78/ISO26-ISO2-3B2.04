package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.ValidadorHistorial;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Historial simulado en memoria, para probar el cliente sin servidor (modo {@code memoria},
 * DEC-059). Aplica las mismas reglas que el servidor: DNI válido, paciente registrado y activo,
 * rango de fechas y prueba del propio paciente.
 */
public class ServicioHistorialEnMemoria implements ServicioHistorial {

    /** Paciente de ejemplo con tres pruebas. */
    public static final String PACIENTE_EJEMPLO = "12345678Z";
    /** Paciente de ejemplo sin pruebas. */
    public static final String PACIENTE_SIN_PRUEBAS = "X1234567L";
    /** Paciente de ejemplo dado de baja. */
    public static final String PACIENTE_DE_BAJA = "87654321X";

    private final Map<String, List<DetallePruebaHistorial>> historiales = new HashMap<>();
    private final Set<String> deBaja;

    public ServicioHistorialEnMemoria(Map<String, List<DetallePruebaHistorial>> historiales, Set<String> deBaja) {
        historiales.forEach((dni, lista) -> this.historiales.put(dni, List.copyOf(lista)));
        this.deBaja = Set.copyOf(deBaja);
    }

    /** Datos de ejemplo para el modo sin servidor. */
    public static ServicioHistorialEnMemoria conDatosDeEjemplo() {
        DetallePruebaHistorial rx = new DetallePruebaHistorial(new PruebaHistorial(1, "Radiografía de tórax",
                LocalDateTime.of(2026, 10, 1, 9, 0), "medico1", true), "Sin incidencias",
                "Campos pulmonares sin alteraciones. Silueta cardiaca normal.", "Estudio normal.",
                LocalDateTime.of(2026, 10, 2, 12, 0));
        DetallePruebaHistorial eco = new DetallePruebaHistorial(new PruebaHistorial(2, "Ecografía abdominal",
                LocalDateTime.of(2026, 11, 15, 10, 30), "medico2", false), "", "", "", null);
        DetallePruebaHistorial tac = new DetallePruebaHistorial(new PruebaHistorial(3, "TAC craneal",
                LocalDateTime.of(2026, 11, 20, 8, 0), "medico1", true), "Con contraste",
                "Sin hallazgos agudos.", "Estudio dentro de la normalidad.", LocalDateTime.of(2026, 11, 21, 9, 15));
        return new ServicioHistorialEnMemoria(Map.of(PACIENTE_EJEMPLO, List.of(rx, eco, tac),
                PACIENTE_SIN_PRUEBAS, List.of(), PACIENTE_DE_BAJA, List.of()), Set.of(PACIENTE_DE_BAJA));
    }

    @Override
    public List<PruebaHistorial> consultar(String dni, LocalDate desde, LocalDate hasta) {
        List<DetallePruebaHistorial> historial = historialDe(dni);
        ValidadorHistorial.validarRango(desde, hasta).ifPresent(e -> {
            throw new ExcepcionServicioHistorial(e.codigo(), e.campo(), null);
        });
        List<PruebaHistorial> resultado = new ArrayList<>();
        for (DetallePruebaHistorial d : historial) {
            LocalDate dia = d.prueba().fechaHoraRealizacion().toLocalDate();
            if ((desde == null || !dia.isBefore(desde)) && (hasta == null || !dia.isAfter(hasta))) {
                resultado.add(d.prueba());
            }
        }
        resultado.sort(Comparator.comparing(PruebaHistorial::fechaHoraRealizacion).reversed()
                .thenComparing(Comparator.comparingLong(PruebaHistorial::idPrueba).reversed()));
        return resultado;
    }

    @Override
    public DetallePruebaHistorial obtener(String dni, long idPrueba) {
        return historialDe(dni).stream()
                .filter(d -> d.prueba().idPrueba() == idPrueba)
                .findFirst()
                .orElseThrow(() -> new ExcepcionServicioHistorial(CodigoError.PRUEBA_NO_ENCONTRADA));
    }

    private List<DetallePruebaHistorial> historialDe(String dni) {
        ValidadorHistorial.validarDni(dni).ifPresent(e -> {
            throw new ExcepcionServicioHistorial(e.codigo(), e.campo(), null);
        });
        String normalizado = Paciente.normalizarDni(dni);
        List<DetallePruebaHistorial> historial = historiales.get(normalizado);
        if (historial == null) {
            throw new ExcepcionServicioHistorial(CodigoError.PACIENTE_NO_ENCONTRADO);
        }
        if (deBaja.contains(normalizado)) {
            throw new ExcepcionServicioHistorial(CodigoError.PACIENTE_DE_BAJA);
        }
        return historial;
    }
}

package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Estadísticas globales simuladas en memoria, para probar el cliente sin servidor (modo {@code memoria},
 * DEC-059). Las tres primeras salen de los datos de ejemplo de CU11 ({@link ServicioEstadisticasEnMemoria}),
 * que se tratan como si fueran de todos los médicos; el uso por médico tiene sus propias muestras diarias.
 */
public class ServicioEstadisticasGlobalesEnMemoria implements ServicioEstadisticasGlobales {

    /** Médico al que pertenecen los datos de ejemplo de CU11 que se reutilizan. */
    private static final String MEDICO_BASE = "ejemplo";

    private final ServicioEstadisticasEnMemoria base;
    private final List<ServicioEstadisticasEnMemoria.Muestra<LineaUsoMedico>> medicos;

    /**
     * @param base    datos de las tres primeras estadísticas; deben ser del médico {@code "ejemplo"}
     * @param medicos muestras diarias del uso por médico
     */
    public ServicioEstadisticasGlobalesEnMemoria(ServicioEstadisticasEnMemoria base,
            List<ServicioEstadisticasEnMemoria.Muestra<LineaUsoMedico>> medicos) {
        this.base = base;
        this.medicos = List.copyOf(medicos);
    }

    /** Datos de ejemplo para el modo sin servidor, todos de diciembre de 2026. */
    public static ServicioEstadisticasGlobalesEnMemoria conDatosDeEjemplo() {
        LocalDate dia1 = LocalDate.of(2026, 12, 2);
        LocalDate dia2 = LocalDate.of(2026, 12, 9);
        return new ServicioEstadisticasGlobalesEnMemoria(
                ServicioEstadisticasEnMemoria.conDatosDeEjemplo(MEDICO_BASE),
                List.of(new ServicioEstadisticasEnMemoria.Muestra<>(dia1, 1, new LineaUsoMedico("medico1", 1, 2, 4, 1)),
                        new ServicioEstadisticasEnMemoria.Muestra<>(dia1, 1, new LineaUsoMedico("medico2", 0, 0, 1, 0)),
                        new ServicioEstadisticasEnMemoria.Muestra<>(dia2, 1, new LineaUsoMedico("medico1", 2, 1, 0, 0)),
                        new ServicioEstadisticasEnMemoria.Muestra<>(dia1, 4, new LineaUsoMedico("medico2", 0, 1, 2, 2))));
    }

    @Override
    public List<TipoPrueba> listarTiposPrueba() {
        return base.listarTiposPrueba();
    }

    @Override
    public List<LineaSolicitudesMedico> solicitudes(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return base.solicitudes(MEDICO_BASE, desde, hasta, idTipoPrueba);
    }

    @Override
    public List<LineaEsperasMedico> esperas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return base.esperas(MEDICO_BASE, desde, hasta, idTipoPrueba);
    }

    @Override
    public List<LineaUsoRecurso> recursos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return base.recursos(MEDICO_BASE, desde, hasta, idTipoPrueba);
    }

    @Override
    public List<LineaUsoMedico> medicos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        // Valida como el servidor (periodo y tipo de prueba) con la misma consulta de CU11
        base.solicitudes(MEDICO_BASE, desde, hasta, idTipoPrueba);
        Map<String, LineaUsoMedico> totales = new LinkedHashMap<>();
        for (ServicioEstadisticasEnMemoria.Muestra<LineaUsoMedico> m : medicos) {
            boolean enPeriodo = !m.fecha().isBefore(desde) && !m.fecha().isAfter(hasta);
            boolean delTipo = idTipoPrueba == null || m.idTipoPrueba() == idTipoPrueba;
            if (enPeriodo && delTipo) {
                totales.merge(m.linea().idMedico(), m.linea(), (a, b) -> new LineaUsoMedico(a.idMedico(),
                        a.pendientes() + b.pendientes(), a.citadas() + b.citadas(),
                        a.realizadas() + b.realizadas(), a.canceladas() + b.canceladas()));
            }
        }
        List<LineaUsoMedico> lineas = new ArrayList<>(totales.values());
        lineas.sort(Comparator.comparing(LineaUsoMedico::idMedico));
        return lineas;
    }
}

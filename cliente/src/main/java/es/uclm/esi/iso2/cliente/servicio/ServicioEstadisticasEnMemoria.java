package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorEstadisticas;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BinaryOperator;
import java.util.function.Function;

/**
 * Estadísticas simuladas en memoria, para probar el cliente sin servidor (modo {@code memoria},
 * DEC-059). Parte de totales ya calculados para cada día y suma los del periodo. Solo tiene datos
 * de un médico y aplica las mismas validaciones que el servidor.
 */
public class ServicioEstadisticasEnMemoria implements ServicioEstadisticas {

    /**
     * Totales de un día.
     *
     * @param idTipoPrueba tipo de prueba de las solicitudes de la muestra
     */
    public record Muestra<T>(LocalDate fecha, int idTipoPrueba, T linea) {
    }

    private final String idMedico;
    private final List<TipoPrueba> tipos;
    private final List<Muestra<LineaSolicitudesMedico>> solicitudes;
    private final List<Muestra<LineaEsperasMedico>> esperas;
    private final List<Muestra<LineaUsoRecurso>> recursos;

    /**
     * @param idMedico médico al que pertenecen todas las muestras; los demás no tienen datos
     */
    public ServicioEstadisticasEnMemoria(String idMedico, List<TipoPrueba> tipos,
            List<Muestra<LineaSolicitudesMedico>> solicitudes, List<Muestra<LineaEsperasMedico>> esperas,
            List<Muestra<LineaUsoRecurso>> recursos) {
        this.idMedico = idMedico;
        this.tipos = tipos.stream().sorted(Comparator.comparing(TipoPrueba::nombre)).toList();
        this.solicitudes = List.copyOf(solicitudes);
        this.esperas = List.copyOf(esperas);
        this.recursos = List.copyOf(recursos);
    }

    /** Datos de ejemplo para el modo sin servidor, todos de diciembre de 2026. */
    public static ServicioEstadisticasEnMemoria conDatosDeEjemplo(String idMedico) {
        LocalDate dia1 = LocalDate.of(2026, 12, 2);
        LocalDate dia2 = LocalDate.of(2026, 12, 9);
        String rx = "Radiografía de tórax";
        String tac = "TAC craneal";
        DatosEspera ninguna = new DatosEspera(0, 0, 0);
        return new ServicioEstadisticasEnMemoria(idMedico,
                List.of(new TipoPrueba(1, rx, 15), new TipoPrueba(2, "Ecografía abdominal", 30),
                        new TipoPrueba(4, tac, 30)),
                List.of(new Muestra<>(dia1, 1, new LineaSolicitudesMedico(1, rx, 1, 2, 5, 1)),
                        new Muestra<>(dia2, 1, new LineaSolicitudesMedico(1, rx, 2, 1, 0, 0)),
                        new Muestra<>(dia1, 4, new LineaSolicitudesMedico(4, tac, 0, 1, 2, 2))),
                List.of(new Muestra<>(dia1, 1, new LineaEsperasMedico(1, rx, Prioridad.PREFERENTE,
                                new DatosEspera(7, 21, 6), new DatosEspera(5, 18, 6), new DatosEspera(1, 12, 12))),
                        new Muestra<>(dia2, 1, new LineaEsperasMedico(1, rx, Prioridad.PREFERENTE,
                                new DatosEspera(1, 2, 2), ninguna, new DatosEspera(2, 10, 5))),
                        new Muestra<>(dia1, 4, new LineaEsperasMedico(4, tac, Prioridad.URGENTE,
                                new DatosEspera(3, 3, 2), new DatosEspera(2, 2, 1), ninguna))),
                List.of(new Muestra<>(dia1, 1, new LineaUsoRecurso(1, "Sala de rayos X 1", 7, 105)),
                        new Muestra<>(dia2, 1, new LineaUsoRecurso(1, "Sala de rayos X 1", 1, 15)),
                        new Muestra<>(dia1, 4, new LineaUsoRecurso(4, "TAC 1", 3, 90))));
    }

    @Override
    public List<TipoPrueba> listarTiposPrueba() {
        return tipos;
    }

    @Override
    public List<LineaSolicitudesMedico> solicitudes(String medico, LocalDate desde, LocalDate hasta,
                                                    Integer idTipoPrueba) {
        return sumar(solicitudes, medico, desde, hasta, idTipoPrueba, l -> l.idTipoPrueba() + "",
                (a, b) -> new LineaSolicitudesMedico(a.idTipoPrueba(), a.tipoPrueba(), a.pendientes() + b.pendientes(),
                        a.citadas() + b.citadas(), a.realizadas() + b.realizadas(), a.canceladas() + b.canceladas()));
    }

    @Override
    public List<LineaEsperasMedico> esperas(String medico, LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return sumar(esperas, medico, desde, hasta, idTipoPrueba, l -> l.idTipoPrueba() + "/" + l.prioridad(),
                (a, b) -> new LineaEsperasMedico(a.idTipoPrueba(), a.tipoPrueba(), a.prioridad(),
                        sumar(a.hastaCita(), b.hastaCita()), sumar(a.hastaRealizacion(), b.hastaRealizacion()),
                        sumar(a.sinCitar(), b.sinCitar())));
    }

    @Override
    public List<LineaUsoRecurso> recursos(String medico, LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return sumar(recursos, medico, desde, hasta, idTipoPrueba, l -> l.idRecurso() + "",
                (a, b) -> new LineaUsoRecurso(a.idRecurso(), a.recurso(), a.citas() + b.citas(),
                        a.minutos() + b.minutos()));
    }

    private static DatosEspera sumar(DatosEspera a, DatosEspera b) {
        return new DatosEspera(a.numero() + b.numero(), a.totalDias() + b.totalDias(),
                Math.max(a.maximoDias(), b.maximoDias()));
    }

    /**
     * Valida como el servidor y suma las muestras del médico, del periodo y del tipo de prueba que
     * tienen la misma clave, en el orden en que aparecen.
     */
    private <T> List<T> sumar(List<Muestra<T>> muestras, String medico, LocalDate desde, LocalDate hasta,
                              Integer idTipoPrueba, Function<T, String> clave, BinaryOperator<T> suma) {
        Optional<ErrorCampo> error = ValidadorEstadisticas.validar(medico, desde, hasta);
        if (error.isPresent()) {
            throw new ExcepcionServicioEstadisticas(error.get().codigo(), error.get().campo(), null);
        }
        if (idTipoPrueba != null && tipos.stream().noneMatch(t -> t.id() == idTipoPrueba)) {
            throw new ExcepcionServicioEstadisticas(CodigoError.CAMPO_NO_VALIDO,
                    ProtocoloEstadisticas.CAMPO_TIPO_PRUEBA, null);
        }
        Map<String, T> totales = new LinkedHashMap<>();
        if (!idMedico.equals(medico.strip())) {
            return new ArrayList<>();
        }
        for (Muestra<T> m : muestras) {
            boolean enPeriodo = !m.fecha().isBefore(desde) && !m.fecha().isAfter(hasta);
            boolean delTipo = idTipoPrueba == null || m.idTipoPrueba() == idTipoPrueba;
            if (enPeriodo && delTipo) {
                totales.merge(clave.apply(m.linea()), m.linea(), suma);
            }
        }
        return new ArrayList<>(totales.values());
    }
}

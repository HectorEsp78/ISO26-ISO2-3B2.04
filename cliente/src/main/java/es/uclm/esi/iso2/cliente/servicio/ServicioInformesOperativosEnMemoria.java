package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.GrupoMotivo;
import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorInformeOperativo;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformesOperativos;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Informes simulados en memoria, para probar el cliente sin servidor (modo {@code memoria},
 * DEC-059). Parte de totales ya calculados para cada día y suma los del periodo. Aplica las mismas
 * validaciones que el servidor.
 */
public class ServicioInformesOperativosEnMemoria implements ServicioInformesOperativos {

    /** Totales de un día. */
    public record Muestra<T>(LocalDate fecha, T linea) {
    }

    private final List<Recurso> recursos;
    private final List<TipoPrueba> tipos;
    private final List<Muestra<LineaOcupacion>> ocupacion;
    private final List<Muestra<LineaEsperas>> esperas;
    private final List<Muestra<LineaCancelaciones>> cancelaciones;

    public ServicioInformesOperativosEnMemoria(List<Recurso> recursos, List<TipoPrueba> tipos,
            List<Muestra<LineaOcupacion>> ocupacion, List<Muestra<LineaEsperas>> esperas,
            List<Muestra<LineaCancelaciones>> cancelaciones) {
        this.recursos = recursos.stream().sorted(Comparator.comparing(Recurso::nombre)).toList();
        this.tipos = tipos.stream().sorted(Comparator.comparing(TipoPrueba::nombre)).toList();
        this.ocupacion = List.copyOf(ocupacion);
        this.esperas = List.copyOf(esperas);
        this.cancelaciones = List.copyOf(cancelaciones);
    }

    /** Datos de ejemplo para el modo sin servidor, todos de diciembre de 2026. */
    public static ServicioInformesOperativosEnMemoria conDatosDeEjemplo() {
        LocalDate dia1 = LocalDate.of(2026, 12, 10);
        LocalDate dia2 = LocalDate.of(2026, 12, 14);
        String rx = "Radiografía de tórax";
        String eco = "Ecografía abdominal";
        String tac = "TAC craneal";
        DatosEspera ninguna = new DatosEspera(0, 0, 0);
        return new ServicioInformesOperativosEnMemoria(
                List.of(new Recurso(1, "Sala de rayos X 1"), new Recurso(2, "Ecógrafo 1"),
                        new Recurso(3, "Mamógrafo 1"), new Recurso(4, "TAC 1"), new Recurso(5, "Resonancia 1")),
                List.of(new TipoPrueba(1, rx, 15), new TipoPrueba(2, eco, 30), new TipoPrueba(3, "Mamografía", 20),
                        new TipoPrueba(4, tac, 30), new TipoPrueba(5, "Resonancia magnética de rodilla", 45)),
                List.of(new Muestra<>(dia1, new LineaOcupacion(1, "Sala de rayos X 1", 1, 300, 60, 0)),
                        new Muestra<>(dia2, new LineaOcupacion(1, "Sala de rayos X 1", 1, 300, 105, 1)),
                        new Muestra<>(dia1, new LineaOcupacion(2, "Ecógrafo 1", 0, 0, 0, 3)),
                        new Muestra<>(dia2, new LineaOcupacion(3, "Mamógrafo 1", 1, 0, 0, 0)),
                        new Muestra<>(dia1, new LineaOcupacion(4, "TAC 1", 1, 300, 240, 0)),
                        new Muestra<>(dia2, new LineaOcupacion(4, "TAC 1", 1, 300, 180, 0))),
                List.of(new Muestra<>(dia1, new LineaEsperas(2, eco, Prioridad.PREFERENTE,
                                new DatosEspera(3, 12, 6), ninguna)),
                        new Muestra<>(dia2, new LineaEsperas(2, eco, Prioridad.PREFERENTE,
                                new DatosEspera(1, 2, 2), new DatosEspera(1, 2, 2))),
                        new Muestra<>(dia1, new LineaEsperas(4, tac, Prioridad.URGENTE,
                                new DatosEspera(2, 2, 1), ninguna)),
                        new Muestra<>(dia1, new LineaEsperas(4, tac, Prioridad.ORDINARIO,
                                ninguna, new DatosEspera(3, 19, 9)))),
                List.of(new Muestra<>(dia1, new LineaCancelaciones(2, eco, 20,
                                Map.of(GrupoMotivo.PACIENTE, 2, GrupoMotivo.OTROS, 1))),
                        new Muestra<>(dia1, new LineaCancelaciones(1, rx, 25,
                                Map.of(GrupoMotivo.PACIENTE, 1, GrupoMotivo.MEDICO, 1))),
                        new Muestra<>(dia2, new LineaCancelaciones(1, rx, 15,
                                Map.of(GrupoMotivo.BAJA_PACIENTE, 1, GrupoMotivo.OTROS, 1)))));
    }

    @Override
    public List<Recurso> listarRecursos() {
        return recursos;
    }

    @Override
    public List<TipoPrueba> listarTiposPrueba() {
        return tipos;
    }

    @Override
    public List<LineaOcupacion> ocupacion(LocalDate desde, LocalDate hasta, Integer idRecurso) {
        validarPeriodo(desde, hasta);
        comprobarFiltro(idRecurso, recursos.stream().map(Recurso::id).toList(),
                ProtocoloInformesOperativos.CAMPO_RECURSO);
        List<LineaOcupacion> resultado = new ArrayList<>();
        for (Recurso r : recursos) {
            if (idRecurso == null || idRecurso == r.id()) {
                resultado.add(enPeriodo(ocupacion, desde, hasta).stream()
                        .filter(l -> l.idRecurso() == r.id())
                        .reduce(new LineaOcupacion(r.id(), r.nombre(), 0, 0, 0, 0),
                                (a, b) -> new LineaOcupacion(a.idRecurso(), a.recurso(), a.agendas() + b.agendas(),
                                        a.minutosDisponibles() + b.minutosDisponibles(),
                                        a.minutosOcupados() + b.minutosOcupados(),
                                        a.citasFueraDeAgenda() + b.citasFueraDeAgenda())));
            }
        }
        return resultado;
    }

    @Override
    public List<LineaEsperas> esperas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        validarPeriodo(desde, hasta);
        comprobarTipo(idTipoPrueba);
        List<LineaEsperas> resultado = new ArrayList<>();
        for (TipoPrueba t : tipos) {
            for (Prioridad prioridad : Prioridad.values()) {
                if (idTipoPrueba == null || idTipoPrueba == t.id()) {
                    enPeriodo(esperas, desde, hasta).stream()
                            .filter(l -> l.idTipoPrueba() == t.id() && l.prioridad() == prioridad)
                            .reduce((a, b) -> new LineaEsperas(a.idTipoPrueba(), a.tipoPrueba(), prioridad,
                                    sumar(a.asignadas(), b.asignadas()), sumar(a.enEspera(), b.enEspera())))
                            .ifPresent(resultado::add);
                }
            }
        }
        return resultado;
    }

    @Override
    public List<LineaCancelaciones> cancelaciones(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        validarPeriodo(desde, hasta);
        comprobarTipo(idTipoPrueba);
        List<LineaCancelaciones> resultado = new ArrayList<>();
        for (TipoPrueba t : tipos) {
            if (idTipoPrueba == null || idTipoPrueba == t.id()) {
                enPeriodo(cancelaciones, desde, hasta).stream()
                        .filter(l -> l.idTipoPrueba() == t.id())
                        .reduce(ServicioInformesOperativosEnMemoria::sumar)
                        .ifPresent(resultado::add);
            }
        }
        return resultado;
    }

    // ---- Auxiliares ----

    private static <T> List<T> enPeriodo(List<Muestra<T>> muestras, LocalDate desde, LocalDate hasta) {
        return muestras.stream()
                .filter(m -> !m.fecha().isBefore(desde) && !m.fecha().isAfter(hasta))
                .map(Muestra::linea)
                .toList();
    }

    private static DatosEspera sumar(DatosEspera a, DatosEspera b) {
        return new DatosEspera(a.numero() + b.numero(), a.totalDias() + b.totalDias(),
                Math.max(a.maximoDias(), b.maximoDias()));
    }

    private static LineaCancelaciones sumar(LineaCancelaciones a, LineaCancelaciones b) {
        Map<GrupoMotivo, Integer> porMotivo = new EnumMap<>(a.porMotivo());
        b.porMotivo().forEach((grupo, n) -> porMotivo.merge(grupo, n, Integer::sum));
        return new LineaCancelaciones(a.idTipoPrueba(), a.tipoPrueba(), a.totalCitas() + b.totalCitas(), porMotivo);
    }

    private static void validarPeriodo(LocalDate desde, LocalDate hasta) {
        ValidadorInformeOperativo.validarPeriodo(desde, hasta)
                .ifPresent(ServicioInformesOperativosEnMemoria::rechazar);
    }

    private void comprobarTipo(Integer idTipoPrueba) {
        comprobarFiltro(idTipoPrueba, tipos.stream().map(TipoPrueba::id).toList(),
                ProtocoloInformesOperativos.CAMPO_TIPO_PRUEBA);
    }

    private static void comprobarFiltro(Integer id, List<Integer> existentes, String campo) {
        if (id != null && !existentes.contains(id)) {
            rechazar(new ErrorCampo(campo, CodigoError.CAMPO_NO_VALIDO));
        }
    }

    private static void rechazar(ErrorCampo error) {
        throw new ExcepcionServicioInformesOperativos(error.codigo(), error.campo(), null);
    }
}

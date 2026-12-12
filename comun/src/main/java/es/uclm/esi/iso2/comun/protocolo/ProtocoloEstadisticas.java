package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.Prioridad;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Operaciones del protocolo de CU11 «Consultar estadísticas» (DEC-131). Usa el mismo formato y
 * escape que {@link Protocolo} (DEC-057). Las fechas son {@code aaaa-mm-dd} y obligatorias; el
 * filtro vacío no restringe.
 *
 * <ul>
 *   <li>{@code ESTADISTICAS_SOLICITUDES;idMedico;desde;hasta;idTipoPrueba} → {@code OK;n;<solicitudes>…}.</li>
 *   <li>{@code ESTADISTICAS_ESPERAS;idMedico;desde;hasta;idTipoPrueba} → {@code OK;n;<espera>…}.</li>
 *   <li>{@code ESTADISTICAS_RECURSOS;idMedico;desde;hasta;idTipoPrueba} → {@code OK;n;<recurso>…}.</li>
 *   <li>{@code <solicitudes>}: 6 campos
 *       {@code idTipoPrueba;tipoPrueba;pendientes;citadas;realizadas;canceladas}.</li>
 *   <li>{@code <espera>}: 12 campos {@code idTipoPrueba;tipoPrueba;prioridad} y, para la espera
 *       hasta la cita, hasta la realización y sin citar, {@code numero;totalDias;maximoDias}.</li>
 *   <li>{@code <recurso>}: 4 campos {@code idRecurso;recurso;citas;minutos}.</li>
 *   <li>Errores: {@code CAMPO_OBLIGATORIO} y {@code CAMPO_NO_VALIDO} con el nombre del campo.</li>
 * </ul>
 */
public final class ProtocoloEstadisticas {

    public static final String ESTADISTICAS_SOLICITUDES = "ESTADISTICAS_SOLICITUDES";
    public static final String ESTADISTICAS_ESPERAS = "ESTADISTICAS_ESPERAS";
    public static final String ESTADISTICAS_RECURSOS = "ESTADISTICAS_RECURSOS";

    /** Argumentos de las tres peticiones: {@code idMedico;desde;hasta;idTipoPrueba}. */
    public static final int ARGUMENTOS = 4;
    public static final int CAMPOS_SOLICITUDES = 6;
    public static final int CAMPOS_ESPERAS = 12;
    public static final int CAMPOS_RECURSOS = 4;

    /** Nombres de los campos que se indican en los errores de campo (los mismos que en CU06 y CU16). */
    public static final String CAMPO_MEDICO = ProtocoloSolicitudes.CAMPO_MEDICO;
    public static final String CAMPO_DESDE = ProtocoloInformesOperativos.CAMPO_DESDE;
    public static final String CAMPO_HASTA = ProtocoloInformesOperativos.CAMPO_HASTA;
    public static final String CAMPO_TIPO_PRUEBA = ProtocoloInformesOperativos.CAMPO_TIPO_PRUEBA;

    private ProtocoloEstadisticas() {
    }

    // ---- Peticiones (las usa el cliente) ----

    /**
     * Petición de una de las tres estadísticas.
     *
     * @param operacion    una de las tres operaciones de esta clase
     * @param idTipoPrueba tipo de prueba elegido; {@code null} = todos
     */
    public static String peticion(String operacion, String idMedico, LocalDate desde, LocalDate hasta,
                                  Integer idTipoPrueba) {
        return Protocolo.componer(operacion, texto(idMedico), texto(desde), texto(hasta), texto(idTipoPrueba));
    }

    // ---- Respuestas (las usa el servidor) ----

    /** {@code OK;<n>;<solicitudes>…}. */
    public static String respuestaSolicitudes(List<LineaSolicitudesMedico> lineas) {
        return respuesta(lineas, l -> List.of(texto(l.idTipoPrueba()), l.tipoPrueba(), texto(l.pendientes()),
                texto(l.citadas()), texto(l.realizadas()), texto(l.canceladas())));
    }

    /** {@code OK;<n>;<espera>…}. */
    public static String respuestaEsperas(List<LineaEsperasMedico> lineas) {
        return respuesta(lineas, l -> {
            List<String> campos = new ArrayList<>(List.of(texto(l.idTipoPrueba()), l.tipoPrueba(),
                    l.prioridad().name()));
            for (DatosEspera d : List.of(l.hastaCita(), l.hastaRealizacion(), l.sinCitar())) {
                campos.addAll(List.of(texto(d.numero()), texto(d.totalDias()), texto(d.maximoDias())));
            }
            return campos;
        });
    }

    /** {@code OK;<n>;<recurso>…}. */
    public static String respuestaRecursos(List<LineaUsoRecurso> lineas) {
        return respuesta(lineas, l -> List.of(texto(l.idRecurso()), l.recurso(), texto(l.citas()),
                texto(l.minutos())));
    }

    // ---- Lectura de respuestas (las usa el cliente) ----

    /**
     * Líneas de las estadísticas de solicitudes (los campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra o algún valor no es válido
     */
    public static List<LineaSolicitudesMedico> solicitudesDesdeCampos(List<String> campos) {
        return lineasDesdeCampos(campos, CAMPOS_SOLICITUDES, c -> new LineaSolicitudesMedico(entero(c.get(0)),
                c.get(1), entero(c.get(2)), entero(c.get(3)), entero(c.get(4)), entero(c.get(5))));
    }

    /**
     * Líneas de los tiempos de espera (los campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra o algún valor no es válido
     */
    public static List<LineaEsperasMedico> esperasDesdeCampos(List<String> campos) {
        return lineasDesdeCampos(campos, CAMPOS_ESPERAS, c -> new LineaEsperasMedico(entero(c.get(0)), c.get(1),
                Prioridad.valueOf(c.get(2)), espera(c, 3), espera(c, 6), espera(c, 9)));
    }

    /**
     * Líneas del uso de recursos (los campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra o algún valor no es válido
     */
    public static List<LineaUsoRecurso> recursosDesdeCampos(List<String> campos) {
        return lineasDesdeCampos(campos, CAMPOS_RECURSOS, c -> new LineaUsoRecurso(entero(c.get(0)), c.get(1),
                entero(c.get(2)), largo(c.get(3))));
    }

    // ---- Auxiliares ----

    private static DatosEspera espera(List<String> c, int desde) {
        return new DatosEspera(entero(c.get(desde)), largo(c.get(desde + 1)), largo(c.get(desde + 2)));
    }

    private static <T> String respuesta(List<T> lineas, Function<T, List<String>> aCampos) {
        List<String> campos = new ArrayList<>(List.of(Protocolo.OK, texto(lineas.size())));
        lineas.forEach(l -> campos.addAll(aCampos.apply(l)));
        return Protocolo.componer(campos);
    }

    private static <T> List<T> lineasDesdeCampos(List<String> campos, int camposPorLinea,
                                                 Function<List<String>, T> aLinea) {
        if (campos.isEmpty()) {
            throw new IllegalArgumentException("Falta el número de líneas de la estadística");
        }
        int n = entero(campos.get(0));
        if (campos.size() != 1 + (long) n * camposPorLinea) {
            throw new IllegalArgumentException("El número de campos no cuadra con " + n + " líneas");
        }
        List<T> lineas = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            int inicio = 1 + i * camposPorLinea;
            lineas.add(aLinea.apply(campos.subList(inicio, inicio + camposPorLinea)));
        }
        return lineas;
    }

    private static String texto(Object valor) {
        return valor == null ? "" : valor.toString();
    }

    private static int entero(String texto) {
        return Math.toIntExact(comprobar(Integer.parseInt(texto)));
    }

    private static long largo(String texto) {
        return comprobar(Long.parseLong(texto));
    }

    /** Ningún número del protocolo de CU11 puede ser negativo. */
    private static long comprobar(long valor) {
        if (valor < 0) {
            throw new IllegalArgumentException("Valor negativo no válido: " + valor);
        }
        return valor;
    }
}

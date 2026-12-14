package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.GrupoMotivo;
import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Prioridad;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Operaciones del protocolo de CU16 «Generar informes operativos» (DEC-127). Usa el mismo formato y
 * escape que {@link Protocolo} (DEC-057). Las fechas son {@code aaaa-mm-dd} y obligatorias; el
 * filtro vacío no restringe.
 *
 * <ul>
 *   <li>{@code INFORME_OCUPACION;desde;hasta;idRecurso} → {@code OK;n;<ocupación>…}.</li>
 *   <li>{@code INFORME_ESPERAS;desde;hasta;idTipoPrueba} → {@code OK;n;<espera>…}.</li>
 *   <li>{@code INFORME_CANCELACIONES;desde;hasta;idTipoPrueba} → {@code OK;n;<cancelación>…}.</li>
 *   <li>{@code <ocupación>}: 6 campos
 *       {@code idRecurso;recurso;agendas;minutosDisponibles;minutosOcupados;citasFueraDeAgenda}.</li>
 *   <li>{@code <espera>}: 9 campos {@code idTipoPrueba;tipoPrueba;prioridad;asignadas;diasAsignadas;
 *       maximoAsignadas;enEspera;diasEnEspera;maximoEnEspera}.</li>
 *   <li>{@code <cancelación>}: 7 campos
 *       {@code idTipoPrueba;tipoPrueba;totalCitas;paciente;medico;bajaPaciente;otros}.</li>
 *   <li>Errores: {@code CAMPO_OBLIGATORIO} y {@code CAMPO_NO_VALIDO} con el nombre del campo.</li>
 * </ul>
 */
public final class ProtocoloInformesOperativos {

    public static final String INFORME_OCUPACION = "INFORME_OCUPACION";
    public static final String INFORME_ESPERAS = "INFORME_ESPERAS";
    public static final String INFORME_CANCELACIONES = "INFORME_CANCELACIONES";

    public static final int CAMPOS_OCUPACION = 6;
    public static final int CAMPOS_ESPERAS = 9;
    public static final int CAMPOS_CANCELACIONES = 7;

    /** Nombres de los campos que se indican en los errores de campo. */
    public static final String CAMPO_DESDE = "desde";
    public static final String CAMPO_HASTA = "hasta";
    public static final String CAMPO_RECURSO = "idRecurso";
    public static final String CAMPO_TIPO_PRUEBA = "idTipoPrueba";

    /** Orden en el que viajan los grupos de motivos. */
    private static final List<GrupoMotivo> ORDEN_MOTIVOS = List.of(GrupoMotivo.PACIENTE, GrupoMotivo.MEDICO,
            GrupoMotivo.BAJA_PACIENTE, GrupoMotivo.OTROS);

    private ProtocoloInformesOperativos() {
    }

    // ---- Peticiones (las usa el cliente) ----

    /**
     * Petición de uno de los tres informes.
     *
     * @param operacion una de las tres operaciones de esta clase
     * @param filtro    recurso o tipo de prueba, según el informe; {@code null} = todos
     */
    public static String peticion(String operacion, LocalDate desde, LocalDate hasta, Integer filtro) {
        return Protocolo.componer(operacion, texto(desde), texto(hasta), texto(filtro));
    }

    // ---- Respuestas (las usa el servidor) ----

    /** {@code OK;<n>;<ocupación>…}. */
    public static String respuestaOcupacion(List<LineaOcupacion> lineas) {
        return respuesta(lineas, l -> List.of(texto(l.idRecurso()), l.recurso(), texto(l.agendas()),
                texto(l.minutosDisponibles()), texto(l.minutosOcupados()), texto(l.citasFueraDeAgenda())));
    }

    /** {@code OK;<n>;<espera>…}. */
    public static String respuestaEsperas(List<LineaEsperas> lineas) {
        return respuesta(lineas, l -> List.of(texto(l.idTipoPrueba()), l.tipoPrueba(), l.prioridad().name(),
                texto(l.asignadas().numero()), texto(l.asignadas().totalDias()), texto(l.asignadas().maximoDias()),
                texto(l.enEspera().numero()), texto(l.enEspera().totalDias()), texto(l.enEspera().maximoDias())));
    }

    /** {@code OK;<n>;<cancelación>…}. */
    public static String respuestaCancelaciones(List<LineaCancelaciones> lineas) {
        return respuesta(lineas, l -> {
            List<String> campos = new ArrayList<>(
                    List.of(texto(l.idTipoPrueba()), l.tipoPrueba(), texto(l.totalCitas())));
            ORDEN_MOTIVOS.forEach(grupo -> campos.add(texto(l.porMotivo().get(grupo))));
            return campos;
        });
    }

    // ---- Lectura de respuestas (las usa el cliente) ----

    /**
     * Líneas del informe de ocupación (los campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra o algún valor no es válido
     */
    public static List<LineaOcupacion> ocupacionDesdeCampos(List<String> campos) {
        return lineasDesdeCampos(campos, CAMPOS_OCUPACION, c -> new LineaOcupacion(entero(c.get(0)), c.get(1),
                entero(c.get(2)), largo(c.get(3)), largo(c.get(4)), entero(c.get(5))));
    }

    /**
     * Líneas del informe de tiempos de espera (los campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra o algún valor no es válido
     */
    public static List<LineaEsperas> esperasDesdeCampos(List<String> campos) {
        return lineasDesdeCampos(campos, CAMPOS_ESPERAS, c -> new LineaEsperas(entero(c.get(0)), c.get(1),
                Prioridad.valueOf(c.get(2)),
                new DatosEspera(entero(c.get(3)), largo(c.get(4)), largo(c.get(5))),
                new DatosEspera(entero(c.get(6)), largo(c.get(7)), largo(c.get(8)))));
    }

    /**
     * Líneas del informe de cancelaciones (los campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra o algún valor no es válido
     */
    public static List<LineaCancelaciones> cancelacionesDesdeCampos(List<String> campos) {
        return lineasDesdeCampos(campos, CAMPOS_CANCELACIONES, c -> {
            Map<GrupoMotivo, Integer> porMotivo = new EnumMap<>(GrupoMotivo.class);
            for (int i = 0; i < ORDEN_MOTIVOS.size(); i++) {
                porMotivo.put(ORDEN_MOTIVOS.get(i), entero(c.get(3 + i)));
            }
            return new LineaCancelaciones(entero(c.get(0)), c.get(1), entero(c.get(2)), porMotivo);
        });
    }

    // ---- Auxiliares ----

    private static <T> String respuesta(List<T> lineas, Function<T, List<String>> aCampos) {
        List<String> campos = new ArrayList<>(List.of(Protocolo.OK, texto(lineas.size())));
        lineas.forEach(l -> campos.addAll(aCampos.apply(l)));
        return Protocolo.componer(campos);
    }

    private static <T> List<T> lineasDesdeCampos(List<String> campos, int camposPorLinea,
                                                 Function<List<String>, T> aLinea) {
        if (campos.isEmpty()) {
            throw new IllegalArgumentException("Falta el número de líneas del informe");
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

    /** Ningún número del protocolo de CU16 puede ser negativo. */
    private static long comprobar(long valor) {
        if (valor < 0) {
            throw new IllegalArgumentException("Valor negativo no válido: " + valor);
        }
        return valor;
    }
}

package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;

import java.time.LocalDate;
import java.util.List;

/**
 * Operaciones del protocolo de CU21 «Generar estadísticas globales» (DEC-135). Usa el mismo formato y
 * escape que {@link Protocolo} (DEC-057). Las fechas son {@code aaaa-mm-dd} y obligatorias; el filtro vacío
 * no restringe. A diferencia de CU11, la petición no lleva médico.
 *
 * <ul>
 *   <li>{@code ESTADISTICAS_GLOBALES_SOLICITUDES;desde;hasta;idTipoPrueba} → la respuesta de
 *       {@link ProtocoloEstadisticas#respuestaSolicitudes}.</li>
 *   <li>{@code ESTADISTICAS_GLOBALES_ESPERAS;desde;hasta;idTipoPrueba} → la de
 *       {@link ProtocoloEstadisticas#respuestaEsperas}.</li>
 *   <li>{@code ESTADISTICAS_GLOBALES_RECURSOS;desde;hasta;idTipoPrueba} → la de
 *       {@link ProtocoloEstadisticas#respuestaRecursos}.</li>
 *   <li>{@code ESTADISTICAS_GLOBALES_MEDICOS;desde;hasta;idTipoPrueba} → {@code OK;n;<médico>…}, con 5 campos
 *       por línea: {@code idMedico;pendientes;citadas;realizadas;canceladas}.</li>
 *   <li>Errores: {@code CAMPO_OBLIGATORIO} y {@code CAMPO_NO_VALIDO} con el nombre del campo.</li>
 * </ul>
 */
public final class ProtocoloEstadisticasGlobales {

    public static final String ESTADISTICAS_GLOBALES_SOLICITUDES = "ESTADISTICAS_GLOBALES_SOLICITUDES";
    public static final String ESTADISTICAS_GLOBALES_ESPERAS = "ESTADISTICAS_GLOBALES_ESPERAS";
    public static final String ESTADISTICAS_GLOBALES_RECURSOS = "ESTADISTICAS_GLOBALES_RECURSOS";
    public static final String ESTADISTICAS_GLOBALES_MEDICOS = "ESTADISTICAS_GLOBALES_MEDICOS";

    /** Argumentos de las cuatro peticiones: {@code desde;hasta;idTipoPrueba}. */
    public static final int ARGUMENTOS = 3;
    public static final int CAMPOS_MEDICOS = 5;

    private ProtocoloEstadisticasGlobales() {
    }

    // ---- Peticiones (las usa el cliente) ----

    /**
     * Petición de una de las cuatro estadísticas.
     *
     * @param operacion    una de las cuatro operaciones de esta clase
     * @param idTipoPrueba tipo de prueba elegido; {@code null} = todos
     */
    public static String peticion(String operacion, LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return Protocolo.componer(operacion, ProtocoloEstadisticas.texto(desde),
                ProtocoloEstadisticas.texto(hasta), ProtocoloEstadisticas.texto(idTipoPrueba));
    }

    // ---- Respuesta propia (la usa el servidor) ----

    /** {@code OK;<n>;<médico>…}. */
    public static String respuestaMedicos(List<LineaUsoMedico> lineas) {
        return ProtocoloEstadisticas.respuesta(lineas, l -> List.of(l.idMedico(),
                ProtocoloEstadisticas.texto(l.pendientes()), ProtocoloEstadisticas.texto(l.citadas()),
                ProtocoloEstadisticas.texto(l.realizadas()), ProtocoloEstadisticas.texto(l.canceladas())));
    }

    // ---- Lectura de la respuesta (la usa el cliente) ----

    /**
     * Líneas del uso por médico (los campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra o algún número no es válido
     */
    public static List<LineaUsoMedico> medicosDesdeCampos(List<String> campos) {
        return ProtocoloEstadisticas.lineasDesdeCampos(campos, CAMPOS_MEDICOS, c -> new LineaUsoMedico(c.get(0),
                ProtocoloEstadisticas.entero(c.get(1)), ProtocoloEstadisticas.entero(c.get(2)),
                ProtocoloEstadisticas.entero(c.get(3)), ProtocoloEstadisticas.entero(c.get(4))));
    }
}

package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Operaciones del protocolo de CU22 «Guardar estado de operaciones en curso» (DEC-114). Usa el
 * mismo formato y escape que {@link Protocolo} (DEC-057). Todas las peticiones llevan como primer
 * campo la identificación provisional del usuario (DEC-111).
 *
 * <ul>
 *   <li>{@code GUARDAR_OPERACION;idUsuario;id;tipo;n;campo;valor…} → {@code OK;<operación>}. Con
 *       {@code id} vacío crea una operación nueva; con {@code id} actualiza esa. {@code n} es el
 *       número de pares {@code campo;valor} que siguen.</li>
 *   <li>{@code RECUPERAR_OPERACION;idUsuario;id} → {@code OK;<operación>}.</li>
 *   <li>{@code LISTAR_OPERACIONES;idUsuario;tipo} → {@code OK;n;<resumen>…}. {@code tipo} vacío
 *       significa «todos los tipos».</li>
 *   <li>{@code CONFIRMAR_OPERACION;idUsuario;id} → {@code OK;<operación>} (ya {@code CONFIRMADA}).</li>
 *   <li>{@code DESCARTAR_OPERACION;idUsuario;id} → {@code OK;<operación>} (ya {@code DESCARTADA}).</li>
 *   <li>{@code <operación>}: {@code id;idUsuario;tipo;estado;resultado;creada;actualizada;caduca;n;campo;valor…}
 *       (9 campos fijos más los pares).</li>
 *   <li>{@code <resumen>}: 6 campos {@code id;tipo;estado;descripcion;actualizada;caduca}.</li>
 *   <li>Errores: {@code CAMPO_OBLIGATORIO}/{@code CAMPO_NO_VALIDO} con el nombre del campo, los tres de CU22
 *       ({@link CodigoError#OPERACION_NO_ENCONTRADA}, {@link CodigoError#OPERACION_CADUCADA},
 *       {@link CodigoError#OPERACION_NO_EN_CURSO}) y, al confirmar, los de la operación real (por ejemplo
 *       {@code DNI_DUPLICADO}) con su campo en el detalle.</li>
 * </ul>
 *
 * <p>Fechas y horas en formato {@code aaaa-mm-ddThh:mm:ss}.</p>
 */
public final class ProtocoloOperaciones {

    public static final String GUARDAR_OPERACION = "GUARDAR_OPERACION";
    public static final String RECUPERAR_OPERACION = "RECUPERAR_OPERACION";
    public static final String LISTAR_OPERACIONES = "LISTAR_OPERACIONES";
    public static final String CONFIRMAR_OPERACION = "CONFIRMAR_OPERACION";
    public static final String DESCARTAR_OPERACION = "DESCARTAR_OPERACION";

    /** Campos fijos de {@code <operación>} antes de los pares {@code campo;valor}. */
    public static final int CAMPOS_OPERACION_FIJOS = 9;
    public static final int CAMPOS_RESUMEN = 6;

    /** Nombres de los campos que se indican en los errores de campo. */
    public static final String CAMPO_USUARIO = "idUsuario";
    public static final String CAMPO_ID = "id";
    public static final String CAMPO_TIPO = "tipo";
    public static final String CAMPO_DATOS = "datos";
    /** Dato del lote de {@link TipoOperacion#REPROGRAMAR_CITAS}; su detalle puede llevar la línea (DEC-113). */
    public static final String CAMPO_CITAS = "citas";

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private ProtocoloOperaciones() {
    }

    // ---- Peticiones ----

    /** {@code id} {@code null} crea una operación nueva. */
    public static String peticionGuardar(String idUsuario, Long id, TipoOperacion tipo, Map<String, String> datos) {
        List<String> campos = new ArrayList<>();
        campos.add(GUARDAR_OPERACION);
        campos.add(idUsuario);
        campos.add(id == null ? "" : String.valueOf(id));
        campos.add(tipo.name());
        campos.addAll(camposDatos(datos));
        return Protocolo.componer(campos);
    }

    public static String peticionRecuperar(String idUsuario, long id) {
        return Protocolo.componer(RECUPERAR_OPERACION, idUsuario, String.valueOf(id));
    }

    /** {@code tipo} {@code null} lista todos los tipos. */
    public static String peticionListar(String idUsuario, TipoOperacion tipo) {
        return Protocolo.componer(LISTAR_OPERACIONES, idUsuario, tipo == null ? "" : tipo.name());
    }

    public static String peticionConfirmar(String idUsuario, long id) {
        return Protocolo.componer(CONFIRMAR_OPERACION, idUsuario, String.valueOf(id));
    }

    public static String peticionDescartar(String idUsuario, long id) {
        return Protocolo.componer(DESCARTAR_OPERACION, idUsuario, String.valueOf(id));
    }

    // ---- Datos ----

    /** {@code n;campo;valor…} para enviar los datos de una operación. */
    public static List<String> camposDatos(Map<String, String> datos) {
        List<String> campos = new ArrayList<>();
        campos.add(String.valueOf(datos.size()));
        datos.forEach((nombre, valor) -> {
            campos.add(nombre);
            campos.add(valor);
        });
        return campos;
    }

    /**
     * Lee {@code n;campo;valor…} a partir de la posición {@code desde}. Tiene que haber exactamente
     * los campos que anuncia {@code n}.
     *
     * @throws IllegalArgumentException si {@code n} no es un número o no cuadra con los campos que hay
     */
    public static Map<String, String> datosDesdeCampos(List<String> campos, int desde) {
        if (campos.size() <= desde) {
            throw new IllegalArgumentException("Falta el número de datos");
        }
        int n;
        try {
            n = Integer.parseInt(campos.get(desde));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de datos no válido: " + campos.get(desde), e);
        }
        if (n < 0 || campos.size() - desde - 1 != 2 * n) {
            throw new IllegalArgumentException("Se esperaban " + n + " datos y hay " + (campos.size() - desde - 1) / 2);
        }
        Map<String, String> datos = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            if (datos.put(campos.get(desde + 1 + 2 * i), campos.get(desde + 2 + 2 * i)) != null) {
                throw new IllegalArgumentException("Dato repetido: " + campos.get(desde + 1 + 2 * i));
            }
        }
        return datos;
    }

    // ---- Respuestas ----

    /** {@code OK;<operación>}. */
    public static String respuestaOk(OperacionEnCurso operacion) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposOperacion(operacion));
        return Protocolo.componer(campos);
    }

    /** {@code OK;n;<resumen>…}. */
    public static String respuestaLista(List<ResumenOperacion> resumenes) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.add(String.valueOf(resumenes.size()));
        for (ResumenOperacion r : resumenes) {
            campos.addAll(camposResumen(r));
        }
        return Protocolo.componer(campos);
    }

    public static List<String> camposOperacion(OperacionEnCurso o) {
        List<String> campos = new ArrayList<>(List.of(String.valueOf(o.id()), o.idUsuario(), o.tipo().name(),
                o.estado().name(), o.resultado(), o.creada().format(FECHA_HORA), o.actualizada().format(FECHA_HORA),
                o.caduca().format(FECHA_HORA)));
        campos.addAll(camposDatos(o.datos()));
        return campos;
    }

    /**
     * Operación a partir de los campos que siguen a {@code OK}.
     *
     * @throws IllegalArgumentException si los campos no cuadran o algún valor no es válido
     */
    public static OperacionEnCurso operacionDesdeCampos(List<String> c) {
        if (c.size() < CAMPOS_OPERACION_FIJOS) {
            throw new IllegalArgumentException("Operación incompleta: " + c.size() + " campos");
        }
        try {
            return new OperacionEnCurso(Long.parseLong(c.get(0)), c.get(1), TipoOperacion.valueOf(c.get(2)),
                    datosDesdeCampos(c, CAMPOS_OPERACION_FIJOS - 1), EstadoOperacion.valueOf(c.get(3)), c.get(4),
                    LocalDateTime.parse(c.get(5)), LocalDateTime.parse(c.get(6)), LocalDateTime.parse(c.get(7)));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Operación no válida", e);
        }
    }

    public static List<String> camposResumen(ResumenOperacion r) {
        return List.of(String.valueOf(r.id()), r.tipo().name(), r.estado().name(), r.descripcion(),
                r.actualizada().format(FECHA_HORA), r.caduca().format(FECHA_HORA));
    }

    /**
     * Lista de resúmenes a partir de los campos que siguen a {@code OK}: {@code n;<resumen>…}.
     *
     * @throws IllegalArgumentException si el número de campos no cuadra o algún valor no es válido
     */
    public static List<ResumenOperacion> listaDesdeCampos(List<String> c) {
        if (c.isEmpty()) {
            throw new IllegalArgumentException("Falta el número de operaciones");
        }
        int n;
        try {
            n = Integer.parseInt(c.get(0));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de operaciones no válido: " + c.get(0), e);
        }
        if (n < 0 || c.size() != 1 + n * CAMPOS_RESUMEN) {
            throw new IllegalArgumentException("Se esperaban " + n + " operaciones y hay " + c.size() + " campos");
        }
        List<ResumenOperacion> lista = new ArrayList<>();
        try {
            for (int i = 0; i < n; i++) {
                int d = 1 + i * CAMPOS_RESUMEN;
                lista.add(new ResumenOperacion(Long.parseLong(c.get(d)), TipoOperacion.valueOf(c.get(d + 1)),
                        EstadoOperacion.valueOf(c.get(d + 2)), c.get(d + 3), LocalDateTime.parse(c.get(d + 4)),
                        LocalDateTime.parse(c.get(d + 5))));
            }
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Resumen de operación no válido", e);
        }
        return lista;
    }

    // ---- Detalle de los errores de un lote (DEC-113) ----

    /** Detalle de un error que afecta a una línea del lote: {@code citas:2}. */
    public static String detalleConLinea(String campo, int linea) {
        return campo + ":" + linea;
    }

    /** Nombre del campo de un detalle, sin la línea: {@code citas:2} → {@code citas}. */
    public static String campoDelDetalle(String detalle) {
        if (detalle == null) {
            return null;
        }
        int separador = detalle.indexOf(':');
        return separador < 0 ? detalle : detalle.substring(0, separador);
    }

    /** Línea (desde 1) de un detalle con línea, o {@code 0} si no la lleva. */
    public static int lineaDelDetalle(String detalle) {
        if (detalle == null) {
            return 0;
        }
        int separador = detalle.indexOf(':');
        if (separador < 0) {
            return 0;
        }
        try {
            return Integer.parseInt(detalle.substring(separador + 1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}

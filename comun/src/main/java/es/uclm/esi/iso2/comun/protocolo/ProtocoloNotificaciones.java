package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones del protocolo de CU02 «Enviar notificación» (DEC-106). Usa el mismo formato y escape
 * que {@link Protocolo} (DEC-057) y las fechas de {@link ProtocoloCitas} ({@code aaaa-mm-ddThh:mm}).
 * El envío de avisos no es una operación del protocolo: lo hacen CU09 y el planificador dentro del
 * servidor. Todas las peticiones llevan como primer campo el DNI/NIE del paciente, que lo
 * identifica de forma provisional hasta CU23 (DEC-107).
 *
 * <ul>
 *   <li>{@code LISTAR_NOTIFICACIONES;dni} → {@code OK;<notificación>…} (de más reciente a más
 *       antigua; sin ninguna, solo {@code OK}).</li>
 *   <li>{@code ABRIR_NOTIFICACION;dni;id} → {@code OK;<notificación>} ya en {@code LEIDA}.</li>
 *   <li>{@code <notificación>}: 11 campos
 *       {@code id;dni;tipo;idOrigen;asunto;mensaje;estado;intentos;fechaCreacion;fechaEnvio;fechaLectura}.
 *       Un campo vacío es «no indicado».</li>
 *   <li>Errores: {@code CAMPO_OBLIGATORIO}/{@code CAMPO_NO_VALIDO} con el nombre del campo,
 *       {@code NOTIFICACION_NO_ENCONTRADA}.</li>
 * </ul>
 */
public final class ProtocoloNotificaciones {

    public static final String LISTAR_NOTIFICACIONES = "LISTAR_NOTIFICACIONES";
    public static final String ABRIR_NOTIFICACION = "ABRIR_NOTIFICACION";

    /** Número de campos de {@code <notificación>}. */
    public static final int CAMPOS_NOTIFICACION = 11;

    /** Nombres de los campos que se indican en los errores de campo. */
    public static final String CAMPO_DNI = "dni";
    public static final String CAMPO_ID = "id";

    private ProtocoloNotificaciones() {
    }

    // ---- Elementos ----

    /** Los 11 campos de una notificación. */
    public static List<String> camposNotificacion(Notificacion n) {
        return List.of(String.valueOf(n.id()), n.dniPaciente(), n.tipo().name(), String.valueOf(n.idOrigen()),
                n.asunto(), n.mensaje(), n.estado().name(), String.valueOf(n.intentos()),
                ProtocoloCitas.texto(n.fechaCreacion()), ProtocoloCitas.texto(n.fechaEnvio()),
                ProtocoloCitas.texto(n.fechaLectura()));
    }

    /**
     * Notificación a partir de los 11 campos que empiezan en la posición indicada.
     *
     * @throws IllegalArgumentException si faltan campos o algún valor no es válido
     */
    public static Notificacion notificacionDesdeCampos(List<String> c, int desde) {
        if (desde < 0 || c.size() - desde < CAMPOS_NOTIFICACION) {
            throw new IllegalArgumentException("Se esperaban " + CAMPOS_NOTIFICACION + " campos");
        }
        try {
            return new Notificacion(Long.parseLong(c.get(desde)), c.get(desde + 1),
                    TipoNotificacion.valueOf(c.get(desde + 2)), Long.parseLong(c.get(desde + 3)),
                    c.get(desde + 4), c.get(desde + 5), EstadoNotificacion.valueOf(c.get(desde + 6)),
                    Integer.parseInt(c.get(desde + 7)), fecha(c.get(desde + 8)), fecha(c.get(desde + 9)),
                    fecha(c.get(desde + 10)));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Notificación no válida", e);
        }
    }

    // ---- Peticiones (las usa el cliente) ----

    public static String peticionListar(String dni) {
        return Protocolo.componer(LISTAR_NOTIFICACIONES, dni == null ? "" : dni);
    }

    public static String peticionAbrir(String dni, long id) {
        return Protocolo.componer(ABRIR_NOTIFICACION, dni == null ? "" : dni, String.valueOf(id));
    }

    // ---- Respuestas (las usa el servidor) ----

    /** {@code OK;<notificación>…}; sin notificaciones, solo {@code OK}. */
    public static String respuestaListado(List<Notificacion> notificaciones) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        notificaciones.forEach(n -> campos.addAll(camposNotificacion(n)));
        return Protocolo.componer(campos);
    }

    /** {@code OK;<notificación>}. */
    public static String respuestaNotificacion(Notificacion notificacion) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposNotificacion(notificacion));
        return Protocolo.componer(campos);
    }

    // ---- Lectura de respuestas (las usa el cliente) ----

    /**
     * Notificaciones de una respuesta {@code OK;…} (los campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no es múltiplo de 11 o algún valor no es válido
     */
    public static List<Notificacion> listadoDesdeCampos(List<String> campos) {
        if (campos.size() % CAMPOS_NOTIFICACION != 0) {
            throw new IllegalArgumentException("El número de campos no cuadra con notificaciones completas");
        }
        List<Notificacion> lista = new ArrayList<>(campos.size() / CAMPOS_NOTIFICACION);
        for (int i = 0; i < campos.size(); i += CAMPOS_NOTIFICACION) {
            lista.add(notificacionDesdeCampos(campos, i));
        }
        return lista;
    }

    /**
     * Una notificación de una respuesta {@code OK;<notificación>} (los campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si no hay exactamente 11 campos o algún valor no es válido
     */
    public static Notificacion notificacionDesdeRespuesta(List<String> campos) {
        if (campos.size() != CAMPOS_NOTIFICACION) {
            throw new IllegalArgumentException(
                    "Se esperaban " + CAMPOS_NOTIFICACION + " campos y hay " + campos.size());
        }
        return notificacionDesdeCampos(campos, 0);
    }

    private static LocalDateTime fecha(String texto) {
        return texto.isEmpty() ? null : LocalDateTime.parse(texto);
    }
}

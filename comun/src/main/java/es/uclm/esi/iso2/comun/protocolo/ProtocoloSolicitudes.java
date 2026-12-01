package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones del protocolo de CU06 (DEC-084). Usa el mismo formato, escape y puerto que
 * {@link Protocolo} (DEC-057).
 *
 * <ul>
 *   <li>{@code <solicitud>}: 10 campos
 *       {@code id;dni;idMedico;idTipoPrueba;indicacion;justificacion;prioridad;fechaSolicitud;estado;idCita}.</li>
 *   <li>{@code <tipo>}: 6 campos
 *       {@code id;nombre;duracion;preparacion;requiereContraste;requiereConsentimiento}.</li>
 *   <li>Fecha y hora en ISO ({@code aaaa-mm-ddThh:mm}); fecha sola en ISO ({@code aaaa-mm-dd}).</li>
 *   <li>Un filtro vacío en una petición significa «sin filtro».</li>
 * </ul>
 */
public final class ProtocoloSolicitudes {

    public static final String CREAR_SOLICITUD = "CREAR_SOLICITUD";
    public static final String OBTENER_SOLICITUD = "OBTENER_SOLICITUD";
    public static final String BUSCAR_SOLICITUDES = "BUSCAR_SOLICITUDES";
    public static final String LISTAR_TIPOS_PRUEBA_ACTIVOS = "LISTAR_TIPOS_PRUEBA_ACTIVOS";

    /** Número de campos de {@code <solicitud>}. */
    public static final int CAMPOS_SOLICITUD = 10;
    /** Número de campos de {@code <tipo>}. */
    public static final int CAMPOS_TIPO_PRUEBA = 6;

    /** Nombres de los campos que se indican en los errores {@code CAMPO_OBLIGATORIO} y {@code CAMPO_NO_VALIDO}. */
    public static final String CAMPO_ID = "id";
    public static final String CAMPO_DNI = "dni";
    public static final String CAMPO_MEDICO = "idMedico";
    public static final String CAMPO_TIPO_PRUEBA = "idTipoPrueba";
    public static final String CAMPO_INDICACION = "indicacion";
    public static final String CAMPO_JUSTIFICACION = "justificacion";
    public static final String CAMPO_PRIORIDAD = "prioridad";
    public static final String CAMPO_FECHA = "fechaSolicitud";
    public static final String CAMPO_ESTADO = "estado";
    public static final String CAMPO_CITA = "idCita";
    public static final String CAMPO_DESDE = "desde";
    public static final String CAMPO_HASTA = "hasta";

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private ProtocoloSolicitudes() {
    }

    // ---- Fechas ----

    /** Fecha y hora en el formato del protocolo, o cadena vacía si es {@code null}. */
    public static String texto(LocalDateTime fechaHora) {
        return fechaHora == null ? "" : fechaHora.format(FECHA_HORA);
    }

    /** Fecha en el formato del protocolo, o cadena vacía si es {@code null}. */
    public static String texto(LocalDate fecha) {
        return fecha == null ? "" : fecha.toString();
    }

    // ---- Solicitudes ----

    /** Los 10 campos de una solicitud. */
    public static List<String> camposSolicitud(Solicitud s) {
        return List.of(
                String.valueOf(s.id()),
                s.dniPaciente(),
                s.idMedico(),
                String.valueOf(s.idTipoPrueba()),
                s.indicacionClinica(),
                s.justificacion(),
                s.prioridad().name(),
                texto(s.fechaSolicitud()),
                s.estado().name(),
                s.idCita() == null ? "" : s.idCita().toString());
    }

    /**
     * Construye una solicitud a partir de los 10 campos que empiezan en la posición indicada.
     *
     * @throws IllegalArgumentException si faltan campos o alguno no tiene el formato correcto
     */
    public static Solicitud solicitudDesdeCampos(List<String> c, int desde) {
        comprobarLongitud(c, desde, CAMPOS_SOLICITUD);
        try {
            String cita = c.get(desde + 9);
            return new Solicitud(Long.parseLong(c.get(desde)), c.get(desde + 1), c.get(desde + 2),
                    Integer.parseInt(c.get(desde + 3)), c.get(desde + 4), c.get(desde + 5),
                    Prioridad.valueOf(c.get(desde + 6)), LocalDateTime.parse(c.get(desde + 7), FECHA_HORA),
                    EstadoSolicitud.valueOf(c.get(desde + 8)), cita.isEmpty() ? null : Long.valueOf(cita));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Solicitud no válida en la respuesta", e);
        }
    }

    // ---- Tipos de prueba ----

    /** Los 6 campos de un tipo de prueba activo (no se envía {@code activo}, DEC-084). */
    public static List<String> camposTipoPrueba(TipoPrueba t) {
        return List.of(
                String.valueOf(t.id()),
                t.nombre(),
                String.valueOf(t.duracionMinutos()),
                t.preparacion(),
                String.valueOf(t.requiereContraste()),
                String.valueOf(t.requiereConsentimiento()));
    }

    /**
     * Construye un tipo de prueba activo a partir de los 6 campos que empiezan en la posición
     * indicada.
     *
     * @throws IllegalArgumentException si faltan campos o alguno no tiene el formato correcto
     */
    public static TipoPrueba tipoPruebaDesdeCampos(List<String> c, int desde) {
        comprobarLongitud(c, desde, CAMPOS_TIPO_PRUEBA);
        try {
            return new TipoPrueba(Integer.parseInt(c.get(desde)), c.get(desde + 1),
                    Integer.parseInt(c.get(desde + 2)), c.get(desde + 3), booleano(c.get(desde + 4)),
                    booleano(c.get(desde + 5)), true);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Tipo de prueba no válido en la respuesta", e);
        }
    }

    // ---- Peticiones (las usa el cliente) ----

    public static String peticionCrear(String idMedico, DatosSolicitud d) {
        return Protocolo.componer(CREAR_SOLICITUD, texto(idMedico), texto(d.dniPaciente()),
                String.valueOf(d.idTipoPrueba()), texto(d.indicacionClinica()), texto(d.justificacion()),
                d.prioridad() == null ? "" : d.prioridad().name());
    }

    public static String peticionObtener(String idMedico, long idSolicitud) {
        return Protocolo.componer(OBTENER_SOLICITUD, texto(idMedico), String.valueOf(idSolicitud));
    }

    /** Cualquier filtro {@code null} se envía vacío, que significa «sin filtro». */
    public static String peticionBuscar(String idMedico, FiltroSolicitudes filtro) {
        FiltroSolicitudes f = filtro == null ? FiltroSolicitudes.SIN_FILTROS : filtro;
        return Protocolo.componer(BUSCAR_SOLICITUDES, texto(idMedico), texto(f.dniPaciente()),
                f.estado() == null ? "" : f.estado().name(), texto(f.desde()), texto(f.hasta()));
    }

    public static String peticionListarTiposActivos() {
        return Protocolo.componer(LISTAR_TIPOS_PRUEBA_ACTIVOS);
    }

    // ---- Respuestas (las usa el servidor) ----

    /** {@code OK;<solicitud>}. */
    public static String respuestaOk(Solicitud solicitud) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposSolicitud(solicitud));
        return Protocolo.componer(campos);
    }

    /** {@code OK;<n>;<solicitud1>;<solicitud2>…}. */
    public static String respuestaSolicitudes(List<Solicitud> solicitudes) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.add(String.valueOf(solicitudes.size()));
        for (Solicitud solicitud : solicitudes) {
            campos.addAll(camposSolicitud(solicitud));
        }
        return Protocolo.componer(campos);
    }

    /** {@code OK;<n>;<tipo1>;<tipo2>…}. */
    public static String respuestaTiposActivos(List<TipoPrueba> tipos) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.add(String.valueOf(tipos.size()));
        for (TipoPrueba tipo : tipos) {
            campos.addAll(camposTipoPrueba(tipo));
        }
        return Protocolo.componer(campos);
    }

    /**
     * {@code ERROR;<código>} o {@code ERROR;<código>;<detalle>}. El detalle es el nombre de un
     * campo (por ejemplo {@code dni}) o el identificador de una solicitud.
     */
    public static String respuestaError(CodigoError codigo, String detalle) {
        return detalle == null || detalle.isEmpty()
                ? Protocolo.componer(Protocolo.ERROR, codigo.name())
                : Protocolo.componer(Protocolo.ERROR, codigo.name(), detalle);
    }

    // ---- Lectura de listas (las usa el cliente) ----

    /**
     * Solicitudes de una respuesta {@code OK;<n>;<solicitud>…} (los campos que siguen a
     * {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra con {@code n}
     */
    public static List<Solicitud> solicitudesDesdeCampos(List<String> campos) {
        int n = cantidad(campos, CAMPOS_SOLICITUD);
        List<Solicitud> solicitudes = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            solicitudes.add(solicitudDesdeCampos(campos, 1 + i * CAMPOS_SOLICITUD));
        }
        return solicitudes;
    }

    /**
     * Tipos de prueba de una respuesta {@code OK;<n>;<tipo>…} (los campos que siguen a
     * {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra con {@code n}
     */
    public static List<TipoPrueba> tiposActivosDesdeCampos(List<String> campos) {
        int n = cantidad(campos, CAMPOS_TIPO_PRUEBA);
        List<TipoPrueba> tipos = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            tipos.add(tipoPruebaDesdeCampos(campos, 1 + i * CAMPOS_TIPO_PRUEBA));
        }
        return tipos;
    }

    // ---- Privado ----

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }

    private static boolean booleano(String valor) {
        if ("true".equals(valor)) {
            return true;
        }
        if ("false".equals(valor)) {
            return false;
        }
        throw new IllegalArgumentException("Booleano no válido: " + valor);
    }

    private static void comprobarLongitud(List<String> campos, int desde, int necesarios) {
        if (desde < 0 || campos.size() < desde + necesarios) {
            throw new IllegalArgumentException("Faltan campos en la respuesta");
        }
    }

    /** Lee {@code n} y comprueba que detrás vienen exactamente {@code n} elementos del tamaño indicado. */
    private static int cantidad(List<String> datos, int camposPorElemento) {
        if (datos.isEmpty()) {
            throw new IllegalArgumentException("Falta el número de elementos");
        }
        int n;
        try {
            n = Integer.parseInt(datos.get(0));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de elementos no válido", e);
        }
        if (n < 0 || datos.size() != 1 + n * camposPorElemento) {
            throw new IllegalArgumentException("El número de campos no coincide con el de elementos");
        }
        return n;
    }
}

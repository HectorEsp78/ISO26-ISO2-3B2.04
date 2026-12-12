package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.AltaListaEsperaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AsignacionHuecoResponseDTO;
import es.uclm.esi.iso2.comun.dominio.AsignarHuecoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CambiarPrioridadRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.HuecoDisponibleDTO;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.RetirarEntradaRequestDTO;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones del protocolo de CU15 (Administrar listas de espera). Usa el mismo formato,
 * escape y puerto que {@link Protocolo} (DEC-039 y DEC-057).
 *
 * <ul>
 *   <li>{@code <entrada>}: 12 campos
 *       {@code id;idSolicitud;dniPaciente;idTipoPrueba;prioridad;fechaEntrada;estado;motivoCambioPrioridad;motivoRetirada;idCitaAsignada;fechaResolucion;observaciones}.</li>
 *   <li>{@code <hueco>}: 4 campos {@code idRecurso;inicio;fin;duracionMinutos}.</li>
 *   <li>{@code <asignacion>}: {@code <entrada>} (12 campos) seguida de {@code <cita>} (9 campos).</li>
 *   <li>Fecha y hora en ISO ({@code aaaa-mm-ddThh:mm}); fecha sola en ISO ({@code aaaa-mm-dd}).</li>
 *   <li>Un campo vacío en una petición significa «no indicado».</li>
 * </ul>
 */
public final class ProtocoloListasEspera {

    public static final String LISTAR_ESPERA = "LISTAR_ESPERA";
    public static final String REGISTRAR_ESPERA = "REGISTRAR_ESPERA";
    public static final String CAMBIAR_PRIORIDAD_ESPERA = "CAMBIAR_PRIORIDAD_ESPERA";
    public static final String CONSULTAR_HUECOS_ESPERA = "CONSULTAR_HUECOS_ESPERA";
    public static final String ASIGNAR_HUECO_ESPERA = "ASIGNAR_HUECO_ESPERA";
    public static final String RETIRAR_ESPERA = "RETIRAR_ESPERA";

    /** Número de campos de {@code <entrada>}. */
    public static final int CAMPOS_ENTRADA = 12;
    /** Número de campos de {@code <hueco>}. */
    public static final int CAMPOS_HUECO = 4;
    /** Número total de campos de {@code OK;<entrada>;<cita>}. */
    public static final int CAMPOS_ASIGNACION = CAMPOS_ENTRADA + ProtocoloCitas.CAMPOS_CITA;

    /** Nombres de los campos que se indican en los errores de validación. */
    public static final String CAMPO_ID = "idEntrada";
    public static final String CAMPO_SOLICITUD = "idSolicitud";
    public static final String CAMPO_DNI = "dniPaciente";
    public static final String CAMPO_TIPO_PRUEBA = "idTipoPrueba";
    public static final String CAMPO_PRIORIDAD = "prioridad";
    public static final String CAMPO_ESTADO = "estado";
    public static final String CAMPO_MOTIVO = "motivo";
    public static final String CAMPO_OBSERVACIONES = "observaciones";
    public static final String CAMPO_RECURSO = "idRecurso";
    public static final String CAMPO_DESDE = "desde";
    public static final String CAMPO_HASTA = "hasta";
    public static final String CAMPO_INICIO = "inicio";
    public static final String CAMPO_DURACION = "duracionMinutos";

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private ProtocoloListasEspera() {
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

    // ---- Entradas de lista de espera ----

    /** Los 12 campos de una entrada de lista de espera. */
    public static List<String> camposEntrada(EntradaListaEspera e) {
        return List.of(
                String.valueOf(e.id()),
                String.valueOf(e.idSolicitud()),
                e.dniPaciente(),
                String.valueOf(e.idTipoPrueba()),
                e.prioridad().name(),
                texto(e.fechaEntrada()),
                e.estado().name(),
                e.motivoCambioPrioridad(),
                e.motivoRetirada(),
                texto(e.idCitaAsignada()),
                texto(e.fechaResolucion()),
                e.observaciones());
    }

    /**
     * Construye una entrada a partir de los 12 campos que empiezan en la posición indicada.
     *
     * @throws IllegalArgumentException si faltan campos o alguno no tiene el formato correcto
     */
    public static EntradaListaEspera entradaDesdeCampos(List<String> c, int desde) {
        comprobarLongitudMinima(c, desde, CAMPOS_ENTRADA, "Entrada de lista de espera incompleta");
        try {
            String cita = c.get(desde + 9);
            String resolucion = c.get(desde + 10);
            return new EntradaListaEspera(
                    Long.parseLong(c.get(desde)),
                    Long.parseLong(c.get(desde + 1)),
                    c.get(desde + 2),
                    Integer.parseInt(c.get(desde + 3)),
                    Prioridad.valueOf(c.get(desde + 4)),
                    LocalDateTime.parse(c.get(desde + 5)),
                    EstadoListaEspera.valueOf(c.get(desde + 6)),
                    c.get(desde + 7),
                    c.get(desde + 8),
                    cita.isEmpty() ? null : Long.valueOf(cita),
                    resolucion.isEmpty() ? null : LocalDateTime.parse(resolucion),
                    c.get(desde + 11));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Entrada de lista de espera no válida", e);
        }
    }

    /**
     * Entrada única de una respuesta {@code OK;<entrada>} (los campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si no hay exactamente 12 campos o alguno es inválido
     */
    public static EntradaListaEspera entradaUnicaDesdeCampos(List<String> campos) {
        if (campos.size() != CAMPOS_ENTRADA) {
            throw new IllegalArgumentException("Se esperaban " + CAMPOS_ENTRADA + " campos y hay " + campos.size());
        }
        return entradaDesdeCampos(campos, 0);
    }

    /**
     * Entradas de una respuesta {@code OK;<n>;<entrada>…} (los campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra con {@code n}
     */
    public static List<EntradaListaEspera> entradasDesdeCampos(List<String> campos) {
        int n = cantidad(campos, CAMPOS_ENTRADA);
        List<EntradaListaEspera> entradas = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            entradas.add(entradaDesdeCampos(campos, 1 + i * CAMPOS_ENTRADA));
        }
        return entradas;
    }

    // ---- Huecos disponibles ----

    /** Los 4 campos de un hueco disponible. */
    public static List<String> camposHueco(HuecoDisponibleDTO hueco) {
        return List.of(
                String.valueOf(hueco.idRecurso()),
                texto(hueco.inicio()),
                texto(hueco.fin()),
                String.valueOf(hueco.duracionMinutos()));
    }

    /**
     * Construye un hueco disponible a partir de los 4 campos que empiezan en la posición indicada.
     *
     * @throws IllegalArgumentException si faltan campos o alguno no tiene el formato correcto
     */
    public static HuecoDisponibleDTO huecoDesdeCampos(List<String> c, int desde) {
        comprobarLongitudMinima(c, desde, CAMPOS_HUECO, "Hueco disponible incompleto");
        try {
            return new HuecoDisponibleDTO(
                    Integer.parseInt(c.get(desde)),
                    LocalDateTime.parse(c.get(desde + 1)),
                    LocalDateTime.parse(c.get(desde + 2)),
                    Integer.parseInt(c.get(desde + 3)));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Hueco disponible no válido", e);
        }
    }

    /**
     * Huecos de una respuesta {@code OK;<n>;<hueco>…} (los campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra con {@code n}
     */
    public static List<HuecoDisponibleDTO> huecosDesdeCampos(List<String> campos) {
        int n = cantidad(campos, CAMPOS_HUECO);
        List<HuecoDisponibleDTO> huecos = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            huecos.add(huecoDesdeCampos(campos, 1 + i * CAMPOS_HUECO));
        }
        return huecos;
    }

    // ---- Asignación de hueco ----

    /**
     * Lee la respuesta {@code OK;<entrada>;<cita>} (los 21 campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no es 21 o alguno es inválido
     */
    public static AsignacionHuecoResponseDTO asignacionDesdeCampos(List<String> campos) {
        if (campos.size() != CAMPOS_ASIGNACION) {
            throw new IllegalArgumentException(
                    "Se esperaban " + CAMPOS_ASIGNACION + " campos y hay " + campos.size());
        }
        EntradaListaEspera entrada = entradaDesdeCampos(campos, 0);
        Cita cita = ProtocoloCitas.citaDesdeCampos(campos, CAMPOS_ENTRADA);
        return new AsignacionHuecoResponseDTO(entrada, cita);
    }

    // ---- Peticiones (las usa el cliente) ----

    public static String peticionListar(FiltroListaEsperaDTO filtro) {
        FiltroListaEsperaDTO f = filtro == null ? FiltroListaEsperaDTO.SIN_FILTROS : filtro;
        return Protocolo.componer(
                LISTAR_ESPERA,
                texto(f.idTipoPrueba()),
                f.prioridad() == null ? "" : f.prioridad().name(),
                f.estado() == null ? "" : f.estado().name(),
                texto(f.dniPaciente()));
    }

    public static String peticionRegistrar(AltaListaEsperaRequestDTO r) {
        return Protocolo.componer(
                REGISTRAR_ESPERA,
                texto(r.idSolicitud()),
                r.prioridad() == null ? "" : r.prioridad().name(),
                r.observaciones());
    }

    public static String peticionCambiarPrioridad(CambiarPrioridadRequestDTO r) {
        return Protocolo.componer(
                CAMBIAR_PRIORIDAD_ESPERA,
                String.valueOf(r.idEntrada()),
                r.nuevaPrioridad() == null ? "" : r.nuevaPrioridad().name(),
                r.motivo());
    }

    public static String peticionConsultarHuecos(long idEntrada, int idRecurso, LocalDate desde, LocalDate hasta) {
        return Protocolo.componer(
                CONSULTAR_HUECOS_ESPERA,
                String.valueOf(idEntrada),
                String.valueOf(idRecurso),
                texto(desde),
                texto(hasta));
    }

    public static String peticionAsignarHueco(AsignarHuecoRequestDTO r) {
        return Protocolo.componer(
                ASIGNAR_HUECO_ESPERA,
                String.valueOf(r.idEntrada()),
                texto(r.idRecurso()),
                texto(r.inicio()),
                texto(r.duracionMinutos()));
    }

    public static String peticionRetirar(RetirarEntradaRequestDTO r) {
        return Protocolo.componer(
                RETIRAR_ESPERA,
                String.valueOf(r.idEntrada()),
                r.motivo());
    }

    // ---- Respuestas (las usa el servidor y las pruebas) ----

    /** {@code OK;<entrada>}. */
    public static String respuestaOk(EntradaListaEspera entrada) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposEntrada(entrada));
        return Protocolo.componer(campos);
    }

    /** {@code OK;<n>;<entrada1>;<entrada2>…}. */
    public static String respuestaEntradas(List<EntradaListaEspera> entradas) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.add(String.valueOf(entradas.size()));
        entradas.forEach(e -> campos.addAll(camposEntrada(e)));
        return Protocolo.componer(campos);
    }

    /** {@code OK;<n>;<hueco1>;<hueco2>…}. */
    public static String respuestaHuecos(List<HuecoDisponibleDTO> huecos) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.add(String.valueOf(huecos.size()));
        huecos.forEach(h -> campos.addAll(camposHueco(h)));
        return Protocolo.componer(campos);
    }

    /** {@code OK;<entrada>;<cita>}. */
    public static String respuestaAsignacion(AsignacionHuecoResponseDTO res) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposEntrada(res.entrada()));
        campos.addAll(ProtocoloCitas.camposCita(res.cita()));
        return Protocolo.componer(campos);
    }

    /** {@code ERROR;<código>} o {@code ERROR;<código>;<detalle>}. */
    public static String respuestaError(CodigoError codigo, String detalle) {
        return detalle == null || detalle.isEmpty()
                ? Protocolo.componer(Protocolo.ERROR, codigo.name())
                : Protocolo.componer(Protocolo.ERROR, codigo.name(), detalle);
    }

    // ---- Privado ----

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }

    private static String texto(Integer numero) {
        return numero == null ? "" : numero.toString();
    }

    private static String texto(Long numero) {
        return numero == null ? "" : numero.toString();
    }

    private static void comprobarLongitudMinima(List<String> campos, int desde, int necesarios, String mensaje) {
        if (desde < 0 || campos.size() < desde + necesarios) {
            throw new IllegalArgumentException(mensaje);
        }
    }

    private static int cantidad(List<String> campos, int camposPorElemento) {
        if (campos.isEmpty()) {
            throw new IllegalArgumentException("Falta el número de elementos");
        }
        int n;
        try {
            n = Integer.parseInt(campos.get(0));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de elementos no válido", e);
        }
        if (n < 0 || campos.size() != 1 + n * camposPorElemento) {
            throw new IllegalArgumentException("El número de campos no cuadra con " + n + " elementos");
        }
        return n;
    }
}

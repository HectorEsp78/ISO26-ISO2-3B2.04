package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.EstadoAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones del protocolo de CU14 (DEC-120). Usa el mismo formato y escape que
 * {@link Protocolo} (DEC-057).
 *
 * <ul>
 *   <li>{@code <agenda>}: {@code id;idRecurso;fecha;apertura;cierre;estado;observaciones;n;franja…}
 *       (8 campos fijos más las franjas).</li>
 *   <li>{@code <franja>}: 5 campos {@code id;inicio;fin;estado;motivoBloqueo}.</li>
 *   <li>Fecha en ISO ({@code aaaa-mm-dd}) y hora en {@code hh:mm}.</li>
 *   <li>Un campo vacío en una petición significa «no indicado».</li>
 * </ul>
 */
public final class ProtocoloAgendas {

    public static final String CREAR_AGENDA = "CREAR_AGENDA";
    public static final String BUSCAR_AGENDA = "BUSCAR_AGENDA";
    public static final String BUSCAR_AGENDAS = "BUSCAR_AGENDAS";
    public static final String CERRAR_AGENDA = "CERRAR_AGENDA";
    public static final String ELIMINAR_AGENDA = "ELIMINAR_AGENDA";
    public static final String ANADIR_FRANJA = "ANADIR_FRANJA";
    public static final String MODIFICAR_FRANJA = "MODIFICAR_FRANJA";
    public static final String BLOQUEAR_FRANJA = "BLOQUEAR_FRANJA";
    public static final String DESBLOQUEAR_FRANJA = "DESBLOQUEAR_FRANJA";
    public static final String CONSULTAR_DISPONIBILIDAD = "CONSULTAR_DISPONIBILIDAD";

    /** Campos fijos de {@code <agenda>} antes de las franjas. */
    public static final int CAMPOS_AGENDA_FIJOS = 8;
    /** Campos de cada {@code <franja>}. */
    public static final int CAMPOS_FRANJA = 5;

    /** Nombres de los campos que se indican en los errores de campo. */
    public static final String CAMPO_ID = "id";
    public static final String CAMPO_RECURSO = "idRecurso";
    public static final String CAMPO_FECHA = "fecha";
    public static final String CAMPO_APERTURA = "apertura";
    public static final String CAMPO_CIERRE = "cierre";
    public static final String CAMPO_OBSERVACIONES = "observaciones";
    public static final String CAMPO_ID_AGENDA = "idAgenda";
    public static final String CAMPO_ID_FRANJA = "idFranja";
    public static final String CAMPO_INICIO = "inicio";
    public static final String CAMPO_FIN = "fin";
    public static final String CAMPO_ESTADO = "estado";
    public static final String CAMPO_MOTIVO = "motivo";
    public static final String CAMPO_DESDE = "desde";
    public static final String CAMPO_HASTA = "hasta";

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private ProtocoloAgendas() {
    }

    // ---- Fechas ----

    /** Fecha en el formato del protocolo, o cadena vacía si es {@code null}. */
    public static String texto(LocalDate fecha) {
        return fecha == null ? "" : fecha.toString();
    }

    /** Hora en el formato del protocolo, o cadena vacía si es {@code null}. */
    public static String texto(LocalTime hora) {
        return hora == null ? "" : hora.format(HORA);
    }

    // ---- Agenda ----

    /** Los campos fijos y las franjas de una agenda. */
    public static List<String> camposAgenda(Agenda agenda) {
        List<String> campos = new ArrayList<>(List.of(
                String.valueOf(agenda.id()),
                String.valueOf(agenda.idRecurso()),
                texto(agenda.fecha()),
                texto(agenda.apertura()),
                texto(agenda.cierre()),
                agenda.estado().name(),
                agenda.observaciones(),
                String.valueOf(agenda.franjas().size())));
        agenda.franjas().forEach(franja -> campos.addAll(camposFranja(franja)));
        return campos;
    }

    /** Los 5 campos de una franja. */
    public static List<String> camposFranja(FranjaAgenda franja) {
        return List.of(
                String.valueOf(franja.id()),
                texto(franja.inicio()),
                texto(franja.fin()),
                franja.estado().name(),
                franja.motivoBloqueo());
    }

    /**
     * Construye una agenda a partir de los campos que empiezan en la posición indicada.
     *
     * @throws IllegalArgumentException si faltan campos o alguno no tiene el formato correcto
     */
    public static Agenda agendaDesdeCampos(List<String> c, int desde) {
        if (c.size() - desde < CAMPOS_AGENDA_FIJOS) {
            throw new IllegalArgumentException("Agenda incompleta");
        }
        try {
            int franjas = Integer.parseInt(c.get(desde + 7));
            if (franjas < 0 || c.size() - desde != CAMPOS_AGENDA_FIJOS + franjas * CAMPOS_FRANJA) {
                throw new IllegalArgumentException("El número de franjas no cuadra");
            }
            List<FranjaAgenda> lista = new ArrayList<>(franjas);
            for (int i = 0; i < franjas; i++) {
                int p = desde + CAMPOS_AGENDA_FIJOS + i * CAMPOS_FRANJA;
                lista.add(new FranjaAgenda(
                        Long.parseLong(c.get(p)),
                        LocalTime.parse(c.get(p + 1), HORA),
                        LocalTime.parse(c.get(p + 2), HORA),
                        EstadoFranja.valueOf(c.get(p + 3)),
                        c.get(p + 4)));
            }
            return new Agenda(
                    Long.parseLong(c.get(desde)),
                    Integer.parseInt(c.get(desde + 1)),
                    LocalDate.parse(c.get(desde + 2)),
                    LocalTime.parse(c.get(desde + 3), HORA),
                    LocalTime.parse(c.get(desde + 4), HORA),
                    EstadoAgenda.valueOf(c.get(desde + 5)),
                    c.get(desde + 6),
                    lista);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Agenda no válida", e);
        }
    }

    /**
     * Agendas de una respuesta {@code OK;n;<agenda>…} (los campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra con {@code n}
     */
    public static List<Agenda> agendasDesdeCampos(List<String> campos) {
        if (campos.isEmpty()) {
            throw new IllegalArgumentException("Falta el número de agendas");
        }
        int n;
        try {
            n = Integer.parseInt(campos.get(0));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de agendas no válido: " + campos.get(0), e);
        }
        if (n < 0) {
            throw new IllegalArgumentException("Número de agendas no válido: " + n);
        }
        List<Agenda> agendas = new ArrayList<>(n);
        int posicion = 1;
        for (int i = 0; i < n; i++) {
            int tam = tamAgenda(campos, posicion);
            agendas.add(agendaDesdeCampos(campos.subList(posicion, posicion + tam), 0));
            posicion += tam;
        }
        if (posicion != campos.size()) {
            throw new IllegalArgumentException("Sobran campos al leer las agendas");
        }
        return agendas;
    }

    /**
     * Número de campos que ocupa la agenda que empieza en {@code desde}, contando sus franjas.
     *
     * @throws IllegalArgumentException si faltan campos o el número de franjas no cuadra
     */
    private static int tamAgenda(List<String> campos, int desde) {
        if (campos.size() - desde < CAMPOS_AGENDA_FIJOS) {
            throw new IllegalArgumentException("Agenda incompleta");
        }
        int franjas;
        try {
            franjas = Integer.parseInt(campos.get(desde + 7));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de franjas no válido", e);
        }
        int tam = CAMPOS_AGENDA_FIJOS + franjas * CAMPOS_FRANJA;
        if (franjas < 0 || campos.size() - desde < tam) {
            throw new IllegalArgumentException("El número de franjas no cuadra");
        }
        return tam;
    }

    // ---- Peticiones (las usa el cliente) ----

    public static String peticionCrear(DatosAgenda datos) {
        return Protocolo.componer(CREAR_AGENDA, texto(datos.idRecurso()), texto(datos.fecha()),
                texto(datos.apertura()), texto(datos.cierre()), texto(datos.observaciones()));
    }

    public static String peticionBuscar(Integer idRecurso, LocalDate fecha) {
        return Protocolo.componer(BUSCAR_AGENDA, texto(idRecurso), texto(fecha));
    }

    public static String peticionBuscarRango(Integer idRecurso, LocalDate desde, LocalDate hasta) {
        return Protocolo.componer(BUSCAR_AGENDAS, texto(idRecurso), texto(desde), texto(hasta));
    }

    public static String peticionCerrar(long id) {
        return Protocolo.componer(CERRAR_AGENDA, String.valueOf(id));
    }

    public static String peticionEliminar(long id) {
        return Protocolo.componer(ELIMINAR_AGENDA, String.valueOf(id));
    }

    public static String peticionAnadirFranja(long idAgenda, DatosFranja datos) {
        return Protocolo.componer(ANADIR_FRANJA, String.valueOf(idAgenda), texto(datos.inicio()),
                texto(datos.fin()), texto(datos.estado()), texto(datos.motivoBloqueo()));
    }

    public static String peticionModificarFranja(long idAgenda, long idFranja, DatosFranja datos) {
        return Protocolo.componer(MODIFICAR_FRANJA, String.valueOf(idAgenda), String.valueOf(idFranja),
                texto(datos.inicio()), texto(datos.fin()), texto(datos.estado()), texto(datos.motivoBloqueo()));
    }

    public static String peticionBloquearFranja(long idAgenda, long idFranja, String motivo) {
        return Protocolo.componer(BLOQUEAR_FRANJA, String.valueOf(idAgenda), String.valueOf(idFranja), motivo);
    }

    public static String peticionDesbloquearFranja(long idAgenda, long idFranja) {
        return Protocolo.componer(DESBLOQUEAR_FRANJA, String.valueOf(idAgenda), String.valueOf(idFranja));
    }

    public static String peticionConsultarDisponibilidad(Integer idRecurso, LocalDate desde, LocalDate hasta) {
        return Protocolo.componer(CONSULTAR_DISPONIBILIDAD, texto(idRecurso), texto(desde), texto(hasta));
    }

    // ---- Respuestas (las usa el servidor) ----

    /** {@code OK;<agenda>}. */
    public static String respuestaOk(Agenda agenda) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposAgenda(agenda));
        return Protocolo.componer(campos);
    }

    /** {@code OK} sin datos, para {@link #ELIMINAR_AGENDA}. */
    public static String respuestaOk() {
        return Protocolo.componer(Protocolo.OK);
    }

    /** {@code OK;<n>;<agenda>…}. */
    public static String respuestaAgendas(List<Agenda> agendas) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.add(String.valueOf(agendas.size()));
        agendas.forEach(agenda -> campos.addAll(camposAgenda(agenda)));
        return Protocolo.componer(campos);
    }

    /** {@code ERROR;<código>} o {@code ERROR;<código>;<detalle>}. */
    public static String respuestaError(CodigoError codigo, String detalle) {
        return detalle == null || detalle.isEmpty()
                ? Protocolo.componer(Protocolo.ERROR, codigo.name())
                : Protocolo.componer(Protocolo.ERROR, codigo.name(), detalle);
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }

    private static String texto(Integer numero) {
        return numero == null ? "" : numero.toString();
    }

    private static String texto(EstadoFranja estado) {
        return estado == null ? "" : estado.name();
    }
}

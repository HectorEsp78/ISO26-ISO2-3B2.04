package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioAgendas;
import es.uclm.esi.iso2.cliente.servicio.ServicioAgendas;
import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU14 (como {@link GestorCitasCliente} en CU13, DEC-059).
 *
 * <p>Comprueba lo que ha escrito el usuario (que no falte nada y que el formato sea correcto), llama
 * al {@link ServicioAgendas} y traduce el resultado a mensajes. Las reglas de negocio (recurso que
 * existe, fecha no pasada, solapes de franjas...) las decide el servidor, que es quien tiene los
 * datos. Las pantallas JavaFX solo muestran lo que devuelve esta clase, así que se puede probar con
 * JUnit.</p>
 */
public class GestorAgendasCliente {

    /** Longitud máxima de las observaciones de la agenda (DEC-118). */
    public static final int MAX_OBSERVACIONES = 500;
    /** Longitud máxima del motivo de bloqueo (DEC-118). */
    public static final int MAX_MOTIVO = 255;

    private final ServicioAgendas servicio;
    private final Clock reloj;
    private List<Recurso> recursos = List.of();

    public GestorAgendasCliente(ServicioAgendas servicio) {
        this(servicio, Clock.systemDefaultZone());
    }

    /** Permite fijar el momento actual en las pruebas. */
    public GestorAgendasCliente(ServicioAgendas servicio, Clock reloj) {
        this.servicio = servicio;
        this.reloj = reloj;
    }

    /** Recursos cargados con {@link #cargarRecursos()}, o vacío si todavía no se ha cargado. */
    public List<Recurso> recursos() {
        return recursos;
    }

    /** Pide al servidor las salas y equipos para el desplegable. */
    public ResultadoAgendas<List<Recurso>> cargarRecursos() {
        return llamar(() -> servicio.listarRecursos(), lista -> {
            recursos = List.copyOf(lista);
            return lista.isEmpty() ? "No hay recursos disponibles." : "Recursos cargados.";
        });
    }

    /** Busca la agenda de un recurso y un día. */
    public ResultadoAgendas<Agenda> buscar(Recurso recurso, String fecha) {
        Errores errores = new Errores();
        Integer idRecurso = recursoObligatorio(recurso, errores);
        LocalDate dia = fechaObligatoria(fecha, ProtocoloAgendas.CAMPO_FECHA, errores);
        if (!errores.vacio()) {
            return errores.resultado();
        }
        return llamar(() -> servicio.buscar(idRecurso, dia), agenda -> "Agenda del " + fecha(agenda)
                + " para " + nombreRecurso(agenda.idRecurso()) + " (" + FormatosAgendas.estado(agenda.estado())
                + ").");
    }

    /** Agendas de un recurso en un rango de fechas; las fechas son opcionales. */
    public ResultadoAgendas<List<Agenda>> buscarRango(Recurso recurso, String desde, String hasta) {
        Errores errores = new Errores();
        Integer idRecurso = recursoObligatorio(recurso, errores);
        LocalDate fechaDesde = fechaOpcional(desde, ProtocoloAgendas.CAMPO_DESDE, errores);
        LocalDate fechaHasta = fechaOpcional(hasta, ProtocoloAgendas.CAMPO_HASTA, errores);
        if (fechaDesde != null && fechaHasta != null && fechaHasta.isBefore(fechaDesde)) {
            errores.malo(ProtocoloAgendas.CAMPO_HASTA);
        }
        if (!errores.vacio()) {
            return errores.resultado();
        }
        return llamar(() -> servicio.buscarRango(idRecurso, fechaDesde, fechaHasta), lista -> switch (lista.size()) {
            case 0 -> "No hay ninguna agenda con esos filtros.";
            case 1 -> "Se ha encontrado 1 agenda.";
            default -> "Se han encontrado " + lista.size() + " agendas.";
        });
    }

    /** Flujo básico: crea una agenda nueva. */
    public ResultadoAgendas<Agenda> crear(EntradaAgenda entrada) {
        Errores errores = new Errores();
        Integer idRecurso = recursoObligatorio(entrada.recurso(), errores);
        LocalDate fecha = fechaObligatoria(entrada.fecha(), ProtocoloAgendas.CAMPO_FECHA, errores);
        LocalTime apertura = horaObligatoria(entrada.apertura(), ProtocoloAgendas.CAMPO_APERTURA, errores);
        LocalTime cierre = horaObligatoria(entrada.cierre(), ProtocoloAgendas.CAMPO_CIERRE, errores);
        if (apertura != null && cierre != null && !apertura.isBefore(cierre)) {
            errores.malo(ProtocoloAgendas.CAMPO_APERTURA);
        }
        if (entrada.observaciones() != null
                && entrada.observaciones().strip().length() > MAX_OBSERVACIONES) {
            errores.malo(ProtocoloAgendas.CAMPO_OBSERVACIONES);
        }
        if (!errores.vacio()) {
            return errores.resultado();
        }
        if (fecha.isBefore(LocalDate.now(reloj))) {
            return error(CodigoError.FECHA_PASADA, ProtocoloAgendas.CAMPO_FECHA);
        }
        DatosAgenda datos = new DatosAgenda(idRecurso, fecha, apertura, cierre, entrada.observaciones());
        return llamar(() -> servicio.crear(datos), agenda -> "Agenda nº " + agenda.id() + " del "
                + fecha(agenda) + " para " + nombreRecurso(agenda.idRecurso()) + " creada.");
    }

    /** Cierra la agenda: deja de admitir citas y cambios. */
    public ResultadoAgendas<Agenda> cerrar(long id) {
        return llamar(() -> servicio.cerrar(id), agenda -> "Agenda nº " + agenda.id()
                + " cerrada: ya no admite citas ni cambios.");
    }

    /** Borra la agenda y sus franjas. */
    public ResultadoAgendas<Void> eliminar(long id) {
        return llamarVoid(() -> servicio.eliminar(id), "Agenda nº " + id + " eliminada.");
    }

    /** Añade una franja a una agenda abierta. */
    public ResultadoAgendas<Agenda> anadirFranja(long idAgenda, EntradaFranja entrada) {
        Errores errores = new Errores();
        DatosFranja datos = leerFranja(entrada, errores);
        if (!errores.vacio()) {
            return errores.resultado();
        }
        return llamar(() -> servicio.anadirFranja(idAgenda, datos), agenda -> "Franja añadida a la agenda del "
                + fecha(agenda) + ".");
    }

    /** Modifica una franja existente de una agenda abierta. */
    public ResultadoAgendas<Agenda> modificarFranja(long idAgenda, long idFranja, EntradaFranja entrada) {
        Errores errores = new Errores();
        DatosFranja datos = leerFranja(entrada, errores);
        if (!errores.vacio()) {
            return errores.resultado();
        }
        return llamar(() -> servicio.modificarFranja(idAgenda, idFranja, datos), agenda -> "Franja modificada en la"
                + " agenda del " + fecha(agenda) + ".");
    }

    /** Bloquea una franja con un motivo obligatorio. */
    public ResultadoAgendas<Agenda> bloquearFranja(long idAgenda, long idFranja, String motivo) {
        String m = motivo == null ? "" : motivo.strip();
        if (m.isEmpty()) {
            return error(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAgendas.CAMPO_MOTIVO);
        }
        if (m.length() > MAX_MOTIVO) {
            return error(CodigoError.CAMPO_NO_VALIDO, ProtocoloAgendas.CAMPO_MOTIVO);
        }
        return llamar(() -> servicio.bloquearFranja(idAgenda, idFranja, m), agenda -> "Franja bloqueada.");
    }

    /** Desbloquea una franja y vacía su motivo. */
    public ResultadoAgendas<Agenda> desbloquearFranja(long idAgenda, long idFranja) {
        return llamar(() -> servicio.desbloquearFranja(idAgenda, idFranja), agenda -> "Franja desbloqueada.");
    }

    /** Consulta de solo lectura de las franjas disponibles de un recurso en un rango de fechas. */
    public ResultadoAgendas<List<Agenda>> consultarDisponibilidad(Recurso recurso, String desde, String hasta) {
        Errores errores = new Errores();
        Integer idRecurso = recursoObligatorio(recurso, errores);
        LocalDate fechaDesde = fechaOpcional(desde, ProtocoloAgendas.CAMPO_DESDE, errores);
        LocalDate fechaHasta = fechaOpcional(hasta, ProtocoloAgendas.CAMPO_HASTA, errores);
        if (fechaDesde != null && fechaHasta != null && fechaHasta.isBefore(fechaDesde)) {
            errores.malo(ProtocoloAgendas.CAMPO_HASTA);
        }
        if (!errores.vacio()) {
            return errores.resultado();
        }
        return llamar(() -> servicio.consultarDisponibilidad(idRecurso, fechaDesde, fechaHasta), lista -> {
            int franjas = lista.stream().mapToInt(agenda -> agenda.franjas().size()).sum();
            return switch (franjas) {
                case 0 -> "No hay ninguna franja disponible para citar en ese rango.";
                case 1 -> "Hay 1 franja disponible para citar.";
                default -> "Hay " + franjas + " franjas disponibles para citar.";
            };
        });
    }

    /** Solo se pueden cambiar las franjas de una agenda existente y abierta. */
    public boolean puedeAdministrar(Agenda agenda) {
        return agenda != null && !agenda.cerrada();
    }

    /** Nombre del recurso, o «Recurso nº id» si no está en el catálogo. */
    public String nombreRecurso(int id) {
        return recursos.stream().filter(recurso -> recurso.id() == id).map(Recurso::nombre).findFirst()
                .orElse("Recurso nº " + id);
    }

    // ---- Lectura del formulario ----

    /** Comprueba inicio, fin, estado y motivo, y añade a {@code errores} los campos que fallan. */
    private static DatosFranja leerFranja(EntradaFranja entrada, Errores errores) {
        LocalTime inicio = horaObligatoria(entrada.inicio(), ProtocoloAgendas.CAMPO_INICIO, errores);
        LocalTime fin = horaObligatoria(entrada.fin(), ProtocoloAgendas.CAMPO_FIN, errores);
        if (inicio != null && fin != null && !inicio.isBefore(fin)) {
            errores.malo(ProtocoloAgendas.CAMPO_INICIO);
        }
        EstadoFranja estado = entrada.estado() == null ? EstadoFranja.DISPONIBLE : entrada.estado();
        String motivo = "";
        if (estado == EstadoFranja.BLOQUEADA) {
            motivo = entrada.motivoBloqueo() == null ? "" : entrada.motivoBloqueo().strip();
            if (motivo.isEmpty()) {
                errores.falta(ProtocoloAgendas.CAMPO_MOTIVO);
            } else if (motivo.length() > MAX_MOTIVO) {
                errores.malo(ProtocoloAgendas.CAMPO_MOTIVO);
            }
        }
        return new DatosFranja(inicio, fin, estado, motivo);
    }

    private static Integer recursoObligatorio(Recurso recurso, Errores errores) {
        if (recurso == null) {
            errores.falta(ProtocoloAgendas.CAMPO_RECURSO);
            return null;
        }
        return recurso.id();
    }

    private static LocalDate fechaObligatoria(String texto, String campo, Errores errores) {
        if (vacio(texto)) {
            errores.falta(campo);
            return null;
        }
        return fechaOpcional(texto, campo, errores);
    }

    private static LocalDate fechaOpcional(String texto, String campo, Errores errores) {
        if (vacio(texto)) {
            return null;
        }
        try {
            return LocalDate.parse(texto.strip(), Formatos.FECHA_PANTALLA);
        } catch (DateTimeParseException e) {
            errores.malo(campo);
            return null;
        }
    }

    private static LocalTime horaObligatoria(String texto, String campo, Errores errores) {
        if (vacio(texto)) {
            errores.falta(campo);
            return null;
        }
        try {
            return LocalTime.parse(texto.strip(), FormatosAgendas.HORA_PANTALLA);
        } catch (DateTimeParseException e) {
            errores.malo(campo);
            return null;
        }
    }

    private static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private static String fecha(Agenda agenda) {
        return FormatosAgendas.fecha(agenda.fecha());
    }

    // ---- Resultados ----

    private <T> ResultadoAgendas<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T valor = operacion.get();
            return ResultadoAgendas.correcto(valor, mensajeExito.apply(valor));
        } catch (ExcepcionServicioAgendas e) {
            return error(e.codigo(), e.detalle());
        }
    }

    private ResultadoAgendas<Void> llamarVoid(Runnable operacion, String mensajeExito) {
        try {
            operacion.run();
            return ResultadoAgendas.correcto(null, mensajeExito);
        } catch (ExcepcionServicioAgendas e) {
            return error(e.codigo(), e.detalle());
        }
    }

    private static <T> ResultadoAgendas<T> error(CodigoError codigo, String detalle) {
        return ResultadoAgendas.error(MensajesAgendas.mensaje(codigo, detalle), camposAfectados(codigo, detalle));
    }

    /** Campos del formulario que hay que señalar para un error del servidor. */
    static List<String> camposAfectados(CodigoError codigo, String detalle) {
        return switch (codigo) {
            case CAMPO_OBLIGATORIO, CAMPO_NO_VALIDO -> detalle == null ? List.of() : List.of(detalle);
            case FECHA_PASADA -> List.of(ProtocoloAgendas.CAMPO_FECHA);
            case AGENDA_YA_EXISTE -> List.of(ProtocoloAgendas.CAMPO_RECURSO, ProtocoloAgendas.CAMPO_FECHA);
            case FRANJA_SOLAPADA -> List.of(ProtocoloAgendas.CAMPO_INICIO, ProtocoloAgendas.CAMPO_FIN);
            default -> List.of();
        };
    }

    /**
     * Errores de validación: los campos que faltan (obligatorios vacíos) y los que tienen un formato
     * no válido. El mensaje explica el primero y la lista contiene todos para marcarlos en pantalla.
     */
    private static final class Errores {

        private final List<String> faltan = new ArrayList<>();
        private final List<String> malos = new ArrayList<>();

        void falta(String campo) {
            faltan.add(campo);
        }

        void malo(String campo) {
            malos.add(campo);
        }

        boolean vacio() {
            return faltan.isEmpty() && malos.isEmpty();
        }

        <T> ResultadoAgendas<T> resultado() {
            boolean obligatorio = !faltan.isEmpty();
            String primero = obligatorio ? faltan.get(0) : malos.get(0);
            CodigoError codigo = obligatorio ? CodigoError.CAMPO_OBLIGATORIO : CodigoError.CAMPO_NO_VALIDO;
            String mensaje = MensajesAgendas.mensaje(codigo, primero);
            List<String> todos = new ArrayList<>(faltan);
            todos.addAll(malos);
            if (todos.size() > 1) {
                mensaje += " Revisa también los demás campos marcados.";
            }
            return ResultadoAgendas.error(mensaje, todos);
        }
    }
}

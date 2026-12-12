package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioListasEspera;
import es.uclm.esi.iso2.cliente.servicio.IServicioListasEspera;
import es.uclm.esi.iso2.comun.dominio.AltaListaEsperaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AsignacionHuecoResponseDTO;
import es.uclm.esi.iso2.comun.dominio.AsignarHuecoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CambiarPrioridadRequestDTO;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.HuecoDisponibleDTO;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.RetirarEntradaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloListasEspera;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU15 (Administrar listas de espera).
 *
 * <p>Valida los formatos de entrada en pantalla, delega en {@link IServicioListasEspera} y traduce
 * resultados y errores a mensajes claros para el personal administrativo (DEC-059 y DEC-060).</p>
 */
public class GestorListasEsperaCliente {

    public static final int MAX_MOTIVO = 255;
    public static final int MAX_OBSERVACIONES = 500;

    private final IServicioListasEspera servicio;
    private List<TipoPrueba> tiposPrueba = List.of();
    private List<Recurso> recursos = List.of();

    public GestorListasEsperaCliente(IServicioListasEspera servicio) {
        this.servicio = servicio;
    }

    /** Carga los catálogos de tipos de prueba y recursos desde el servidor. */
    public ResultadoListaEspera<Void> cargarCatalogos() {
        try {
            tiposPrueba = List.copyOf(servicio.listarTiposPrueba());
            recursos = List.copyOf(servicio.listarRecursos());
            return ResultadoListaEspera.correcto(null, "Catálogos cargados.");
        } catch (ExcepcionServicioListasEspera e) {
            return error(e.codigo(), e.detalle());
        }
    }

    public List<TipoPrueba> tiposPrueba() {
        return tiposPrueba;
    }

    public List<Recurso> recursos() {
        return recursos;
    }

    /** Nombre del tipo de prueba, o «Prueba nº id» si no está en el catálogo. */
    public String nombreTipoPrueba(int id) {
        return tiposPrueba.stream()
                .filter(t -> t.id() == id)
                .map(TipoPrueba::nombre)
                .findFirst()
                .orElse("Prueba nº " + id);
    }

    /** Duración estimada en minutos del tipo de prueba, o {@code 30} si no está en el catálogo. */
    public int duracionTipoPrueba(int id) {
        return tiposPrueba.stream()
                .filter(t -> t.id() == id)
                .mapToInt(TipoPrueba::duracionMinutos)
                .findFirst()
                .orElse(30);
    }

    /** Nombre del recurso, o «Recurso nº id» si no está en el catálogo. */
    public String nombreRecurso(int id) {
        return recursos.stream()
                .filter(r -> r.id() == id)
                .map(Recurso::nombre)
                .findFirst()
                .orElse("Recurso nº " + id);
    }

    /** Solo las entradas en estado {@code EN_ESPERA} permiten cambiar prioridad, asignar hueco o retirar (RN-09). */
    public boolean puedeGestionar(EntradaListaEspera entrada) {
        return entrada != null && entrada.enEspera();
    }

    /** Flujo 6.1: consulta y filtra la lista de espera ordenada por prioridad y antigüedad (RN-04). */
    public ResultadoListaEspera<List<EntradaListaEspera>> buscar(FiltroListaEsperaDTO filtro) {
        FiltroListaEsperaDTO f = filtro == null ? FiltroListaEsperaDTO.SIN_FILTROS : filtro;
        String dni = f.dniPaciente() == null ? "" : Paciente.normalizarDni(f.dniPaciente());
        if (!dni.isEmpty() && !ValidadorPaciente.dniValido(dni)) {
            return error(CodigoError.CAMPO_NO_VALIDO, ProtocoloListasEspera.CAMPO_DNI);
        }
        FiltroListaEsperaDTO normalizado = new FiltroListaEsperaDTO(
                f.idTipoPrueba(), f.prioridad(), f.estado(), dni.isEmpty() ? null : dni);
        return llamar(() -> servicio.buscarEntradas(normalizado), lista -> switch (lista.size()) {
            case 0 -> "No se han encontrado entradas para los criterios indicados.";
            case 1 -> "Se ha encontrado 1 entrada en la lista de espera.";
            default -> "Se han encontrado " + lista.size() + " entradas en la lista de espera.";
        });
    }

    /** Flujo 6.2: registra una solicitud pendiente en la lista de espera. */
    public ResultadoListaEspera<EntradaListaEspera> registrar(String idSolicitud, Prioridad prioridad,
            String observaciones) {
        Errores errores = new Errores();
        Long id = largoPositivoObligatorio(idSolicitud, ProtocoloListasEspera.CAMPO_SOLICITUD, errores);
        String obs = observaciones == null ? "" : observaciones.strip();
        if (obs.length() > MAX_OBSERVACIONES) {
            errores.malo(ProtocoloListasEspera.CAMPO_OBSERVACIONES);
        }
        if (!errores.vacio()) {
            return errores.resultado();
        }
        AltaListaEsperaRequestDTO req = new AltaListaEsperaRequestDTO(id, prioridad, obs);
        return llamar(() -> servicio.registrarEntrada(req), entrada -> "Entrada nº " + entrada.id()
                + " registrada en lista de espera para " + FormatosListasEspera.codigoSolicitud(entrada.idSolicitud())
                + ".");
    }

    /** Flujo 6.3: modifica la prioridad de una entrada {@code EN_ESPERA} conservando su antigüedad (RN-05). */
    public ResultadoListaEspera<EntradaListaEspera> cambiarPrioridad(long idEntrada, Prioridad nueva, String motivo) {
        Errores errores = new Errores();
        if (nueva == null) {
            errores.falta(ProtocoloListasEspera.CAMPO_PRIORIDAD);
        }
        String m = motivoObligatorio(motivo, errores);
        if (!errores.vacio()) {
            return errores.resultado();
        }
        CambiarPrioridadRequestDTO req = new CambiarPrioridadRequestDTO(idEntrada, nueva, m);
        return llamar(() -> servicio.cambiarPrioridad(req), entrada -> "Prioridad de la entrada nº " + entrada.id()
                + " actualizada a " + FormatosListasEspera.prioridad(entrada.prioridad()) + ".");
    }

    /** Flujo 6.4 (pasos 1-4): consulta huecos libres de un recurso en el rango de fechas indicado. */
    public ResultadoListaEspera<List<HuecoDisponibleDTO>> consultarHuecos(long idEntrada, Integer idRecurso,
            String desde, String hasta) {
        Errores errores = new Errores();
        if (idRecurso == null) {
            errores.falta(ProtocoloListasEspera.CAMPO_RECURSO);
        }
        LocalDate fechaDesde = fechaObligatoria(desde, ProtocoloListasEspera.CAMPO_DESDE, errores);
        LocalDate fechaHasta = fechaObligatoria(hasta, ProtocoloListasEspera.CAMPO_HASTA, errores);
        if (fechaDesde != null && fechaHasta != null && fechaHasta.isBefore(fechaDesde)) {
            errores.malo(ProtocoloListasEspera.CAMPO_HASTA);
        }
        if (!errores.vacio()) {
            return errores.resultado();
        }
        return llamar(() -> servicio.consultarHuecos(idEntrada, idRecurso, fechaDesde, fechaHasta), lista -> switch (lista.size()) {
            case 0 -> "No hay huecos disponibles para el recurso y rango de fechas indicados.";
            case 1 -> "Hay 1 hueco disponible.";
            default -> "Hay " + lista.size() + " huecos disponibles.";
        });
    }

    /** Flujo 6.4 (pasos 5-7): asigna atómicamente un hueco disponible a la entrada en espera (RN-07). */
    public ResultadoListaEspera<AsignacionHuecoResponseDTO> asignarHueco(long idEntrada, Integer idRecurso,
            LocalDateTime inicio, String duracion) {
        Errores errores = new Errores();
        if (idRecurso == null) {
            errores.falta(ProtocoloListasEspera.CAMPO_RECURSO);
        }
        if (inicio == null) {
            errores.falta(ProtocoloListasEspera.CAMPO_INICIO);
        }
        Integer dur = enteroPositivoOpcional(duracion, ProtocoloListasEspera.CAMPO_DURACION, errores);
        if (!errores.vacio()) {
            return errores.resultado();
        }
        AsignarHuecoRequestDTO req = new AsignarHuecoRequestDTO(idEntrada, idRecurso, inicio, dur);
        return llamar(() -> servicio.asignarHueco(req), res -> "Cita nº " + res.cita().id()
                + " asignada para el " + FormatosListasEspera.fechaHora(res.cita().inicio()) + " en "
                + nombreRecurso(res.cita().idRecurso()) + ".");
    }

    /** Flujo 6.5: retira de forma lógica una entrada {@code EN_ESPERA} con motivo obligatorio (RN-08). */
    public ResultadoListaEspera<EntradaListaEspera> retirar(long idEntrada, String motivo) {
        Errores errores = new Errores();
        String m = motivoObligatorio(motivo, errores);
        if (!errores.vacio()) {
            return errores.resultado();
        }
        RetirarEntradaRequestDTO req = new RetirarEntradaRequestDTO(idEntrada, m);
        return llamar(() -> servicio.retirarEntrada(req), entrada -> "Entrada nº " + entrada.id()
                + " retirada de la lista de espera.");
    }

    // ---- Validación de campos ----

    private static Long largoPositivoObligatorio(String texto, String campo, Errores errores) {
        if (vacio(texto)) {
            errores.falta(campo);
            return null;
        }
        try {
            long valor = Long.parseLong(texto.strip());
            if (valor <= 0) {
                errores.malo(campo);
                return null;
            }
            return valor;
        } catch (NumberFormatException e) {
            errores.malo(campo);
            return null;
        }
    }

    private static Integer enteroPositivoOpcional(String texto, String campo, Errores errores) {
        if (vacio(texto)) {
            return null;
        }
        try {
            int valor = Integer.parseInt(texto.strip());
            if (valor <= 0) {
                errores.malo(campo);
                return null;
            }
            return valor;
        } catch (NumberFormatException e) {
            errores.malo(campo);
            return null;
        }
    }

    private static LocalDate fechaObligatoria(String texto, String campo, Errores errores) {
        if (vacio(texto)) {
            errores.falta(campo);
            return null;
        }
        try {
            return LocalDate.parse(texto.strip(), Formatos.FECHA_PANTALLA);
        } catch (DateTimeParseException e) {
            errores.malo(campo);
            return null;
        }
    }

    private static String motivoObligatorio(String motivo, Errores errores) {
        String m = motivo == null ? "" : motivo.strip();
        if (m.isEmpty()) {
            errores.falta(ProtocoloListasEspera.CAMPO_MOTIVO);
            return "";
        }
        if (m.length() > MAX_MOTIVO) {
            errores.malo(ProtocoloListasEspera.CAMPO_MOTIVO);
            return "";
        }
        return m;
    }

    private static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }

    // ---- Resultados ----

    private <T> ResultadoListaEspera<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T valor = operacion.get();
            return ResultadoListaEspera.correcto(valor, mensajeExito.apply(valor));
        } catch (ExcepcionServicioListasEspera e) {
            return error(e.codigo(), e.detalle());
        }
    }

    private static <T> ResultadoListaEspera<T> error(CodigoError codigo, String detalle) {
        return ResultadoListaEspera.error(MensajesListasEspera.mensaje(codigo, detalle),
                camposAfectados(codigo, detalle));
    }

    /** Campos del formulario que hay que señalar para un error del servidor. */
    static List<String> camposAfectados(CodigoError codigo, String detalle) {
        return switch (codigo) {
            case CAMPO_OBLIGATORIO, CAMPO_NO_VALIDO -> detalle == null ? List.of() : List.of(detalle);
            case PRIORIDAD_SIN_CAMBIO -> List.of(ProtocoloListasEspera.CAMPO_PRIORIDAD);
            case ENTRADA_ESPERA_DUPLICADA, SOLICITUD_NO_ENCONTRADA, SOLICITUD_NO_MODIFICABLE ->
                    List.of(ProtocoloListasEspera.CAMPO_SOLICITUD);
            case FUERA_DE_AGENDA, FUERA_DE_HORARIO, FECHA_PASADA, SOLAPE_RECURSO, SOLAPE_PACIENTE ->
                    List.of(ProtocoloListasEspera.CAMPO_INICIO);
            default -> List.of();
        };
    }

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

        <T> ResultadoListaEspera<T> resultado() {
            boolean obligatorio = !faltan.isEmpty();
            String primero = obligatorio ? faltan.get(0) : malos.get(0);
            CodigoError codigo = obligatorio ? CodigoError.CAMPO_OBLIGATORIO : CodigoError.CAMPO_NO_VALIDO;
            String mensaje = MensajesListasEspera.mensaje(codigo, primero);
            List<String> todos = new ArrayList<>(faltan);
            todos.addAll(malos);
            if (todos.size() > 1) {
                mensaje += " Revisa también los demás campos marcados.";
            }
            return ResultadoListaEspera.error(mensaje, todos);
        }
    }
}

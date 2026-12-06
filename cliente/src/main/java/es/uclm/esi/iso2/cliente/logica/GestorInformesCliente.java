package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionInformes;
import es.uclm.esi.iso2.cliente.servicio.FiltroInformes;
import es.uclm.esi.iso2.cliente.servicio.ImagenConContenido;
import es.uclm.esi.iso2.cliente.servicio.ServicioInformes;
import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.ErrorInforme;
import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.ValidadorInforme;
import es.uclm.esi.iso2.comun.dominio.ValidadorPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU09 (DEC-073).
 *
 * <p>Valida los datos antes de enviarlos, llama al {@link ServicioInformes} y traduce el
 * resultado a mensajes. Las pantallas JavaFX solo muestran lo que devuelve esta clase.</p>
 */
public class GestorInformesCliente {

    private final ServicioInformes servicio;
    private final ValidadorInforme validador;
    private final ValidadorPaciente validadorPaciente;

    public GestorInformesCliente(ServicioInformes servicio) {
        this(servicio, new ValidadorInforme(), new ValidadorPaciente());
    }

    public GestorInformesCliente(ServicioInformes servicio, ValidadorInforme validador,
            ValidadorPaciente validadorPaciente) {
        this.servicio = servicio;
        this.validador = validador;
        this.validadorPaciente = validadorPaciente;
    }

    /** Flujo 6.1: crea el informe de una prueba. {@code idPrueba} es el texto escrito por el médico. */
    public ResultadoInformes<Informe> crear(String idPrueba, String hallazgos, String conclusion) {
        Long prueba = leerNumero(idPrueba);
        if (prueba == null) {
            return errorDeCampo(idPrueba, MensajesErrorInformes.CAMPO_PRUEBA);
        }
        String h = validador.normalizar(hallazgos);
        String c = validador.normalizar(conclusion);
        Optional<ErrorInforme> error = validador.validarTextos(h, c);
        if (error.isPresent()) {
            return errorDeValidacion(error.get());
        }
        return llamar(() -> servicio.crear(prueba, h, c),
                i -> "Informe n.º " + i.id() + " creado como borrador.");
    }

    /** Flujo 6.3: guarda los cambios de un informe. No se puede si está finalizado (CA-06). */
    public ResultadoInformes<Informe> editar(Informe informe, String hallazgos, String conclusion) {
        if (!puedeEditar(informe)) {
            return ResultadoInformes.error(MensajesErrorInformes.mensaje(CodigoError.INFORME_NO_EDITABLE, null),
                    List.of());
        }
        String h = validador.normalizar(hallazgos);
        String c = validador.normalizar(conclusion);
        Optional<ErrorInforme> error = validador.validarTextos(h, c);
        if (error.isPresent()) {
            return errorDeValidacion(error.get());
        }
        return llamar(() -> servicio.editar(informe.id(), h, c),
                i -> "Informe n.º " + i.id() + " guardado.");
    }

    /** Flujo 6.2: finaliza un informe, después de que el médico lo haya confirmado. */
    public ResultadoInformes<Informe> finalizar(Informe informe) {
        if (!puedeEditar(informe)) {
            return ResultadoInformes.error(MensajesErrorInformes.mensaje(CodigoError.INFORME_NO_EDITABLE, null),
                    List.of());
        }
        return llamar(() -> servicio.finalizar(informe.id()),
                i -> "Informe n.º " + i.id() + " finalizado. Se avisará al paciente.");
    }

    /**
     * Flujo 6.2 desde el formulario: guarda lo que haya escrito el médico y después finaliza el
     * informe, para no finalizar un texto distinto del que ve en pantalla. Si falla el guardado,
     * no se finaliza.
     */
    public ResultadoInformes<Informe> guardarYFinalizar(Informe informe, String hallazgos, String conclusion) {
        ResultadoInformes<Informe> guardado = editar(informe, hallazgos, conclusion);
        return guardado.exito() ? finalizar(guardado.valor()) : guardado;
    }

    /** Flujo 6.4: busca informes. Los textos vacíos significan «sin filtro». */
    public ResultadoInformes<List<Informe>> buscar(String dni, String idPrueba, LocalDate desde, LocalDate hasta,
            EstadoInforme estado) {
        String dniLimpio = validador.normalizar(dni);
        if (!dniLimpio.isEmpty() && validadorPaciente.validarDni(dniLimpio).isPresent()) {
            return errorDeCampo(dniLimpio, "dni");
        }
        Long prueba = null;
        if (!validador.normalizar(idPrueba).isEmpty()) {
            prueba = leerNumero(idPrueba);
            if (prueba == null) {
                return errorDeCampo(idPrueba, MensajesErrorInformes.CAMPO_PRUEBA);
            }
        }
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            return ResultadoInformes.error(MensajesErrorInformes.mensaje(CodigoError.CAMPO_NO_VALIDO, "hasta"),
                    List.of("hasta"));
        }
        String dniNormalizado = dniLimpio.isEmpty() ? null : Paciente.normalizarDni(dniLimpio);
        FiltroInformes filtro = new FiltroInformes(dniNormalizado, prueba, desde, hasta, estado);
        return llamar(() -> servicio.buscar(filtro), lista -> lista.isEmpty()
                ? "No hay informes que cumplan los filtros."
                : lista.size() + (lista.size() == 1 ? " informe encontrado." : " informes encontrados."));
    }

    /** Abre un informe de la lista de resultados. */
    public ResultadoInformes<Informe> obtener(long idInforme) {
        return llamar(() -> servicio.obtener(idInforme), i -> "");
    }

    /**
     * Flujo 6.5: sube una imagen. El formato se deduce de la extensión del fichero
     * ({@code .jpg}, {@code .jpeg} o {@code .png}).
     */
    public ResultadoInformes<ImagenDiagnostica> subirImagen(String idPrueba, String nombreFichero, byte[] contenido) {
        Long prueba = leerNumero(idPrueba);
        if (prueba == null) {
            return errorDeCampo(idPrueba, MensajesErrorInformes.CAMPO_PRUEBA);
        }
        String nombre = validador.normalizar(nombreFichero);
        FormatoImagen formato = FormatoImagen.desdeNombreFichero(nombre).orElse(null);
        Optional<ErrorInforme> error = validador.validarImagen(nombre, formato, contenido == null ? 0 : contenido.length);
        if (error.isPresent()) {
            return errorDeValidacion(error.get());
        }
        return llamar(() -> servicio.subirImagen(prueba, nombre, formato, contenido),
                i -> "Imagen " + i.nombre() + " adjuntada a la prueba " + i.idPrueba() + ".");
    }

    /** Flujo 6.6: imágenes de una prueba, sin su contenido. */
    public ResultadoInformes<List<ImagenDiagnostica>> listarImagenes(String idPrueba) {
        Long prueba = leerNumero(idPrueba);
        if (prueba == null) {
            return errorDeCampo(idPrueba, MensajesErrorInformes.CAMPO_PRUEBA);
        }
        return llamar(() -> servicio.listarImagenes(prueba), lista -> lista.isEmpty()
                ? "La prueba no tiene imágenes."
                : lista.size() + (lista.size() == 1 ? " imagen." : " imágenes."));
    }

    /** Flujo 6.6: una imagen con su contenido, para mostrarla. */
    public ResultadoInformes<ImagenConContenido> obtenerImagen(long idImagen) {
        return llamar(() -> servicio.obtenerImagen(idImagen), i -> "");
    }

    /** Solo se pueden editar y finalizar los informes {@code BORRADOR} (RN-05). */
    public boolean puedeEditar(Informe informe) {
        return informe != null && informe.esBorrador();
    }

    /** Pregunta que se muestra antes de finalizar (flujo 6.2). */
    public String preguntaConfirmacionFinalizar(Informe informe) {
        return "¿Seguro que quieres finalizar el informe de la prueba " + informe.idPrueba()
                + "? Después no podrás modificarlo y se avisará al paciente.";
    }

    private <T> ResultadoInformes<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T resultado = operacion.get();
            return ResultadoInformes.correcto(resultado, mensajeExito.apply(resultado));
        } catch (ExcepcionInformes e) {
            String mensaje = MensajesErrorInformes.mensaje(e.codigo(), e.detalle());
            if (e.codigo() == CodigoError.SIN_CONEXION) {
                return ResultadoInformes.sinConexion(mensaje);
            }
            return ResultadoInformes.error(mensaje, camposAfectados(e));
        }
    }

    /** El detalle es un campo salvo en {@code INFORME_YA_EXISTE}, donde es un identificador. */
    private static List<String> camposAfectados(ExcepcionInformes e) {
        boolean esCampo = e.detalle() != null
                && (e.codigo() == CodigoError.CAMPO_OBLIGATORIO || e.codigo() == CodigoError.CAMPO_NO_VALIDO);
        return esCampo ? List.of(e.detalle()) : List.of();
    }

    private static <T> ResultadoInformes<T> errorDeValidacion(ErrorInforme error) {
        return ResultadoInformes.error(MensajesErrorInformes.mensaje(error.codigo(), error.campo()),
                error.campo() == null ? List.of() : List.of(error.campo()));
    }

    private static <T> ResultadoInformes<T> errorDeCampo(String texto, String campo) {
        CodigoError codigo = texto == null || texto.isBlank() ? CodigoError.CAMPO_OBLIGATORIO
                : CodigoError.CAMPO_NO_VALIDO;
        return ResultadoInformes.error(MensajesErrorInformes.mensaje(codigo, campo), List.of(campo));
    }

    /** Número entero positivo escrito en un campo de texto, o {@code null} si no lo es. */
    private static Long leerNumero(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            long valor = Long.parseLong(texto.strip());
            return valor > 0 ? valor : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

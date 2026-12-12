package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioInformesOperativos;
import es.uclm.esi.iso2.cliente.servicio.ServicioInformesOperativos;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorInformeOperativo;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformesOperativos;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU16 «Generar informes operativos».
 *
 * <p>Convierte las fechas que escribe el personal administrativo, valida el periodo antes de
 * enviarlo (con las mismas reglas que el servidor, {@link ValidadorInformeOperativo}), llama al
 * {@link ServicioInformesOperativos} y traduce el resultado a mensajes. La pantalla JavaFX solo
 * muestra lo que devuelve esta clase (DEC-059, DEC-060 y DEC-128).</p>
 */
public class GestorInformesOperativosCliente {

    private final ServicioInformesOperativos servicio;

    public GestorInformesOperativosCliente(ServicioInformesOperativos servicio) {
        this.servicio = servicio;
    }

    /** Recursos para el filtro del informe de ocupación. */
    public ResultadoInformesOperativos<List<Recurso>> recursos() {
        return llamar(servicio::listarRecursos, l -> "");
    }

    /** Tipos de prueba para el filtro de los otros dos informes. */
    public ResultadoInformesOperativos<List<TipoPrueba>> tiposPrueba() {
        return llamar(servicio::listarTiposPrueba, l -> "");
    }

    /**
     * Flujo 6.1: ocupación de cada recurso.
     *
     * @param idRecurso recurso elegido, o {@code null} para todos
     */
    public ResultadoInformesOperativos<List<LineaOcupacion>> ocupacion(String desdeTexto, String hastaTexto,
            Integer idRecurso) {
        return generar(desdeTexto, hastaTexto, (desde, hasta) -> servicio.ocupacion(desde, hasta, idRecurso),
                l -> l.isEmpty() ? MensajesInformesOperativos.SIN_DATOS : MensajesInformesOperativos.FUERA_DE_AGENDA);
    }

    /**
     * Flujo 6.2: espera por tipo de prueba y prioridad.
     *
     * @param idTipoPrueba tipo de prueba elegido, o {@code null} para todos
     */
    public ResultadoInformesOperativos<List<LineaEsperas>> esperas(String desdeTexto, String hastaTexto,
            Integer idTipoPrueba) {
        return generar(desdeTexto, hastaTexto, (desde, hasta) -> servicio.esperas(desde, hasta, idTipoPrueba),
                GestorInformesOperativosCliente::avisoSinDatos);
    }

    /**
     * Flujo 6.3: cancelaciones por tipo de prueba, con la línea del total al final si hay datos.
     *
     * @param idTipoPrueba tipo de prueba elegido, o {@code null} para todos
     */
    public ResultadoInformesOperativos<List<LineaCancelaciones>> cancelaciones(String desdeTexto, String hastaTexto,
            Integer idTipoPrueba) {
        return generar(desdeTexto, hastaTexto,
                (desde, hasta) -> conTotal(servicio.cancelaciones(desde, hasta, idTipoPrueba)),
                GestorInformesOperativosCliente::avisoSinDatos);
    }

    // ---- Auxiliares ----

    private static List<LineaCancelaciones> conTotal(List<LineaCancelaciones> lineas) {
        if (lineas.isEmpty()) {
            return lineas;
        }
        List<LineaCancelaciones> resultado = new ArrayList<>(lineas);
        resultado.add(LineaCancelaciones.total(lineas));
        return resultado;
    }

    private static String avisoSinDatos(List<?> lineas) {
        return lineas.isEmpty() ? MensajesInformesOperativos.SIN_DATOS : "";
    }

    /** Convierte y valida el periodo (FA-01 y FA-02) y, si es correcto, pide el informe. */
    private <T> ResultadoInformesOperativos<T> generar(String desdeTexto, String hastaTexto,
            BiFunction<LocalDate, LocalDate, T> informe, Function<T, String> mensajeExito) {
        Optional<LocalDate> desde = FormatosInformesOperativos.fecha(desdeTexto);
        if (desde.isEmpty() && !vacio(desdeTexto)) {
            return noValido(ProtocoloInformesOperativos.CAMPO_DESDE);
        }
        Optional<LocalDate> hasta = FormatosInformesOperativos.fecha(hastaTexto);
        if (desde.isPresent() && hasta.isEmpty() && !vacio(hastaTexto)) {
            return noValido(ProtocoloInformesOperativos.CAMPO_HASTA);
        }
        Optional<ErrorCampo> error = ValidadorInformeOperativo.validarPeriodo(desde.orElse(null), hasta.orElse(null));
        if (error.isPresent()) {
            return errorDeValidacion(error.get());
        }
        return llamar(() -> informe.apply(desde.get(), hasta.get()), mensajeExito);
    }

    private static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private static <T> ResultadoInformesOperativos<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T resultado = operacion.get();
            return ResultadoInformesOperativos.correcto(resultado, mensajeExito.apply(resultado));
        } catch (ExcepcionServicioInformesOperativos e) {
            if (e.codigo() == CodigoError.SIN_CONEXION) {
                return ResultadoInformesOperativos.sinConexion(
                        MensajesInformesOperativos.mensaje(e.codigo(), null));
            }
            boolean deCampo = e.codigo() == CodigoError.CAMPO_OBLIGATORIO || e.codigo() == CodigoError.CAMPO_NO_VALIDO;
            String campo = deCampo ? e.detalle() : null;
            return ResultadoInformesOperativos.error(MensajesInformesOperativos.mensaje(e.codigo(), campo), campo);
        }
    }

    private static <T> ResultadoInformesOperativos<T> noValido(String campo) {
        return errorDeValidacion(new ErrorCampo(campo, CodigoError.CAMPO_NO_VALIDO));
    }

    private static <T> ResultadoInformesOperativos<T> errorDeValidacion(ErrorCampo error) {
        return ResultadoInformesOperativos.error(
                MensajesInformesOperativos.mensaje(error.codigo(), error.campo()), error.campo());
    }
}

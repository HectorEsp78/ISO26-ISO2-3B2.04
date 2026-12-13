package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioEstadisticas;
import es.uclm.esi.iso2.cliente.servicio.ServicioEstadisticas;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorEstadisticas;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU11 «Consultar estadísticas».
 *
 * <p>Convierte las fechas que escribe el médico, valida la consulta antes de enviarla (con las
 * mismas reglas que el servidor, {@link ValidadorEstadisticas}), llama al
 * {@link ServicioEstadisticas} con el médico de esta sesión y traduce el resultado a mensajes. La
 * pantalla JavaFX solo muestra lo que devuelve esta clase (DEC-059, DEC-060 y DEC-132).</p>
 */
public class GestorEstadisticasCliente {

    private final ServicioEstadisticas servicio;
    private final String idMedico;

    /**
     * @param idMedico médico que consulta (provisional hasta CU23, DEC-072)
     */
    public GestorEstadisticasCliente(ServicioEstadisticas servicio, String idMedico) {
        this.servicio = servicio;
        this.idMedico = idMedico;
    }

    public String idMedico() {
        return idMedico;
    }

    /** Tipos de prueba para el filtro. */
    public ResultadoEstadisticas<List<TipoPrueba>> tiposPrueba() {
        return llamar(servicio::listarTiposPrueba, l -> "");
    }

    /**
     * Flujo 6.1: solicitudes por tipo de prueba y estado, con la línea del total al final si hay datos.
     *
     * @param idTipoPrueba tipo de prueba elegido, o {@code null} para todos
     */
    public ResultadoEstadisticas<List<LineaSolicitudesMedico>> solicitudes(String desdeTexto, String hastaTexto,
            Integer idTipoPrueba) {
        return consultar(desdeTexto, hastaTexto,
                (desde, hasta) -> conTotal(servicio.solicitudes(idMedico, desde, hasta, idTipoPrueba)),
                l -> l.isEmpty() ? MensajesEstadisticas.SIN_DATOS : MensajesEstadisticas.ADHERENCIA);
    }

    /**
     * Flujo 6.2: tiempos de espera por tipo de prueba y prioridad.
     *
     * @param idTipoPrueba tipo de prueba elegido, o {@code null} para todos
     */
    public ResultadoEstadisticas<List<LineaEsperasMedico>> esperas(String desdeTexto, String hastaTexto,
            Integer idTipoPrueba) {
        return consultar(desdeTexto, hastaTexto,
                (desde, hasta) -> servicio.esperas(idMedico, desde, hasta, idTipoPrueba),
                l -> l.isEmpty() ? MensajesEstadisticas.SIN_DATOS : MensajesEstadisticas.ESPERAS);
    }

    /**
     * Flujo 6.3: uso de los recursos.
     *
     * @param idTipoPrueba tipo de prueba elegido, o {@code null} para todos
     */
    public ResultadoEstadisticas<List<LineaUsoRecurso>> recursos(String desdeTexto, String hastaTexto,
            Integer idTipoPrueba) {
        return consultar(desdeTexto, hastaTexto,
                (desde, hasta) -> servicio.recursos(idMedico, desde, hasta, idTipoPrueba),
                l -> l.isEmpty() ? MensajesEstadisticas.SIN_CITAS : MensajesEstadisticas.USO);
    }

    // ---- Auxiliares ----

    private static List<LineaSolicitudesMedico> conTotal(List<LineaSolicitudesMedico> lineas) {
        if (lineas.isEmpty()) {
            return lineas;
        }
        List<LineaSolicitudesMedico> resultado = new ArrayList<>(lineas);
        resultado.add(LineaSolicitudesMedico.total(lineas));
        return resultado;
    }

    /** Convierte y valida la consulta (FA-01 y FA-02) y, si es correcta, la pide. */
    private <T> ResultadoEstadisticas<T> consultar(String desdeTexto, String hastaTexto,
            BiFunction<LocalDate, LocalDate, T> estadistica, Function<T, String> mensajeExito) {
        Optional<LocalDate> desde = FormatosEstadisticas.fecha(desdeTexto);
        if (desde.isEmpty() && !vacio(desdeTexto)) {
            return noValido(ProtocoloEstadisticas.CAMPO_DESDE);
        }
        Optional<LocalDate> hasta = FormatosEstadisticas.fecha(hastaTexto);
        if (desde.isPresent() && hasta.isEmpty() && !vacio(hastaTexto)) {
            return noValido(ProtocoloEstadisticas.CAMPO_HASTA);
        }
        Optional<ErrorCampo> error = ValidadorEstadisticas.validar(idMedico, desde.orElse(null), hasta.orElse(null));
        if (error.isPresent()) {
            return errorDeValidacion(error.get());
        }
        return llamar(() -> estadistica.apply(desde.get(), hasta.get()), mensajeExito);
    }

    private static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private static <T> ResultadoEstadisticas<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T resultado = operacion.get();
            return ResultadoEstadisticas.correcto(resultado, mensajeExito.apply(resultado));
        } catch (ExcepcionServicioEstadisticas e) {
            if (e.codigo() == CodigoError.SIN_CONEXION) {
                return ResultadoEstadisticas.sinConexion(MensajesEstadisticas.mensaje(e.codigo(), null));
            }
            boolean deCampo = e.codigo() == CodigoError.CAMPO_OBLIGATORIO || e.codigo() == CodigoError.CAMPO_NO_VALIDO;
            String campo = deCampo ? e.detalle() : null;
            return ResultadoEstadisticas.error(MensajesEstadisticas.mensaje(e.codigo(), campo), campo);
        }
    }

    private static <T> ResultadoEstadisticas<T> noValido(String campo) {
        return errorDeValidacion(new ErrorCampo(campo, CodigoError.CAMPO_NO_VALIDO));
    }

    private static <T> ResultadoEstadisticas<T> errorDeValidacion(ErrorCampo error) {
        return ResultadoEstadisticas.error(MensajesEstadisticas.mensaje(error.codigo(), error.campo()),
                error.campo());
    }
}

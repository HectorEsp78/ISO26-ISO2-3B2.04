package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioHistorial;
import es.uclm.esi.iso2.cliente.servicio.ServicioHistorial;
import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.ValidadorHistorial;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU03 «Consultar historial de pruebas».
 *
 * <p>Convierte lo que escribe el paciente en valores, los valida antes de enviarlos (con las
 * mismas reglas que el servidor, {@link ValidadorHistorial}), llama al {@link ServicioHistorial}
 * y traduce el resultado a mensajes. La pantalla JavaFX solo muestra lo que devuelve esta clase
 * (DEC-059 y DEC-060).</p>
 */
public class GestorHistorialCliente {

    private final ServicioHistorial servicio;

    public GestorHistorialCliente(ServicioHistorial servicio) {
        this.servicio = servicio;
    }

    /**
     * Flujo 6.1: historial del paciente. Las fechas se escriben {@code dd/mm/aaaa} y son
     * opcionales; vacías significan «sin límite».
     */
    public ResultadoHistorial<List<PruebaHistorial>> consultar(String dni, String desdeTexto, String hastaTexto) {
        Optional<ErrorCampo> errorDni = ValidadorHistorial.validarDni(dni);
        if (errorDni.isPresent()) {
            return errorDeValidacion(errorDni.get());
        }
        Optional<LocalDate> desde = FormatosHistorial.fecha(desdeTexto);
        if (desde.isEmpty() && !vacio(desdeTexto)) {
            return errorDeValidacion(new ErrorCampo(ProtocoloHistorial.CAMPO_DESDE, CodigoError.CAMPO_NO_VALIDO));
        }
        Optional<LocalDate> hasta = FormatosHistorial.fecha(hastaTexto);
        if (hasta.isEmpty() && !vacio(hastaTexto)) {
            return errorDeValidacion(new ErrorCampo(ProtocoloHistorial.CAMPO_HASTA, CodigoError.CAMPO_NO_VALIDO));
        }
        Optional<ErrorCampo> errorRango = ValidadorHistorial.validarRango(desde.orElse(null), hasta.orElse(null));
        if (errorRango.isPresent()) {
            return errorDeValidacion(errorRango.get());
        }
        boolean conFechas = desde.isPresent() || hasta.isPresent();
        return llamar(() -> servicio.consultar(Paciente.normalizarDni(dni), desde.orElse(null), hasta.orElse(null)),
                l -> l.isEmpty() ? (conFechas ? MensajesHistorial.SIN_PRUEBAS_EN_FECHAS : MensajesHistorial.SIN_PRUEBAS)
                        : "");
    }

    /** Flujo 6.2: detalle de una prueba; si el informe no está disponible lo dice en el mensaje. */
    public ResultadoHistorial<DetallePruebaHistorial> obtener(String dni, long idPrueba) {
        Optional<ErrorCampo> errorDni = ValidadorHistorial.validarDni(dni);
        if (errorDni.isPresent()) {
            return errorDeValidacion(errorDni.get());
        }
        return llamar(() -> servicio.obtener(Paciente.normalizarDni(dni), idPrueba),
                d -> d.informeDisponible() ? "" : MensajesHistorial.INFORME_NO_DISPONIBLE);
    }

    // ---- Auxiliares ----

    private static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private <T> ResultadoHistorial<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T resultado = operacion.get();
            return ResultadoHistorial.correcto(resultado, mensajeExito.apply(resultado));
        } catch (ExcepcionServicioHistorial e) {
            if (e.codigo() == CodigoError.SIN_CONEXION) {
                return ResultadoHistorial.sinConexion(MensajesHistorial.mensaje(e.codigo(), null));
            }
            boolean deCampo = e.codigo() == CodigoError.CAMPO_OBLIGATORIO || e.codigo() == CodigoError.CAMPO_NO_VALIDO;
            String campo = deCampo ? e.detalle() : null;
            return ResultadoHistorial.error(MensajesHistorial.mensaje(e.codigo(), campo), campo);
        }
    }

    private static <T> ResultadoHistorial<T> errorDeValidacion(ErrorCampo error) {
        return ResultadoHistorial.error(MensajesHistorial.mensaje(error.codigo(), error.campo()), error.campo());
    }
}

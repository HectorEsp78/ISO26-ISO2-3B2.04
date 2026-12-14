package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioConsultaSeguimientos;
import es.uclm.esi.iso2.cliente.servicio.IServicioConsultaSeguimientos;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.SeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.ValidadorConsultaSeguimientos;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU05 «Consultar pruebas de seguimiento».
 *
 * <p>Valida el DNI y el identificador antes de enviarlos (con las mismas reglas que el servidor,
 * {@link ValidadorConsultaSeguimientos}), llama al {@link IServicioConsultaSeguimientos} y traduce
 * el resultado a mensajes. La pantalla JavaFX solo muestra lo que devuelve esta clase
 * (DEC-059 y DEC-060).</p>
 */
public class GestorConsultaSeguimientosCliente {

    private final IServicioConsultaSeguimientos servicio;

    public GestorConsultaSeguimientosCliente(IServicioConsultaSeguimientos servicio) {
        this.servicio = servicio;
    }

    /** Flujo 6.1: listado de seguimientos del paciente. */
    public ResultadoConsultaSeguimientos<List<SeguimientoPaciente>> listar(String dni) {
        Optional<ErrorCampo> errorDni = ValidadorConsultaSeguimientos.validarDni(dni);
        if (errorDni.isPresent()) {
            return errorDeValidacion(errorDni.get());
        }
        return llamar(() -> servicio.listar(Paciente.normalizarDni(dni)),
                l -> l.isEmpty() ? MensajesConsultaSeguimientos.SIN_SEGUIMIENTOS : "");
    }

    /** Flujo 6.2: detalle de un seguimiento del paciente. */
    public ResultadoConsultaSeguimientos<DetalleSeguimientoPaciente> obtener(String dni, long idSeguimiento) {
        Optional<ErrorCampo> errorDni = ValidadorConsultaSeguimientos.validarDni(dni);
        if (errorDni.isPresent()) {
            return errorDeValidacion(errorDni.get());
        }
        Optional<ErrorCampo> errorId = ValidadorConsultaSeguimientos.validarId(idSeguimiento);
        if (errorId.isPresent()) {
            return errorDeValidacion(errorId.get());
        }
        return llamar(() -> servicio.obtener(Paciente.normalizarDni(dni), idSeguimiento),
                d -> d.revisiones().isEmpty() ? MensajesConsultaSeguimientos.SIN_REVISIONES : "");
    }

    // ---- Auxiliares ----

    private <T> ResultadoConsultaSeguimientos<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T resultado = operacion.get();
            return ResultadoConsultaSeguimientos.correcto(resultado, mensajeExito.apply(resultado));
        } catch (ExcepcionServicioConsultaSeguimientos e) {
            if (e.codigo() == CodigoError.SIN_CONEXION) {
                return ResultadoConsultaSeguimientos.sinConexion(
                        MensajesConsultaSeguimientos.mensaje(e.codigo(), null));
            }
            boolean deCampo = e.codigo() == CodigoError.CAMPO_OBLIGATORIO
                    || e.codigo() == CodigoError.CAMPO_NO_VALIDO;
            String campo = deCampo ? e.detalle() : null;
            return ResultadoConsultaSeguimientos.error(
                    MensajesConsultaSeguimientos.mensaje(e.codigo(), campo), campo);
        }
    }

    private static <T> ResultadoConsultaSeguimientos<T> errorDeValidacion(ErrorCampo error) {
        return ResultadoConsultaSeguimientos.error(
                MensajesConsultaSeguimientos.mensaje(error.codigo(), error.campo()), error.campo());
    }
}

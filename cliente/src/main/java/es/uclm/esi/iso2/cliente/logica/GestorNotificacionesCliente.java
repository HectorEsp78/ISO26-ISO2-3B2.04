package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionNotificaciones;
import es.uclm.esi.iso2.cliente.servicio.ServicioNotificaciones;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloNotificaciones;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU02 «Enviar notificación» (la parte del paciente: consultar
 * y abrir sus notificaciones).
 *
 * <p>Llama al {@link ServicioNotificaciones} con el DNI/NIE del paciente, que es provisional hasta
 * CU23 (RN-09 y DEC-107), y traduce el resultado a mensajes. La pantalla JavaFX solo muestra lo
 * que devuelve esta clase (DEC-059 y DEC-060).</p>
 */
public class GestorNotificacionesCliente {

    private final ServicioNotificaciones servicio;
    private final String dniPaciente;

    /**
     * @param dniPaciente DNI/NIE del paciente que usa el cliente
     */
    public GestorNotificacionesCliente(ServicioNotificaciones servicio, String dniPaciente) {
        this.servicio = servicio;
        this.dniPaciente = dniPaciente == null ? "" : dniPaciente;
    }

    /** Flujo 6.4: notificaciones del paciente, de la más reciente a la más antigua. */
    public ResultadoNotificaciones<List<Notificacion>> listar() {
        if (dniPaciente.isBlank()) {
            return faltaDni();
        }
        return llamar(() -> servicio.listar(Paciente.normalizarDni(dniPaciente)),
                lista -> lista.isEmpty() ? MensajesNotificaciones.SIN_NOTIFICACIONES : "");
    }

    /** Flujo 6.4: abre una notificación del paciente; queda marcada como leída. */
    public ResultadoNotificaciones<Notificacion> abrir(long idNotificacion) {
        if (dniPaciente.isBlank()) {
            return faltaDni();
        }
        return llamar(() -> servicio.abrir(Paciente.normalizarDni(dniPaciente), idNotificacion), n -> "");
    }

    // ---- Auxiliares ----

    private <T> ResultadoNotificaciones<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T resultado = operacion.get();
            return ResultadoNotificaciones.correcto(resultado, mensajeExito.apply(resultado));
        } catch (ExcepcionNotificaciones e) {
            if (e.codigo() == CodigoError.SIN_CONEXION) {
                return ResultadoNotificaciones.sinConexion(MensajesNotificaciones.mensaje(e.codigo(), null));
            }
            boolean deCampo = e.codigo() == CodigoError.CAMPO_OBLIGATORIO || e.codigo() == CodigoError.CAMPO_NO_VALIDO;
            String campo = deCampo ? e.detalle() : null;
            return ResultadoNotificaciones.error(MensajesNotificaciones.mensaje(e.codigo(), campo), campo);
        }
    }

    private static <T> ResultadoNotificaciones<T> faltaDni() {
        return ResultadoNotificaciones.error(
                MensajesNotificaciones.mensaje(CodigoError.CAMPO_OBLIGATORIO, ProtocoloNotificaciones.CAMPO_DNI),
                ProtocoloNotificaciones.CAMPO_DNI);
    }
}

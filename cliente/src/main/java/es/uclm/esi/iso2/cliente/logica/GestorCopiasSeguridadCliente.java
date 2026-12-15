package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioCopiasSeguridad;
import es.uclm.esi.iso2.cliente.servicio.ServicioCopiasSeguridad;
import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU24 «Crear copia de seguridad».
 *
 * <p>Llama al {@link ServicioCopiasSeguridad} y traduce el resultado a mensajes. La pantalla JavaFX solo
 * muestra lo que devuelve esta clase (DEC-059, DEC-060 y DEC-168).</p>
 */
public class GestorCopiasSeguridadCliente {

    private final ServicioCopiasSeguridad servicio;

    public GestorCopiasSeguridadCliente(ServicioCopiasSeguridad servicio) {
        this.servicio = servicio;
    }

    /** Las copias de la carpeta del servidor, de la más reciente a la más antigua, con su recuento. */
    public ResultadoCopiasSeguridad<List<CopiaSeguridad>> copias() {
        return llamar(servicio::copias, l -> l.isEmpty()
                ? MensajesCopiasSeguridad.SIN_COPIAS
                : MensajesCopiasSeguridad.recuento(l.size()));
    }

    /** Crea una copia de seguridad de la base de datos. */
    public ResultadoCopiasSeguridad<CopiaSeguridad> crearCopia() {
        return llamar(servicio::crearCopia, MensajesCopiasSeguridad::copiaCreada);
    }

    private <T> ResultadoCopiasSeguridad<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T resultado = operacion.get();
            return ResultadoCopiasSeguridad.correcto(resultado, mensajeExito.apply(resultado));
        } catch (ExcepcionServicioCopiasSeguridad e) {
            String mensaje = MensajesCopiasSeguridad.mensaje(e.codigo(), e.motivo());
            return e.codigo() == CodigoError.SIN_CONEXION
                    ? ResultadoCopiasSeguridad.sinConexion(mensaje)
                    : ResultadoCopiasSeguridad.error(mensaje);
        }
    }
}

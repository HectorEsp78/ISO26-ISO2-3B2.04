package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioAcceso;
import es.uclm.esi.iso2.cliente.servicio.ServicioAcceso;
import es.uclm.esi.iso2.cliente.servicio.SesionCliente;
import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.dominio.ValidadorAcceso;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.List;

/**
 * Clase de control del cliente para CU23 «Autenticarse».
 *
 * <p>Valida los datos antes de enviarlos (con la misma regla que el servidor, {@link ValidadorAcceso}), llama al
 * {@link ServicioAcceso}, guarda la sesión en {@link SesionCliente} y traduce el resultado a mensajes. La pantalla
 * solo muestra lo que devuelve esta clase (DEC-163).</p>
 */
public class GestorAccesoCliente {

    private final ServicioAcceso servicio;
    private final ValidadorAcceso validador = new ValidadorAcceso();

    public GestorAccesoCliente(ServicioAcceso servicio) {
        this.servicio = servicio;
    }

    /**
     * Flujo principal: comprueba las credenciales y, si son correctas, abre la sesión del cliente. El
     * identificador se recorta; la contraseña se envía tal como se escribió.
     */
    public ResultadoAcceso<Sesion> iniciarSesion(String identificador, String contrasena) {
        DatosAcceso datos = new DatosAcceso(identificador == null ? null : identificador.strip(), contrasena);
        List<ErrorCampo> errores = validador.validar(datos);
        if (!errores.isEmpty()) {
            ErrorCampo primero = errores.get(0);
            return ResultadoAcceso.error(MensajesAcceso.mensaje(primero.codigo(), primero.campo()), primero.campo());
        }
        // Sin restos de una sesión anterior: si ya no vale en el servidor, no debe estorbar al entrar de nuevo
        SesionCliente.cerrar();
        try {
            Sesion sesion = servicio.iniciarSesion(datos);
            SesionCliente.abrir(sesion);
            return ResultadoAcceso.correcto(sesion, "");
        } catch (ExcepcionServicioAcceso e) {
            return error(e);
        }
    }

    /**
     * Cierra la sesión. Siempre deja el cliente sin sesión: si el servidor no responde, la sesión del servidor
     * queda abierta, pero este cliente ya no la usa.
     */
    public ResultadoAcceso<Void> cerrarSesion() {
        String token = SesionCliente.sesion().map(Sesion::token).orElse(null);
        try {
            if (token != null) {
                servicio.cerrarSesion(token);
            }
        } catch (ExcepcionServicioAcceso e) {
            // Se cierra en el cliente de todos modos
        } finally {
            SesionCliente.cerrar();
        }
        return ResultadoAcceso.correcto(null, MensajesAcceso.SESION_CERRADA);
    }

    private static <T> ResultadoAcceso<T> error(ExcepcionServicioAcceso e) {
        if (e.codigo() == CodigoError.SIN_CONEXION) {
            return ResultadoAcceso.sinConexion(MensajesAcceso.mensaje(e.codigo(), null));
        }
        boolean deCampo = e.codigo() == CodigoError.CAMPO_OBLIGATORIO || e.codigo() == CodigoError.CAMPO_NO_VALIDO;
        return ResultadoAcceso.error(MensajesAcceso.mensaje(e.codigo(), e.detalle()), deCampo ? e.detalle() : null);
    }
}

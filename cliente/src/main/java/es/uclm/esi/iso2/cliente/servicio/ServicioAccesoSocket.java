package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import es.uclm.esi.iso2.comun.protocolo.Respuesta;

/**
 * Servicio de acceso que habla con el servidor por sockets TCP (DEC-162). Envía y lee los mensajes con
 * {@link ServicioEstadisticasSocket} de CU11: la conexión y el tiempo de espera son los mismos; aquí solo se
 * traducen sus errores a {@link ExcepcionServicioAcceso}.
 */
public class ServicioAccesoSocket implements ServicioAcceso {

    private final ServicioEstadisticasSocket conexion;

    public ServicioAccesoSocket(String host, int puerto) {
        this(new ServicioEstadisticasSocket(host, puerto));
    }

    public ServicioAccesoSocket(String host, int puerto, int tiempoEsperaMs) {
        this(new ServicioEstadisticasSocket(host, puerto, tiempoEsperaMs));
    }

    private ServicioAccesoSocket(ServicioEstadisticasSocket conexion) {
        this.conexion = conexion;
    }

    @Override
    public Sesion iniciarSesion(DatosAcceso datos) {
        Respuesta respuesta = pedir(ProtocoloAcceso.peticionIniciar(datos));
        try {
            return ProtocoloAcceso.sesionDesdeCampos(respuesta.datos());
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioAcceso(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
    }

    @Override
    public void cerrarSesion(String token) {
        pedir(ProtocoloAcceso.peticionCerrar(token));
    }

    public String host() {
        return conexion.host();
    }

    public int puerto() {
        return conexion.puerto();
    }

    /** Envía la petición y devuelve la respuesta si es correcta. */
    private Respuesta pedir(String peticion) {
        String linea;
        try {
            linea = conexion.enviar(peticion);
        } catch (ExcepcionServicioEstadisticas e) {
            throw new ExcepcionServicioAcceso(e.codigo(), e.detalle(), e);
        }
        Respuesta respuesta;
        try {
            respuesta = Respuesta.leer(linea);
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioAcceso(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
        if (!respuesta.correcta()) {
            throw new ExcepcionServicioAcceso(respuesta.codigo(), respuesta.detalle(), null);
        }
        return respuesta;
    }
}

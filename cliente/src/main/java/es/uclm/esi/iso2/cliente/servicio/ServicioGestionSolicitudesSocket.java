package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloGestionSolicitudes;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;
import es.uclm.esi.iso2.comun.protocolo.Respuesta;

import java.util.List;
import java.util.function.Function;

/**
 * Servicio de CU08 que habla con el servidor por sockets TCP (DEC-039 y DEC-124).
 *
 * <p>La búsqueda ({@code BUSCAR_SOLICITUDES}) y el catálogo ({@code LISTAR_TIPOS_PRUEBA_ACTIVOS}) son de CU06 y se delegan en
 * {@link ServicioSolicitudesSocket}, que también envía las peticiones de CU08 (una conexión por
 * petición; si no hay conexión, {@link CodigoError#SIN_CONEXION}).</p>
 */
public class ServicioGestionSolicitudesSocket implements ServicioGestionSolicitudes {

    private final ServicioSolicitudesSocket solicitudes;

    public ServicioGestionSolicitudesSocket(String host, int puerto) {
        this(host, puerto, ServicioSolicitudesSocket.TIEMPO_ESPERA_MS);
    }

    public ServicioGestionSolicitudesSocket(String host, int puerto, int tiempoEsperaMs) {
        this.solicitudes = new ServicioSolicitudesSocket(host, puerto, tiempoEsperaMs);
    }

    @Override
    public List<TipoPrueba> listarTiposPrueba() {
        return solicitudes.listarTiposPruebaActivos();
    }

    @Override
    public List<Solicitud> buscar(String idMedico, FiltroSolicitudes filtro) {
        return solicitudes.buscar(idMedico, filtro);
    }

    @Override
    public DetalleSolicitud obtenerDetalle(String idMedico, long idSolicitud) {
        return pedir(ProtocoloGestionSolicitudes.peticionDetalle(idMedico, idSolicitud),
                ProtocoloGestionSolicitudes::detalleDesdeCampos);
    }

    @Override
    public Solicitud cancelar(String idMedico, long idSolicitud) {
        return pedir(ProtocoloGestionSolicitudes.peticionCancelar(idMedico, idSolicitud),
                campos -> ProtocoloSolicitudes.solicitudDesdeCampos(campos, 0));
    }

    public String host() {
        return solicitudes.host();
    }

    public int puerto() {
        return solicitudes.puerto();
    }

    /** Envía la petición, interpreta la respuesta y convierte los datos con {@code lector}. */
    private <T> T pedir(String peticion, Function<List<String>, T> lector) {
        Respuesta respuesta;
        try {
            respuesta = Respuesta.leer(solicitudes.enviar(peticion));
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioSolicitudes(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
        if (!respuesta.correcta()) {
            throw new ExcepcionServicioSolicitudes(respuesta.codigo(), respuesta.detalle(), null);
        }
        try {
            return lector.apply(respuesta.datos());
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioSolicitudes(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
    }
}

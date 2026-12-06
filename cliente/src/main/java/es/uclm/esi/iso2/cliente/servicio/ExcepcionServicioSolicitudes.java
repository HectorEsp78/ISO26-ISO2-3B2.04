package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error devuelto por el servicio de solicitudes (CU06): un error del protocolo (DEC-084) o la falta
 * de conexión con el servidor.
 */
public class ExcepcionServicioSolicitudes extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public ExcepcionServicioSolicitudes(CodigoError codigo) {
        this(codigo, null, null);
    }

    /**
     * @param detalle nombre del campo que falla o identificador de apoyo; puede ser {@code null}
     */
    public ExcepcionServicioSolicitudes(CodigoError codigo, String detalle, Throwable causa) {
        super(detalle == null ? codigo.name() : codigo.name() + " (" + detalle + ")", causa);
        this.codigo = codigo;
        this.detalle = detalle;
    }

    public CodigoError codigo() {
        return codigo;
    }

    public String detalle() {
        return detalle;
    }
}

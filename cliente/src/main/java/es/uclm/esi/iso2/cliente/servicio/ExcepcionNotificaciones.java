package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error devuelto por el servicio de notificaciones (CU02): un error del protocolo (DEC-106) o la
 * falta de conexión con el servidor.
 */
public class ExcepcionNotificaciones extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public ExcepcionNotificaciones(CodigoError codigo) {
        this(codigo, null, null);
    }

    /**
     * @param detalle nombre del campo que falla; puede ser {@code null}
     */
    public ExcepcionNotificaciones(CodigoError codigo, String detalle, Throwable causa) {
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

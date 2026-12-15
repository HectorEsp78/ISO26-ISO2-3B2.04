package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error devuelto por el servicio de acceso (CU23): un error del protocolo (DEC-162) o la falta de
 * conexión con el servidor.
 */
public class ExcepcionServicioAcceso extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public ExcepcionServicioAcceso(CodigoError codigo) {
        this(codigo, null, null);
    }

    /**
     * @param detalle nombre del campo que falla o minutos que faltan para el desbloqueo; puede ser {@code null}
     */
    public ExcepcionServicioAcceso(CodigoError codigo, String detalle, Throwable causa) {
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

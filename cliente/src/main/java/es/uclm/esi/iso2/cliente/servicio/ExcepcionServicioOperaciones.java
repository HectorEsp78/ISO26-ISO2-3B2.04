package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error devuelto por el servicio de operaciones en curso (CU22): un error del protocolo (DEC-114) o
 * la falta de conexión con el servidor.
 */
public class ExcepcionServicioOperaciones extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public ExcepcionServicioOperaciones(CodigoError codigo) {
        this(codigo, null, null);
    }

    /**
     * @param detalle campo que falla (y la línea en un lote, {@code citas:2}); puede ser {@code null}
     */
    public ExcepcionServicioOperaciones(CodigoError codigo, String detalle, Throwable causa) {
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

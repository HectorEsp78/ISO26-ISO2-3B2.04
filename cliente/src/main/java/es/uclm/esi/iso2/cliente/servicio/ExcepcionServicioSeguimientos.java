package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error devuelto por el servidor o por la comunicación TCP al operar con seguimientos (CU07).
 */
public class ExcepcionServicioSeguimientos extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public ExcepcionServicioSeguimientos(CodigoError codigo, String detalle) {
        super(detalle == null || detalle.isEmpty() ? codigo.name() : codigo.name() + ": " + detalle);
        this.codigo = codigo;
        this.detalle = detalle;
    }

    public ExcepcionServicioSeguimientos(CodigoError codigo, String detalle, Throwable causa) {
        super(detalle == null || detalle.isEmpty() ? codigo.name() : codigo.name() + ": " + detalle, causa);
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

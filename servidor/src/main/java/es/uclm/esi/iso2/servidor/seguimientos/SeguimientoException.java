package es.uclm.esi.iso2.servidor.seguimientos;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error de negocio del servicio de pruebas de seguimiento (CU07).
 */
public class SeguimientoException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public SeguimientoException(CodigoError codigo, String detalle) {
        super(detalle == null || detalle.isEmpty() ? codigo.name() : codigo.name() + ": " + detalle);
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

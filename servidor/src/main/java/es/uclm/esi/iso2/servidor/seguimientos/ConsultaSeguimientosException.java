package es.uclm.esi.iso2.servidor.seguimientos;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error de negocio de CU05 (DEC-143 a DEC-146). Conserva el código del protocolo y, si existe,
 * el nombre del campo que lo provoca.
 */
public class ConsultaSeguimientosException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public ConsultaSeguimientosException(CodigoError codigo) {
        this(codigo, null);
    }

    public ConsultaSeguimientosException(CodigoError codigo, String detalle) {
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

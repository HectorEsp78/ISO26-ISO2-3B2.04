package es.uclm.esi.iso2.servidor.auditoria;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/** Error de negocio de CU19 con el código del protocolo y, si lo hay, el campo que falla. */
public class AuditoriaException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public AuditoriaException(CodigoError codigo) {
        this(codigo, null);
    }

    public AuditoriaException(CodigoError codigo, String detalle) {
        super(detalle == null ? codigo.name() : codigo.name() + " (" + detalle + ")");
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

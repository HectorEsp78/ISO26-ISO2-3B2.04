package es.uclm.esi.iso2.servidor.autenticacion;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error de negocio de CU23 con el código del protocolo (DEC-162) y, si lo hay, un dato de apoyo:
 * el nombre del campo que falla o los minutos que faltan para el desbloqueo.
 */
public class AutenticacionException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public AutenticacionException(CodigoError codigo) {
        this(codigo, null);
    }

    public AutenticacionException(CodigoError codigo, String detalle) {
        super(detalle == null ? codigo.name() : codigo.name() + " (" + detalle + ")");
        this.codigo = codigo;
        this.detalle = detalle;
    }

    public CodigoError codigo() {
        return codigo;
    }

    /** Campo que falla o minutos que faltan, o {@code null}. */
    public String detalle() {
        return detalle;
    }
}

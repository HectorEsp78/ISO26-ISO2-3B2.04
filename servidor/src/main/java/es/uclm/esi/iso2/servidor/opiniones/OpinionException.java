package es.uclm.esi.iso2.servidor.opiniones;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Operación de CU04 rechazada por una validación o una regla (DEC-140). El código y el detalle son
 * los que se envían al cliente.
 */
public class OpinionException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public OpinionException(CodigoError codigo) {
        this(codigo, null);
    }

    /**
     * @param detalle nombre del campo que falla, o {@code null}
     */
    public OpinionException(CodigoError codigo, String detalle) {
        super(detalle == null ? codigo.name() : codigo.name() + " (" + detalle + ")");
        this.codigo = codigo;
        this.detalle = detalle;
    }

    public CodigoError codigo() {
        return codigo;
    }

    /** Campo al que se refiere el error, o {@code null}. */
    public String detalle() {
        return detalle;
    }
}

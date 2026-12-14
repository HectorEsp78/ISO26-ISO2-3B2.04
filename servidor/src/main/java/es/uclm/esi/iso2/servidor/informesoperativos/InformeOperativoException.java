package es.uclm.esi.iso2.servidor.informesoperativos;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Informe operativo rechazado por una validación de CU16 (DEC-127). El código y el campo son los
 * que se envían al cliente.
 */
public class InformeOperativoException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    /**
     * @param detalle nombre del campo que falla
     */
    public InformeOperativoException(CodigoError codigo, String detalle) {
        super(codigo.name() + " (" + detalle + ")");
        this.codigo = codigo;
        this.detalle = detalle;
    }

    public CodigoError codigo() {
        return codigo;
    }

    /** Campo al que se refiere el error. */
    public String detalle() {
        return detalle;
    }
}

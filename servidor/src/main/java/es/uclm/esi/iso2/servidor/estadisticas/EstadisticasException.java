package es.uclm.esi.iso2.servidor.estadisticas;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Consulta de estadísticas rechazada por una validación de CU11 (DEC-131). El código y el campo
 * son los que se envían al cliente.
 */
public class EstadisticasException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    /**
     * @param detalle nombre del campo que falla
     */
    public EstadisticasException(CodigoError codigo, String detalle) {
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

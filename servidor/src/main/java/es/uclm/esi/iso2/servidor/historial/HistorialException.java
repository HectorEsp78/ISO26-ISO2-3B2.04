package es.uclm.esi.iso2.servidor.historial;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Consulta del historial rechazada por una validación o una regla de CU03 (DEC-101). El código y
 * el detalle son los que se envían al cliente.
 */
public class HistorialException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public HistorialException(CodigoError codigo) {
        this(codigo, null);
    }

    /**
     * @param detalle nombre del campo que falla, o {@code null}
     */
    public HistorialException(CodigoError codigo, String detalle) {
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

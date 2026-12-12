package es.uclm.esi.iso2.servidor.agendas;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Operación de agendas rechazada por una regla de negocio o una validación (CU14, DEC-119).
 * El código y el detalle son los que se envían al cliente.
 */
public class AgendaException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public AgendaException(CodigoError codigo) {
        this(codigo, null);
    }

    /**
     * @param detalle nombre del campo que falla, o {@code null}
     */
    public AgendaException(CodigoError codigo, String detalle) {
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

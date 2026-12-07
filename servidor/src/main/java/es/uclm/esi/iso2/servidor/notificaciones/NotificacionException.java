package es.uclm.esi.iso2.servidor.notificaciones;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Operación de CU02 rechazada por una validación o una regla (DEC-106). El código y el detalle son
 * los que se envían al cliente.
 */
public class NotificacionException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public NotificacionException(CodigoError codigo) {
        this(codigo, null);
    }

    /**
     * @param detalle nombre del campo que falla, o {@code null}
     */
    public NotificacionException(CodigoError codigo, String detalle) {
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

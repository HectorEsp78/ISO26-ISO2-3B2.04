package es.uclm.esi.iso2.servidor.solicitudes;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Operación de solicitudes rechazada por una regla de negocio o una validación (DEC-083 y
 * DEC-084). El código y el detalle son los que se envían al cliente.
 */
public class SolicitudException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public SolicitudException(CodigoError codigo) {
        this(codigo, null);
    }

    /**
     * @param detalle nombre del campo que falla o identificador de la solicitud; puede ser
     *                {@code null}
     */
    public SolicitudException(CodigoError codigo, String detalle) {
        super(detalle == null ? codigo.name() : codigo.name() + " (" + detalle + ")");
        this.codigo = codigo;
        this.detalle = detalle;
    }

    public CodigoError codigo() {
        return codigo;
    }

    /** Campo o identificador al que se refiere el error, o {@code null}. */
    public String detalle() {
        return detalle;
    }
}

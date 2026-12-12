package es.uclm.esi.iso2.servidor.operaciones;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Operación de CU22 rechazada por una validación o una regla (DEC-114). El código y el detalle son
 * los que se envían al cliente. Al confirmar, también envuelve el error de la operación real (CU12
 * o CU13) con su mismo código.
 */
public class OperacionEnCursoException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public OperacionEnCursoException(CodigoError codigo) {
        this(codigo, null);
    }

    /**
     * @param detalle nombre del campo que falla (y la línea, en un lote: {@code citas:2}), o {@code null}
     */
    public OperacionEnCursoException(CodigoError codigo, String detalle) {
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

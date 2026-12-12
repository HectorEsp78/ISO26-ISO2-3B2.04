package es.uclm.esi.iso2.servidor.listasespera;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error de negocio o validación al administrar listas de espera en el servidor (CU15).
 */
public class ListaEsperaException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public ListaEsperaException(CodigoError codigo) {
        this(codigo, null);
    }

    public ListaEsperaException(CodigoError codigo, String detalle) {
        super(detalle == null ? codigo.name() : codigo.name() + " (" + detalle + ")");
        this.codigo = codigo;
        this.detalle = detalle;
    }

    public CodigoError codigo() {
        return codigo;
    }

    /** Nombre del campo o detalle adicional del error, o {@code null} si no aplica. */
    public String detalle() {
        return detalle;
    }
}

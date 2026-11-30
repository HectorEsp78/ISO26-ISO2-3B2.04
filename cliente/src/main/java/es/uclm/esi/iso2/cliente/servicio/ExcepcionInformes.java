package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error devuelto por el servicio de informes: un error del protocolo (DEC-070) o la falta de
 * conexión con el servidor.
 */
public class ExcepcionInformes extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public ExcepcionInformes(CodigoError codigo) {
        this(codigo, null, null);
    }

    public ExcepcionInformes(CodigoError codigo, String detalle) {
        this(codigo, detalle, null);
    }

    public ExcepcionInformes(CodigoError codigo, String detalle, Throwable causa) {
        super(detalle == null ? codigo.name() : codigo.name() + " (" + detalle + ")", causa);
        this.codigo = codigo;
        this.detalle = detalle;
    }

    public CodigoError codigo() {
        return codigo;
    }

    /**
     * Dato de apoyo del error: el nombre del campo afectado (por ejemplo {@code hallazgos}) o el
     * identificador del informe existente en {@code INFORME_YA_EXISTE}. {@code null} si no hay.
     */
    public String detalle() {
        return detalle;
    }
}

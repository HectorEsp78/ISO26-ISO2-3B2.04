package es.uclm.esi.iso2.servidor.informes;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error de negocio de CU09: lleva el código del protocolo (DEC-070) y, si lo hay, un detalle
 * (el nombre del campo afectado o el identificador del informe existente).
 */
public class InformeException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public InformeException(CodigoError codigo) {
        this(codigo, null);
    }

    public InformeException(CodigoError codigo, String detalle) {
        super(detalle == null ? codigo.name() : codigo.name() + " (" + detalle + ")");
        this.codigo = codigo;
        this.detalle = detalle;
    }

    public CodigoError codigo() {
        return codigo;
    }

    public String detalle() {
        return detalle;
    }
}

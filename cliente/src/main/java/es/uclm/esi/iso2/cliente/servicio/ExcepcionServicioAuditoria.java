package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

public class ExcepcionServicioAuditoria extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public ExcepcionServicioAuditoria(CodigoError codigo) {
        this(codigo, null, null);
    }

    public ExcepcionServicioAuditoria(CodigoError codigo, String detalle, Throwable causa) {
        super(detalle == null ? codigo.name() : codigo.name() + " (" + detalle + ")", causa);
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

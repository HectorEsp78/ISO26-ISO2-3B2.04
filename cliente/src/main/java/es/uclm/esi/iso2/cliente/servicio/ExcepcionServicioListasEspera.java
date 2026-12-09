package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error devuelto por el servicio de listas de espera (CU15): un error del protocolo o la falta de
 * conexión con el servidor.
 */
public class ExcepcionServicioListasEspera extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public ExcepcionServicioListasEspera(CodigoError codigo) {
        this(codigo, null, null);
    }

    public ExcepcionServicioListasEspera(CodigoError codigo, String detalle) {
        this(codigo, detalle, null);
    }

    public ExcepcionServicioListasEspera(CodigoError codigo, String detalle, Throwable causa) {
        super(detalle == null ? codigo.name() : codigo.name() + " (" + detalle + ")", causa);
        this.codigo = codigo;
        this.detalle = detalle;
    }

    public CodigoError codigo() {
        return codigo;
    }

    /** Detalle del error, o {@code null} si no lo trae. */
    public String detalle() {
        return detalle;
    }
}

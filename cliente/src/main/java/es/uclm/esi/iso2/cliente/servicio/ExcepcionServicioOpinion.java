package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error devuelto por el servicio de incidencias y encuestas (CU04): un error del protocolo
 * (DEC-140) o la falta de conexión con el servidor.
 */
public class ExcepcionServicioOpinion extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public ExcepcionServicioOpinion(CodigoError codigo) {
        this(codigo, null, null);
    }

    /**
     * @param detalle nombre del campo que falla; puede ser {@code null}
     */
    public ExcepcionServicioOpinion(CodigoError codigo, String detalle, Throwable causa) {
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

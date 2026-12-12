package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error devuelto por el servicio de agendas (CU14): un error del protocolo (DEC-120) o la falta de
 * conexión con el servidor.
 *
 * <p>Como {@link ExcepcionServicioCitas}, guarda el código y el detalle, que en las agendas es el
 * nombre de un campo (por ejemplo {@code fecha}) o {@code null}.</p>
 */
public class ExcepcionServicioAgendas extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public ExcepcionServicioAgendas(CodigoError codigo) {
        this(codigo, null, null);
    }

    public ExcepcionServicioAgendas(CodigoError codigo, String detalle) {
        this(codigo, detalle, null);
    }

    public ExcepcionServicioAgendas(CodigoError codigo, String detalle, Throwable causa) {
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

package es.uclm.esi.iso2.servidor.configuracion;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error de negocio de CU17 con el código del protocolo (DEC-150) y, si es un error de campo, el
 * nombre del campo.
 */
public class ConfiguracionException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public ConfiguracionException(CodigoError codigo) {
        this(codigo, null);
    }

    public ConfiguracionException(CodigoError codigo, String detalle) {
        super(detalle == null ? codigo.name() : codigo.name() + " (" + detalle + ")");
        this.codigo = codigo;
        this.detalle = detalle;
    }

    public CodigoError codigo() {
        return codigo;
    }

    /** Nombre del campo que falla, o {@code null}. */
    public String detalle() {
        return detalle;
    }
}

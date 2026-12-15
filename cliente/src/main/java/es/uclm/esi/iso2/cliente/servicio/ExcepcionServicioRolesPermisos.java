package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error devuelto por el servicio de roles y permisos (CU18) o producido al comunicarse con el servidor.
 */
public class ExcepcionServicioRolesPermisos extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public ExcepcionServicioRolesPermisos(CodigoError codigo, String detalle) {
        this(codigo, detalle, null);
    }

    public ExcepcionServicioRolesPermisos(CodigoError codigo, String detalle, Throwable causa) {
        super(detalle == null || detalle.isBlank() ? codigo.name() : codigo.name() + ": " + detalle, causa);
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

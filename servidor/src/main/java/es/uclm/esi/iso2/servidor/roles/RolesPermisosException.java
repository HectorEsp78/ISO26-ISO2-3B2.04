package es.uclm.esi.iso2.servidor.roles;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error de negocio o autorización del servicio de roles y permisos (CU18).
 */
public class RolesPermisosException extends RuntimeException {

    private final CodigoError codigo;
    private final String detalle;

    public RolesPermisosException(CodigoError codigo, String detalle) {
        super(detalle == null || detalle.isEmpty() ? codigo.name() : codigo.name() + ": " + detalle);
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

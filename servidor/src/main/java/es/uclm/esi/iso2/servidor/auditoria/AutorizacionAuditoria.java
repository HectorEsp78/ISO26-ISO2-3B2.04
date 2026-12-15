package es.uclm.esi.iso2.servidor.auditoria;

import es.uclm.esi.iso2.comun.dominio.Rol;

/** Autorización de las consultas de CU19 (RN-01, DEC-169). */
public final class AutorizacionAuditoria {

    private AutorizacionAuditoria() {
    }

    public static boolean esAdministrador(Rol rol) {
        return rol == Rol.ADMINISTRADOR;
    }
}

package es.uclm.esi.iso2.servidor.roles;

import es.uclm.esi.iso2.comun.dominio.Sesion;

/**
 * Comprueba si una sesión autenticada (CU23) tiene permiso para ejecutar una operación del
 * protocolo (CU18, flujo 6.5). Análogo a {@code VerificacionSesion}.
 */
@FunctionalInterface
public interface VerificacionPermiso {

    /**
     * @throws RolesPermisosException con {@code ACCESO_DENEGADO} si el usuario está inactivo o su
     *                                rol carece del permiso requerido para la operación
     */
    void verificar(Sesion sesion, String operacion);
}

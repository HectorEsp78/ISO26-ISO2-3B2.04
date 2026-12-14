package es.uclm.esi.iso2.servidor.autenticacion;

import es.uclm.esi.iso2.comun.dominio.Sesion;

/**
 * Comprueba el token de una petición (DEC-162). Es lo único que necesitan {@code ManejadorPeticiones}
 * y, más adelante, el control de permisos de CU18; por eso es una interfaz de un solo método, como
 * {@code ComprobacionPaciente} de CU13.
 */
@FunctionalInterface
public interface VerificacionSesion {

    /**
     * @return la sesión del token
     * @throws AutenticacionException con {@code SESION_NO_VALIDA} si el token es nulo, está vacío,
     *                                no existe o su sesión está cerrada
     */
    Sesion verificar(String token);
}

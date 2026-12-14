package es.uclm.esi.iso2.servidor.autenticacion;

import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;

/** Crear y cerrar sesiones (DEC-163). Comprobarlas es {@link VerificacionSesion}. */
public interface ISesionService {

    /** Abre una sesión nueva con un token aleatorio. Un usuario puede tener varias a la vez. */
    Sesion crear(String idUsuario, Rol rol);

    /** Cierra la sesión. No hace nada si el token es nulo o no existe. */
    void cerrar(String token);
}

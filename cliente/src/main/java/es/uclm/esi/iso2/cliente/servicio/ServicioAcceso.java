package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Sesion;

/**
 * Operaciones de CU23 que el cliente pide al servidor (DEC-162). Lanzan {@link ExcepcionServicioAcceso}
 * si el servidor las rechaza o no se puede contactar con él.
 */
public interface ServicioAcceso {

    /** Comprueba las credenciales y devuelve la sesión abierta; no la guarda en el cliente. */
    Sesion iniciarSesion(DatosAcceso datos);

    /** Cierra la sesión en el servidor. No falla si ya estaba cerrada. */
    void cerrarSesion(String token);
}

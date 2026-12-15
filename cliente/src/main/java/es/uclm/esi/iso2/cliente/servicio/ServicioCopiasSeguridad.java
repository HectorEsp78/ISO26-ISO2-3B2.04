package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;

import java.util.List;

/**
 * Operaciones de CU24 que el cliente pide al servidor (DEC-167). Lanzan
 * {@link ExcepcionServicioCopiasSeguridad} si el servidor las rechaza o no se puede contactar con él.
 */
public interface ServicioCopiasSeguridad {

    /** Las copias de seguridad que hay en la carpeta del servidor, de la más reciente a la más antigua. */
    List<CopiaSeguridad> copias();

    /** Crea una copia de seguridad de la base de datos y la devuelve. Puede tardar varios minutos. */
    CopiaSeguridad crearCopia();
}

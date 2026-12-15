package es.uclm.esi.iso2.servidor.autenticacion;

import java.time.Instant;
import java.util.Optional;

/** Acceso a los usuarios y sus credenciales (DEC-163). */
public interface ICredencialDAO {

    /** Usuario con ese identificador y su credencial; vacío si no existe o no tiene credencial. */
    Optional<CuentaAcceso> buscar(String identificador);

    /** Guarda los fallos seguidos y, si ya se ha alcanzado el máximo, hasta cuándo está bloqueada. */
    void registrarFallo(String idUsuario, int intentosFallidos, Instant bloqueadoHasta);

    /** Pone a cero los fallos y quita el bloqueo. */
    void reiniciarIntentos(String idUsuario);
}

package es.uclm.esi.iso2.servidor.autenticacion;

import es.uclm.esi.iso2.comun.dominio.Rol;

import java.time.Instant;

/**
 * Lo que el DAO lee de un usuario y su credencial. Lleva el hash y la sal, así que no sale del
 * servidor: al cliente solo llega la {@code Sesion} (DEC-161).
 *
 * @param idUsuario        identificador del usuario
 * @param rol              su rol
 * @param activo           {@code false} si está desactivado
 * @param hash             Base64 del hash de la contraseña
 * @param sal              Base64 de la sal
 * @param intentosFallidos fallos seguidos de contraseña
 * @param bloqueadoHasta   hasta cuándo está bloqueada, o {@code null}
 */
public record CuentaAcceso(String idUsuario, Rol rol, boolean activo, String hash, String sal,
                           int intentosFallidos, Instant bloqueadoHasta) {

    @Override
    public String toString() {
        return "CuentaAcceso[idUsuario=" + idUsuario + ", rol=" + rol + ", activo=" + activo + "]";
    }
}

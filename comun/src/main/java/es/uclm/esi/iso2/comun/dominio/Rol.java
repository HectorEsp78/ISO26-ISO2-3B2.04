package es.uclm.esi.iso2.comun.dominio;

/**
 * Roles del sistema (DEC-160). Cada usuario tiene uno y la sesión lo lleva al cliente para elegir
 * el menú. Los permisos de cada rol los define CU18.
 */
public enum Rol {
    PACIENTE,
    MEDICO,
    ADMINISTRATIVO,
    ADMINISTRADOR,
    DESCONOCIDO
}

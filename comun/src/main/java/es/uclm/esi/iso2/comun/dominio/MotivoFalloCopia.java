package es.uclm.esi.iso2.comun.dominio;

/**
 * Motivo por el que no se ha podido crear una copia de seguridad (CU24, DEC-167). Viaja como detalle
 * del error {@code COPIA_FALLIDA}; el detalle técnico solo queda en el registro del servidor.
 */
public enum MotivoFalloCopia {

    /** No se ha podido lanzar mysqldump: no está instalado o la ruta configurada no es correcta (FA-03). */
    HERRAMIENTA_NO_DISPONIBLE,
    /** No se puede crear la carpeta de copias o escribir en ella (FA-04). */
    DESTINO_NO_ESCRIBIBLE,
    /** mysqldump ha terminado con error o el fichero está incompleto (FA-05). */
    VOLCADO_FALLIDO,
    /** El volcado no ha terminado en el tiempo máximo y se ha detenido (FA-06, RN-10). */
    TIEMPO_AGOTADO,
}

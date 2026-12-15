package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Sistema hospitalario externo dado de alta por el administrador (CU20, DEC-153).
 *
 * @param id             identificador
 * @param nombre         nombre único, sin distinguir mayúsculas
 * @param tipo           clase de sistema (historia clínica, admisión o RIS/PACS)
 * @param direccion      dirección del punto de integración, por ejemplo {@code https://hce.example/fhir}
 * @param activo         {@code false} si está desactivado: no se usa ni se puede probar
 * @param estadoConexion resultado de la última prueba de conexión
 * @param ultimaPrueba   fecha y hora de la última prueba, o {@code null} si no se ha probado
 */
public record SistemaExterno(int id, String nombre, TipoSistemaExterno tipo, String direccion, boolean activo,
        EstadoConexion estadoConexion, LocalDateTime ultimaPrueba) {

    /** Copia con otro estado de activación. */
    public SistemaExterno conActivo(boolean nuevo) {
        return new SistemaExterno(id, nombre, tipo, direccion, nuevo, estadoConexion, ultimaPrueba);
    }

    /** Copia con el resultado de una prueba de conexión. */
    public SistemaExterno conPrueba(EstadoConexion estado, LocalDateTime cuando) {
        return new SistemaExterno(id, nombre, tipo, direccion, activo, estado, cuando);
    }
}

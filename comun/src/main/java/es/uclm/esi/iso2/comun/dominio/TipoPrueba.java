package es.uclm.esi.iso2.comun.dominio;

/**
 * Tipo de prueba del catálogo de ejemplo (DEC-047, DEC-062 y DEC-082).
 *
 * @param id                     identificador en la base de datos
 * @param nombre                 nombre que se muestra al usuario
 * @param duracionMinutos        duración propuesta para las citas de este tipo
 * @param preparacion            preparación previa; la cadena vacía significa «no requiere»
 * @param requiereContraste      si la prueba usa contraste
 * @param requiereConsentimiento si la prueba necesita consentimiento informado
 * @param activo                 si el tipo se puede elegir (RN-03, CA-04)
 */
public record TipoPrueba(int id, String nombre, int duracionMinutos, String preparacion,
        boolean requiereContraste, boolean requiereConsentimiento, boolean activo) {

    public TipoPrueba {
        preparacion = preparacion == null ? "" : preparacion;
    }

    /**
     * Constructor de conveniencia para CU13 (DEC-082): un tipo activo sin preparación ni
     * requisitos, que es lo que viaja en {@code LISTAR_TIPOS_PRUEBA}.
     */
    public TipoPrueba(int id, String nombre, int duracionMinutos) {
        this(id, nombre, duracionMinutos, "", false, false, true);
    }
}

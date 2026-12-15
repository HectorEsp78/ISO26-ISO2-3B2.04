package es.uclm.esi.iso2.comun.dominio;

/**
 * Descripción fija de una operación auditada. Los índices permiten extraer de los argumentos de la
 * petición el identificador de la entidad y el DNI del paciente; {@code -1} significa que no se
 * puede obtener de forma directa.
 */
public record DescriptorAuditoria(
        String operacion,
        String descripcion,
        String modulo,
        String entidad,
        boolean accesoClinico,
        int indiceIdEntidad,
        int indicePaciente) {

    public static DescriptorAuditoria de(String operacion, String descripcion, String modulo, String entidad,
            boolean accesoClinico) {
        return new DescriptorAuditoria(operacion, descripcion, modulo, entidad, accesoClinico, -1, -1);
    }

    public DescriptorAuditoria conIndices(int indiceIdEntidad, int indicePaciente) {
        return new DescriptorAuditoria(operacion, descripcion, modulo, entidad, accesoClinico,
                indiceIdEntidad, indicePaciente);
    }
}

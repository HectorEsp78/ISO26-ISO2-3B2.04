package es.uclm.esi.iso2.comun.dominio;

import java.util.Set;

/**
 * Clases de sistema hospitalario externo con las que se puede integrar el sistema (CU20, DEC-153).
 *
 * <p>Cada tipo dice con qué estándar se intercambian los datos y qué esquemas de dirección admite. El
 * sistema no habla todavía con ningún sistema real: cada tipo tiene un adaptador simulado en el servidor
 * (DEC-155).</p>
 */
public enum TipoSistemaExterno {

    /** Historia clínica electrónica: recibe los informes. HL7 FHIR sobre HTTP. */
    HCE("Historia clínica electrónica", "HL7 FHIR", Set.of("http", "https")),
    /** Admisión del hospital: envía los datos administrativos del paciente. HL7 v2 (ADT) sobre MLLP o HTTP. */
    ADMISION("Admisión", "HL7 v2 ADT", Set.of("mllp", "http", "https")),
    /** Sistema de información radiológica y archivo de imágenes. DICOM o DICOMweb. */
    RIS_PACS("RIS/PACS", "DICOM", Set.of("dicom", "http", "https"));

    private final String descripcion;
    private final String estandar;
    private final Set<String> esquemas;

    TipoSistemaExterno(String descripcion, String estandar, Set<String> esquemas) {
        this.descripcion = descripcion;
        this.estandar = estandar;
        this.esquemas = esquemas;
    }

    /** Nombre para mostrar. */
    public String descripcion() {
        return descripcion;
    }

    /** Estándar de intercambio de datos. */
    public String estandar() {
        return estandar;
    }

    /** ¿Admite una dirección con este esquema (en minúsculas, sin «://»)? */
    public boolean admiteEsquema(String esquema) {
        return esquema != null && esquemas.contains(esquema);
    }
}

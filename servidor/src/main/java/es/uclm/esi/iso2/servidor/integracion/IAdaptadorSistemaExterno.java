package es.uclm.esi.iso2.servidor.integracion;

import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;

/**
 * Punto de integración genérico con un sistema hospitalario externo (CU20, DEC-155).
 *
 * <p>Es el «adaptador» del patrón del mismo nombre: el servicio solo conoce esta interfaz y no sabe con
 * qué producto concreto habla. Integrar un sistema real (una historia clínica con HL7 FHIR, una admisión
 * con HL7 v2 o un PACS con DICOM) es escribir otra clase que implemente esta interfaz y registrarla en
 * {@link RegistroAdaptadores}, sin tocar el servicio.</p>
 */
public interface IAdaptadorSistemaExterno {

    /** Tipo de sistema que sabe atender. */
    TipoSistemaExterno tipo();

    /**
     * Comprueba que el sistema de esa dirección responde.
     *
     * @param direccion dirección ya validada del punto de integración
     * @return si ha respondido y el detalle de la respuesta o del fallo
     */
    RespuestaAdaptador comprobarConexion(String direccion);
}

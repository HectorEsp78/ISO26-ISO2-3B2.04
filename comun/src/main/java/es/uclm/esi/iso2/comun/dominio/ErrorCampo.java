package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error de validación de un campo de la solicitud (DEC-081).
 *
 * <p>El campo se identifica por su nombre de protocolo, definido en
 * {@code ProtocoloSolicitudes} (DEC-084), no por {@link CampoPaciente}: los datos de la solicitud
 * no son datos del paciente.</p>
 *
 * @param campo  nombre del campo tal como viaja en el protocolo (por ejemplo {@code dni})
 * @param codigo código del protocolo ({@code CAMPO_OBLIGATORIO} o {@code CAMPO_NO_VALIDO})
 */
public record ErrorCampo(String campo, CodigoError codigo) {
}

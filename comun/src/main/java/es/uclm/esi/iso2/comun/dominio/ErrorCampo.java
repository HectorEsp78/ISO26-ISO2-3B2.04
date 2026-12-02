package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error de validación de un campo que no es de paciente (por ejemplo, de CU06 o CU10). El campo es
 * su nombre tal como viaja en el protocolo (definido en {@code ProtocoloSolicitudes},
 * {@code ProtocoloPruebas}, etc.) y el código indica si falta o no es válido.
 *
 * @param campo  nombre del campo tal como viaja en el protocolo (por ejemplo {@code dni})
 * @param codigo código del protocolo ({@code CAMPO_OBLIGATORIO} o {@code CAMPO_NO_VALIDO})
 */
public record ErrorCampo(String campo, CodigoError codigo) {
}

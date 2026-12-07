package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error de validación en CU09.
 *
 * @param codigo código del protocolo (DEC-070)
 * @param campo  nombre del campo afectado tal como viaja en el protocolo (por ejemplo
 *               {@code hallazgos}), o {@code null} si el error no se refiere a un campo
 */
public record ErrorInforme(CodigoError codigo, String campo) {
}

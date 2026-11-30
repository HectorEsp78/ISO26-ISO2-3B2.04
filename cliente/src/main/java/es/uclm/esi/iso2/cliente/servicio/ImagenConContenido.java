package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;

/**
 * Una imagen diagnóstica con su contenido, para mostrarla en el visor (flujo 6.6).
 *
 * @param imagen    datos de la imagen
 * @param contenido bytes del fichero JPG o PNG
 */
public record ImagenConContenido(ImagenDiagnostica imagen, byte[] contenido) {
}

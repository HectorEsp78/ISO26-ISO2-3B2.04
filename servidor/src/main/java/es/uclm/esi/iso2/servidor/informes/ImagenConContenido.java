package es.uclm.esi.iso2.servidor.informes;

import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;

/**
 * Una imagen con su contenido.
 *
 * @param imagen    datos de la imagen
 * @param contenido bytes del fichero JPG o PNG
 */
public record ImagenConContenido(ImagenDiagnostica imagen, byte[] contenido) {
}

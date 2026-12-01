package es.uclm.esi.iso2.servidor.informes;

import es.uclm.esi.iso2.comun.dominio.FormatoImagen;

/**
 * Guarda y recupera el contenido de las imágenes diagnósticas (DEC-071). Un almacén DICOM sería
 * otra implementación de esta interfaz.
 */
public interface IAlmacenImagenes {

    /** Guarda el contenido de la imagen con ese identificador. */
    void guardar(long idImagen, FormatoImagen formato, byte[] contenido);

    /**
     * Devuelve el contenido de la imagen.
     *
     * @throws InformeException con {@code IMAGEN_NO_DISPONIBLE} si no existe el fichero (FA-09)
     */
    byte[] leer(long idImagen, FormatoImagen formato);
}

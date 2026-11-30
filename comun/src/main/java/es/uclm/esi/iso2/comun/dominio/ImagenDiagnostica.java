package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Datos de una imagen diagnóstica asociada a una prueba (DEC-068). El contenido no forma parte
 * de este registro: se guarda aparte (DEC-071) y viaja solo cuando se pide la imagen.
 *
 * @param id        identificador asignado por la base de datos
 * @param idPrueba  prueba a la que pertenece (RN-08)
 * @param nombre    nombre del fichero, entre 1 y 100 caracteres y sin separadores de ruta
 * @param formato   {@code JPG} o {@code PNG}
 * @param tamano    tamaño en bytes, entre 1 y 5 MB
 * @param fechaAlta la asigna el servidor
 */
public record ImagenDiagnostica(long id, long idPrueba, String nombre, FormatoImagen formato, int tamano,
        LocalDateTime fechaAlta) {
}

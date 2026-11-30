package es.uclm.esi.iso2.comun.dominio;

import java.util.Locale;
import java.util.Optional;

/**
 * Formatos de imagen diagnóstica admitidos (DEC-068). DICOM solo se simula tras la interfaz de
 * almacenamiento (DEC-071).
 */
public enum FormatoImagen {
    JPG,
    PNG;

    /** Formato que indica la extensión del fichero ({@code .jpg}, {@code .jpeg} o {@code .png}). */
    public static Optional<FormatoImagen> desdeNombreFichero(String nombre) {
        if (nombre == null) {
            return Optional.empty();
        }
        String minusculas = nombre.toLowerCase(Locale.ROOT);
        if (minusculas.endsWith(".jpg") || minusculas.endsWith(".jpeg")) {
            return Optional.of(JPG);
        }
        if (minusculas.endsWith(".png")) {
            return Optional.of(PNG);
        }
        return Optional.empty();
    }
}

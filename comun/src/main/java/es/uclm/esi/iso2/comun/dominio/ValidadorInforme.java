package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.Optional;

/**
 * Validaciones de CU09 que comparten el cliente y el servidor (DEC-068 y DEC-055).
 *
 * <p>Antes de validar hay que normalizar los textos con {@link #normalizar(String)}.</p>
 */
public final class ValidadorInforme {

    public static final String CAMPO_HALLAZGOS = "hallazgos";
    public static final String CAMPO_CONCLUSION = "conclusion";
    public static final String CAMPO_NOMBRE = "nombre";
    public static final String CAMPO_CONTENIDO = "contenido";

    public static final int MAX_HALLAZGOS = 4000;
    public static final int MAX_CONCLUSION = 1000;
    public static final int MAX_NOMBRE = 100;
    /** 5 MB (DEC-068). */
    public static final int TAMANO_MAXIMO = 5 * 1024 * 1024;

    /** Quita los espacios del principio y del final; un texto {@code null} queda vacío. */
    public String normalizar(String texto) {
        return texto == null ? "" : texto.strip();
    }

    /** Valida los hallazgos y la conclusión (ya normalizados); devuelve el primer error. */
    public Optional<ErrorInforme> validarTextos(String hallazgos, String conclusion) {
        Optional<ErrorInforme> error = validarTexto(hallazgos, MAX_HALLAZGOS, CAMPO_HALLAZGOS);
        return error.isPresent() ? error : validarTexto(conclusion, MAX_CONCLUSION, CAMPO_CONCLUSION);
    }

    /**
     * Valida los datos de una imagen que se va a subir.
     *
     * @param nombre  nombre del fichero (ya normalizado)
     * @param formato formato, o {@code null} si el fichero no es JPG ni PNG
     * @param tamano  tamaño del contenido en bytes
     */
    public Optional<ErrorInforme> validarImagen(String nombre, FormatoImagen formato, int tamano) {
        if (nombre == null || nombre.isEmpty()) {
            return error(CodigoError.CAMPO_OBLIGATORIO, CAMPO_NOMBRE);
        }
        if (nombre.length() > MAX_NOMBRE || nombre.indexOf('/') >= 0 || nombre.indexOf('\\') >= 0) {
            return error(CodigoError.CAMPO_NO_VALIDO, CAMPO_NOMBRE);
        }
        if (formato == null) {
            return error(CodigoError.IMAGEN_FORMATO_NO_VALIDO, null);
        }
        if (tamano <= 0) {
            return error(CodigoError.CAMPO_OBLIGATORIO, CAMPO_CONTENIDO);
        }
        if (tamano > TAMANO_MAXIMO) {
            return error(CodigoError.IMAGEN_DEMASIADO_GRANDE, null);
        }
        return Optional.empty();
    }

    private static Optional<ErrorInforme> validarTexto(String texto, int maximo, String campo) {
        if (texto == null || texto.isEmpty()) {
            return error(CodigoError.CAMPO_OBLIGATORIO, campo);
        }
        if (texto.length() > maximo) {
            return error(CodigoError.CAMPO_NO_VALIDO, campo);
        }
        return Optional.empty();
    }

    private static Optional<ErrorInforme> error(CodigoError codigo, String campo) {
        return Optional.of(new ErrorInforme(codigo, campo));
    }
}

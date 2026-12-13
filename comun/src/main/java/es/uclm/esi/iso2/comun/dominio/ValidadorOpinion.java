package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOpinion;

import java.util.Optional;

/**
 * Reglas de validación de CU04 «Registrar incidencias y encuestas» (DEC-138). Las usan el cliente,
 * antes de enviar la petición, y el servidor, que vuelve a comprobarlas (igual que en CU03).
 */
public final class ValidadorOpinion {

    /** Longitud máxima de la descripción de una incidencia y del comentario de una encuesta. */
    public static final int MAX_TEXTO = 500;
    public static final int PUNTUACION_MINIMA = 1;
    public static final int PUNTUACION_MAXIMA = 5;

    private static final ValidadorPaciente VALIDADOR_PACIENTE = new ValidadorPaciente();

    private ValidadorOpinion() {
    }

    /**
     * DNI/NIE del paciente (identificación provisional hasta CU23, DEC-099).
     *
     * @return {@code CAMPO_OBLIGATORIO} si está vacío o {@code CAMPO_NO_VALIDO} si no es un DNI/NIE válido
     */
    public static Optional<ErrorCampo> validarDni(String dni) {
        return VALIDADOR_PACIENTE.validarDni(dni)
                .map(e -> new ErrorCampo(ProtocoloOpinion.CAMPO_DNI, e.codigo()));
    }

    /** La categoría es obligatoria. */
    public static Optional<ErrorCampo> validarCategoria(CategoriaIncidencia categoria) {
        return categoria == null
                ? Optional.of(new ErrorCampo(ProtocoloOpinion.CAMPO_CATEGORIA, CodigoError.CAMPO_OBLIGATORIO))
                : Optional.empty();
    }

    /** La descripción es obligatoria (sin contar espacios) y tiene como máximo {@link #MAX_TEXTO} caracteres. */
    public static Optional<ErrorCampo> validarDescripcion(String descripcion) {
        String texto = descripcion == null ? "" : descripcion.strip();
        if (texto.isEmpty()) {
            return Optional.of(new ErrorCampo(ProtocoloOpinion.CAMPO_DESCRIPCION, CodigoError.CAMPO_OBLIGATORIO));
        }
        if (texto.length() > MAX_TEXTO) {
            return Optional.of(new ErrorCampo(ProtocoloOpinion.CAMPO_DESCRIPCION, CodigoError.CAMPO_NO_VALIDO));
        }
        return Optional.empty();
    }

    /** El comentario es opcional y tiene como máximo {@link #MAX_TEXTO} caracteres. */
    public static Optional<ErrorCampo> validarComentario(String comentario) {
        String texto = comentario == null ? "" : comentario.strip();
        return texto.length() > MAX_TEXTO
                ? Optional.of(new ErrorCampo(ProtocoloOpinion.CAMPO_COMENTARIO, CodigoError.CAMPO_NO_VALIDO))
                : Optional.empty();
    }

    /**
     * Puntuación de un aspecto de la encuesta.
     *
     * @param campo      {@code trato}, {@code espera} o {@code instalaciones}
     * @param puntuacion valor elegido, o {@code null} si no ha elegido ninguno
     */
    public static Optional<ErrorCampo> validarPuntuacion(String campo, Integer puntuacion) {
        if (puntuacion == null) {
            return Optional.of(new ErrorCampo(campo, CodigoError.CAMPO_OBLIGATORIO));
        }
        if (puntuacion < PUNTUACION_MINIMA || puntuacion > PUNTUACION_MAXIMA) {
            return Optional.of(new ErrorCampo(campo, CodigoError.CAMPO_NO_VALIDO));
        }
        return Optional.empty();
    }

    /**
     * Primer error de una incidencia, en el orden de la pantalla, o vacío si es correcta. No
     * comprueba el DNI ni la prueba.
     */
    public static Optional<ErrorCampo> validarIncidencia(CategoriaIncidencia categoria, String descripcion) {
        Optional<ErrorCampo> error = validarCategoria(categoria);
        return error.isPresent() ? error : validarDescripcion(descripcion);
    }

    /** Primer error de las valoraciones y del comentario de una encuesta, o vacío si son correctos. */
    public static Optional<ErrorCampo> validarEncuesta(Integer trato, Integer espera, Integer instalaciones,
            String comentario) {
        Optional<ErrorCampo> error = validarPuntuacion(ProtocoloOpinion.CAMPO_TRATO, trato);
        if (error.isEmpty()) {
            error = validarPuntuacion(ProtocoloOpinion.CAMPO_ESPERA, espera);
        }
        if (error.isEmpty()) {
            error = validarPuntuacion(ProtocoloOpinion.CAMPO_INSTALACIONES, instalaciones);
        }
        return error.isPresent() ? error : validarComentario(comentario);
    }
}

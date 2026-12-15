package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConfiguracion;

import java.util.Optional;

/**
 * Reglas de los datos de un tipo de prueba de CU17 (DEC-148). Las usan el cliente, antes de enviar, y
 * el servidor, para que los dos apliquen las mismas.
 *
 * <p>Todos los métodos devuelven el primer error encontrado, o vacío si el dato es válido.</p>
 */
public final class ValidadorTipoPrueba {

    /** Longitud máxima del nombre: la de la columna {@code nombre} de {@code tipo_prueba}. */
    public static final int MAX_NOMBRE = 100;
    /** Longitud máxima de la preparación: la de la columna {@code preparacion}. */
    public static final int MAX_PREPARACION = 500;
    public static final int DURACION_MINIMA = 5;
    public static final int DURACION_MAXIMA = 480;
    /** La duración tiene que ser múltiplo de este número de minutos. */
    public static final int PASO_DURACION = 5;

    private ValidadorTipoPrueba() {
    }

    public static Optional<ErrorCampo> validarId(Integer id) {
        return id == null
                ? Optional.of(new ErrorCampo(ProtocoloConfiguracion.CAMPO_ID_TIPO, CodigoError.CAMPO_OBLIGATORIO))
                : Optional.empty();
    }

    public static Optional<ErrorCampo> validarNombre(String nombre) {
        String texto = nombre == null ? "" : nombre.strip();
        if (texto.isEmpty()) {
            return Optional.of(new ErrorCampo(ProtocoloConfiguracion.CAMPO_NOMBRE, CodigoError.CAMPO_OBLIGATORIO));
        }
        if (texto.length() > MAX_NOMBRE) {
            return Optional.of(new ErrorCampo(ProtocoloConfiguracion.CAMPO_NOMBRE, CodigoError.CAMPO_NO_VALIDO));
        }
        return Optional.empty();
    }

    public static Optional<ErrorCampo> validarDuracion(Integer minutos) {
        if (minutos == null) {
            return Optional.of(new ErrorCampo(ProtocoloConfiguracion.CAMPO_DURACION, CodigoError.CAMPO_OBLIGATORIO));
        }
        boolean valida = minutos >= DURACION_MINIMA && minutos <= DURACION_MAXIMA && minutos % PASO_DURACION == 0;
        return valida
                ? Optional.empty()
                : Optional.of(new ErrorCampo(ProtocoloConfiguracion.CAMPO_DURACION, CodigoError.CAMPO_NO_VALIDO));
    }

    public static Optional<ErrorCampo> validarPreparacion(String preparacion) {
        String texto = preparacion == null ? "" : preparacion.strip();
        return texto.length() > MAX_PREPARACION
                ? Optional.of(new ErrorCampo(ProtocoloConfiguracion.CAMPO_PREPARACION, CodigoError.CAMPO_NO_VALIDO))
                : Optional.empty();
    }

    /** Valida, por este orden, nombre, duración y preparación (el orden del formulario). */
    public static Optional<ErrorCampo> validarDatos(String nombre, Integer duracion, String preparacion) {
        Optional<ErrorCampo> error = validarNombre(nombre);
        if (error.isEmpty()) {
            error = validarDuracion(duracion);
        }
        return error.isPresent() ? error : validarPreparacion(preparacion);
    }
}

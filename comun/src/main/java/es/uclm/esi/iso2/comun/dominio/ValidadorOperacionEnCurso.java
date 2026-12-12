package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOperaciones;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Validaciones de CU22 que usan igual el cliente y el servidor (DEC-055). Solo comprueban la forma
 * de lo que se guarda (quién, qué tipo y qué datos), nunca su contenido de negocio: una operación
 * en curso es por definición incompleta, y sus datos se validan al confirmarla (DEC-110 y DEC-113).
 *
 * <p>Los errores se devuelven como {@link ErrorCampo} con el nombre de campo de
 * {@link ProtocoloOperaciones}, o con el nombre del dato que falla.</p>
 */
public final class ValidadorOperacionEnCurso {

    /** Longitud máxima de la identificación del usuario (DEC-111, igual que DEC-072). */
    public static final int LONGITUD_USUARIO = 20;
    /** Máximo de datos distintos en una operación. */
    public static final int MAX_CAMPOS = 20;
    /** Longitud máxima de cada dato. */
    public static final int MAX_VALOR = 2000;
    /** Longitud máxima de todos los datos juntos. */
    public static final int MAX_TOTAL = 4000;
    /** Longitud máxima del resultado de una operación confirmada (DEC-115). */
    public static final int MAX_RESULTADO = 255;

    private ValidadorOperacionEnCurso() {
    }

    /** Identificación provisional del usuario (DEC-111): obligatoria y de hasta 20 caracteres. */
    public static Optional<ErrorCampo> validarUsuario(String idUsuario) {
        if (idUsuario == null || idUsuario.isBlank()) {
            return error(ProtocoloOperaciones.CAMPO_USUARIO, CodigoError.CAMPO_OBLIGATORIO);
        }
        if (idUsuario.strip().length() > LONGITUD_USUARIO) {
            return error(ProtocoloOperaciones.CAMPO_USUARIO, CodigoError.CAMPO_NO_VALIDO);
        }
        return Optional.empty();
    }

    /** Tipo escrito como texto: obligatorio y uno de {@link TipoOperacion}. */
    public static Optional<ErrorCampo> validarTipo(String tipo) {
        if (tipo == null || tipo.isBlank()) {
            return error(ProtocoloOperaciones.CAMPO_TIPO, CodigoError.CAMPO_OBLIGATORIO);
        }
        return tipoDesde(tipo).isPresent() ? Optional.empty()
                : error(ProtocoloOperaciones.CAMPO_TIPO, CodigoError.CAMPO_NO_VALIDO);
    }

    /** El tipo con ese nombre, o vacío si no existe. */
    public static Optional<TipoOperacion> tipoDesde(String tipo) {
        if (tipo == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(TipoOperacion.valueOf(tipo.strip()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /**
     * Datos que se quieren guardar. Se rechaza: un dato que no es del tipo, un dato de más de
     * {@value #MAX_VALOR} caracteres, más de {@value #MAX_TOTAL} caracteres en total, más de
     * {@value #MAX_CAMPOS} datos, o ningún dato con contenido (no hay nada que guardar).
     *
     * @return el primer error, con el nombre del dato que falla ({@code datos} si es el conjunto)
     */
    public static Optional<ErrorCampo> validarDatos(TipoOperacion tipo, Map<String, String> datos) {
        if (datos == null || datos.isEmpty()) {
            return error(ProtocoloOperaciones.CAMPO_DATOS, CodigoError.CAMPO_OBLIGATORIO);
        }
        if (datos.size() > MAX_CAMPOS) {
            return error(ProtocoloOperaciones.CAMPO_DATOS, CodigoError.CAMPO_NO_VALIDO);
        }
        int total = 0;
        boolean hayContenido = false;
        for (Map.Entry<String, String> dato : datos.entrySet()) {
            String nombre = dato.getKey();
            if (nombre == null || !tipo.admiteCampo(nombre)) {
                return error(nombre == null ? ProtocoloOperaciones.CAMPO_DATOS : nombre, CodigoError.CAMPO_NO_VALIDO);
            }
            String valor = dato.getValue() == null ? "" : dato.getValue().strip();
            if (valor.length() > MAX_VALOR) {
                return error(nombre, CodigoError.CAMPO_NO_VALIDO);
            }
            total += valor.length();
            hayContenido |= !valor.isEmpty();
        }
        if (total > MAX_TOTAL) {
            return error(ProtocoloOperaciones.CAMPO_DATOS, CodigoError.CAMPO_NO_VALIDO);
        }
        if (!hayContenido) {
            return error(ProtocoloOperaciones.CAMPO_DATOS, CodigoError.CAMPO_OBLIGATORIO);
        }
        return Optional.empty();
    }

    /** Copia de los datos sin espacios al principio ni al final y sin los datos vacíos; conserva el orden. */
    public static Map<String, String> normalizar(Map<String, String> datos) {
        Map<String, String> limpios = new LinkedHashMap<>();
        if (datos != null) {
            datos.forEach((nombre, valor) -> {
                String limpio = valor == null ? "" : valor.strip();
                if (!limpio.isEmpty()) {
                    limpios.put(nombre, limpio);
                }
            });
        }
        return limpios;
    }

    private static Optional<ErrorCampo> error(String campo, CodigoError codigo) {
        return Optional.of(new ErrorCampo(campo, codigo));
    }
}
